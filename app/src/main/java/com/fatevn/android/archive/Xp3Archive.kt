package com.fatevn.android.archive

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.zip.InflaterInputStream

/**
 * Read-only XP3 archive index and entry reader.
 *
 * The game engine remains responsible for KiriKiri script/runtime behavior. This class is
 * deliberately an independent archive layer that can be tested before it is wired into VFS.
 * It never extracts files and never modifies the source archive.
 */
class Xp3Archive private constructor(
    private val archive: File,
    private val entries: Map<String, Entry>
) : Closeable {
    data class Segment(
        val archiveOffset: Long,
        val uncompressedOffset: Long,
        val uncompressedSize: Long,
        val storedSize: Long,
        val compressed: Boolean
    )

    data class Entry(
        val name: String,
        val size: Long,
        val adler32: Long,
        val segments: List<Segment>
    )

    val entryCount: Int get() = entries.size
    fun names(): Set<String> = entries.keys
    fun find(path: String): Entry? = entries[normalize(path)]

    /** Opens a stream that inflates one XP3 segment at a time, not the whole file. */
    fun open(path: String): InputStream {
        val entry = find(path) ?: throw IOException("Fichier absent de l'archive : $path")
        return EntryInputStream(archive, entry)
    }

    override fun close() = Unit

    private class EntryInputStream(file: File, private val entry: Entry) : InputStream() {
        private val source = RandomAccessFile(file, "r")
        private var segmentIndex = 0
        private var current: InputStream? = null
        private var segmentRemaining = 0L
        private var delivered = 0L
        private var closed = false

        /**
         * XP3 stores each segment independently. Keep only a bounded view of the archive
         * and inflate incrementally instead of allocating the complete compressed and
         * uncompressed segment as two ByteArrays.
         */
        private class BoundedArchiveInputStream(
            private val file: RandomAccessFile,
            offset: Long,
            private var remaining: Long
        ) : InputStream() {
            init { file.seek(offset) }

            override fun read(): Int {
                if (remaining <= 0) return -1
                val value = file.read()
                if (value < 0) throw EOFException("Archive XP3 tronquée pendant la lecture")
                remaining--
                return value
            }

            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                if (length == 0) return 0
                if (remaining <= 0) return -1
                val wanted = minOf(length.toLong(), remaining).toInt()
                val count = file.read(buffer, offset, wanted)
                if (count < 0) throw EOFException("Archive XP3 tronquée pendant la lecture")
                remaining -= count
                return count
            }

            override fun close() = Unit // The owning entry stream owns the RandomAccessFile.
        }

        private fun nextSegment(): Boolean {
            current?.close()
            current = null
            if (segmentIndex >= entry.segments.size) return false

            val segment = entry.segments[segmentIndex++]
            if (segment.archiveOffset < 0 || segment.storedSize < 0 ||
                segment.uncompressedSize < 0 ||
                segment.archiveOffset > source.length() ||
                segment.storedSize > source.length() - segment.archiveOffset) {
                throw IOException("Segment XP3 hors limites")
            }

            val bounded = BoundedArchiveInputStream(
                source, segment.archiveOffset, segment.storedSize
            )
            current = if (segment.compressed) InflaterInputStream(bounded, java.util.zip.Inflater(), 32 * 1024)
                      else bounded
            segmentRemaining = segment.uncompressedSize
            return true
        }

        override fun read(): Int {
            val one = ByteArray(1)
            val count = read(one, 0, 1)
            return if (count < 0) -1 else one[0].toInt() and 0xff
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (closed) throw IOException("Flux fermé")
            if (offset < 0 || length < 0 || length > buffer.size - offset)
                throw IndexOutOfBoundsException()
            if (length == 0) return 0

            while (true) {
                if (current == null && !nextSegment()) {
                    if (delivered != entry.size) throw EOFException("Entrée XP3 incomplète : ${entry.name}")
                    return -1
                }

                if (segmentRemaining == 0L) {
                    // Ensure the decoder produced exactly the size declared in the index.
                    if (current!!.read() != -1) throw IOException("Segment XP3 plus grand que prévu")
                    current!!.close()
                    current = null
                    continue
                }

                val requested = minOf(length.toLong(), segmentRemaining).toInt()
                val count = current!!.read(buffer, offset, requested)
                if (count < 0) throw EOFException("Segment XP3 décompressé trop court : ${entry.name}")
                if (count == 0) continue
                segmentRemaining -= count
                delivered += count
                return count
            }
        }

        override fun close() {
            if (!closed) {
                closed = true
                try { current?.close() } finally { source.close() }
            }
        }
    }

    companion object {
        private val SIGNATURE = byteArrayOf(
            0x58, 0x50, 0x33, 0x0d, 0x0a, 0x20, 0x0a, 0x1a,
            0x8b.toByte(), 0x67, 0x01
        )
        private const val MAX_INDEX_BYTES = 256L * 1024L * 1024L
        private const val MAX_FILES = 500_000

        fun open(file: File): Xp3Archive {
            if (!file.isFile || file.length() < 19) throw IOException("Archive XP3 absente ou trop courte")
            RandomAccessFile(file, "r").use { raf ->
                val header = ByteArray(11)
                raf.readFully(header)
                if (!header.contentEquals(SIGNATURE)) throw IOException("Signature XP3 invalide")
                var indexOffset = readLongLE(raf)
                val parsed = LinkedHashMap<String, Entry>()
                var chainCount = 0
                while (true) {
                    if (++chainCount > 1024) throw IOException("Chaîne d'index XP3 invalide")
                    if (indexOffset < 19 || indexOffset >= raf.length()) throw IOException("Index XP3 hors limites")
                    raf.seek(indexOffset)
                    val flags = raf.read()
                    if (flags < 0) throw EOFException("Index XP3 tronqué")
                    val method = flags and 0x07
                    val index = when (method) {
                        0 -> {
                            val size = readLongLE(raf)
                            readBounded(raf, size, file.length())
                        }
                        1 -> {
                            val packedSize = readLongLE(raf)
                            val rawSize = readLongLE(raf)
                            if (packedSize < 0 || packedSize > MAX_INDEX_BYTES ||
                                rawSize < 0 || rawSize > MAX_INDEX_BYTES ||
                                raf.filePointer + packedSize > raf.length()) {
                                throw IOException("Taille d'index XP3 invalide")
                            }
                            val packed = ByteArray(packedSize.toInt())
                            raf.readFully(packed)
                            val decoded = InflaterInputStream(ByteArrayInputStream(packed)).use { it.readBytesBounded(rawSize) }
                            if (decoded.size.toLong() != rawSize) throw IOException("Index XP3 incomplet")
                            decoded
                        }
                        else -> throw IOException("Méthode d'index XP3 non prise en charge : $method")
                    }
                    parseIndex(index, indexOffset, raf.length(), parsed)
                    if (parsed.size > MAX_FILES) throw IOException("Trop d'entrées dans l'archive XP3")
                    if ((flags and 0x80) == 0) break
                    indexOffset = readLongLE(raf)
                }
                return Xp3Archive(file, parsed)
            }
        }

        private fun parseIndex(
            bytes: ByteArray,
            indexBase: Long,
            archiveLength: Long,
            output: MutableMap<String, Entry>
        ) {
            var p = 0
            while (p < bytes.size) {
                val chunk = findChunk(bytes, p, bytes.size, "File") ?: break
                val fileStart = chunk.first
                val fileEnd = chunk.second
                val info = findChunk(bytes, fileStart, fileEnd, "info")
                    ?: throw IOException("Entrée XP3 sans bloc info")
                val infoStart = info.first
                val infoEnd = info.second
                if (infoEnd - infoStart < 22) throw IOException("Bloc info XP3 tronqué")
                val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                val originalSize = b.getLong(infoStart + 4)
                val nameChars = b.getShort(infoStart + 20).toInt() and 0xffff
                val nameBytes = nameChars.toLong() * 2
                if (originalSize < 0 || nameBytes > Int.MAX_VALUE ||
                    infoStart + 22L + nameBytes > infoEnd) throw IOException("Métadonnées XP3 invalides")
                val name = String(bytes, infoStart + 22, nameBytes.toInt(), Charsets.UTF_16LE)
                val normalized = normalize(name)
                val segm = findChunk(bytes, fileStart, fileEnd, "segm")
                    ?: throw IOException("Entrée XP3 sans bloc segm")
                if ((segm.second - segm.first) % 28 != 0) throw IOException("Table de segments XP3 invalide")
                val segments = ArrayList<Segment>()
                var outputOffset = 0L
                var q = segm.first
                while (q < segm.second) {
                    val flags = b.getInt(q)
                    val packedOffset = b.getLong(q + 4)
                    val unpacked = b.getLong(q + 12)
                    val packed = b.getLong(q + 20)
                    val compressed = when (flags and 0x07) {
                        0 -> false
                        1 -> true
                        else -> throw IOException("Compression de segment XP3 inconnue")
                    }
                    val absolute = Math.addExact(indexBase, packedOffset)
                    if (packedOffset < 0 || unpacked < 0 || packed < 0 ||
                        absolute + packed > archiveLength) throw IOException("Segment XP3 hors archive")
                    segments += Segment(absolute, outputOffset, unpacked, packed, compressed)
                    outputOffset = Math.addExact(outputOffset, unpacked)
                    q += 28
                }
                if (outputOffset != originalSize) throw IOException("Taille totale XP3 incohérente : $name")
                val hashChunk = findChunk(bytes, fileStart, fileEnd, "adlr")
                val adler = if (hashChunk != null && hashChunk.second - hashChunk.first >= 4)
                    b.getInt(hashChunk.first).toLong() and 0xffffffffL else 0L
                output[normalized] = Entry(name, originalSize, adler, segments)
                p = fileEnd
            }
        }

        /** Returns payload start/end; chunk lengths are unsigned little-endian 64-bit. */
        private fun findChunk(data: ByteArray, from: Int, until: Int, wanted: String): Pair<Int, Int>? {
            var p = from
            while (p < until) {
                if (until - p < 12) throw IOException("Chunk XP3 tronqué")
                val name = String(data, p, 4, Charsets.US_ASCII)
                val size = ByteBuffer.wrap(data, p + 4, 8).order(ByteOrder.LITTLE_ENDIAN).long
                if (size < 0 || size > Int.MAX_VALUE || p.toLong() + 12L + size > until) {
                    throw IOException("Longueur de chunk XP3 invalide")
                }
                val start = p + 12
                val end = start + size.toInt()
                if (name == wanted) return start to end
                p = end
            }
            return null
        }

        private fun readLongLE(raf: RandomAccessFile): Long {
            val bytes = ByteArray(8)
            raf.readFully(bytes)
            return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).long
        }

        private fun readBounded(raf: RandomAccessFile, size: Long, archiveSize: Long): ByteArray {
            if (size < 0 || size > MAX_INDEX_BYTES || raf.filePointer + size > archiveSize) {
                throw IOException("Taille d'index XP3 invalide")
            }
            return ByteArray(size.toInt()).also(raf::readFully)
        }

        private fun InputStream.readBytesBounded(expected: Long): ByteArray {
            if (expected < 0 || expected > MAX_INDEX_BYTES) throw IOException("Index XP3 trop volumineux")
            val out = ByteArrayOutputStream(expected.toInt().coerceAtMost(1 shl 20))
            val buffer = ByteArray(32 * 1024)
            while (true) {
                val n = read(buffer)
                if (n < 0) break
                if (out.size().toLong() + n > expected) throw IOException("Index XP3 dépasse la taille annoncée")
                out.write(buffer, 0, n)
            }
            return out.toByteArray()
        }

        private fun normalize(value: String): String =
            value.replace('\\', '/').trimStart('/').lowercase(Locale.ROOT)
    }
}

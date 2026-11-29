# FateVN platform architecture

## Android bridge

- Keep the upstream SDL/KiriKiri Android activity and JNI/native lifecycle intact.
- Keep game-folder access behind Android's Storage Access Framework URI permission; do not assume every selected folder has a stable filesystem path.
- Any future SAF-to-native bridge must use a content-URI-aware stream/provider, not silently convert a document URI into a guessed path.
- The launcher must not copy game archives into app-private storage as a side effect.

## XP3 reader

The new app/src/main/java/com/fatevn/android/archive/Xp3Archive.kt reader is an independent, read-only prototype. It handles the standard XP3 signature, 64-bit index pointer, raw/zlib index blocks, chained indexes, File/info/segm/adlr chunks, UTF-16LE names and independently compressed segments. Entry reads decode one segment at a time without extracting files.

Current limitations: standalone XP3 only (no executable-embedded header scanning); no extraction filters, protected-storage decryption, custom compression or game-specific transforms; a single segment is buffered and must fit a JVM byte array; not yet wired into KiriKiri's native VFS; adlr is exposed as metadata but full-file integrity verification is not yet performed. KiriKiri remains the authoritative runtime reader until parity tests pass.

Next stage: compare entry lists and byte-for-byte fixtures against KiriKiri, then add a native/stream bridge. Never replace the engine reader before those tests pass.

## Touch interaction

The new ReaderTouchController.kt is an optional gesture prototype: edge taps map to previous/next callbacks, center tap toggles reader chrome, horizontal swipes navigate, long press opens a quick menu, and pinch reports a zoom factor. It returns false so SDL/KiriKiri still receives the original touch stream. It is not yet connected to the game surface; before attachment, route actions through one navigation owner to prevent duplicate advances.

## Incremental updates

Use two independent update tracks:

1. Application APK: Android package updates must remain valid signed APK installs. Download the complete signed APK (or use a trusted installer channel); never binary-patch an installed APK in place.
2. Optional app resources: publish a signed manifest with version, minimum app version, normalized file path, byte size, SHA-256, and either a full payload or independently hashed chunks. Download only missing/changed chunks.

Required transaction: fetch over HTTPS; verify a detached signature against a public key pinned in the app; reject traversal, duplicate paths, unknown schema versions and excessive sizes; download into staging; resume only hash-verified chunks; verify chunk and assembled-file SHA-256; preserve the previous version until validation completes; atomically switch a version pointer on the same filesystem; detect incomplete transactions on startup and roll back; retain a bounded last-known-good version. Never delete saves or game/patch archives.

Do not ship a production updater until signing keys, manifest schema, release hosting, rollback and offline/error UX are implemented and tested. User-installed XP3 archives are never update payloads and must never be overwritten by FateVN.


## FateVN XP3 resource resolver (2026)

The Android launcher restores FateVN-managed optional archives that were previously renamed with
`.fatevn-disabled`. The filename classifier must work for a prospective original path as well as
an existing file; otherwise restoration silently skips every disabled archive.

The native resolver enumerates regular `.xp3` files in the selected game project directory and
registers supported archives through KiriKiri's `TVPAddAutoPath`. It does not replace KiriKiri's
XP3 parser. The primary `data.xp3` and KiriKiri's native `patch.xp3` / `patch2.xp3` chain are
not registered a second time.

KiriKiri's `TVPRebuildAutoPathTable` iterates auto paths in insertion order. Its hash table
updates the mapped path when a duplicate resource key is added again. Therefore, later auto paths
win resource-name collisions. FateVN now orders resource archives first, generic add-ons second,
the selected HD 2400 archive after those, and the selected French language archive last. Only one
HD resolution and one language overlay are selected.

The resolver writes discovery, missing-profile, and mount-registration information to the KiriKiri
log. A registered auto path is not proof that every entry in that archive is readable: archive
indexing and resource lookup still happen in KiriKiri, and malformed or unsupported archives must
be diagnosed from the engine log.

The Kotlin `Xp3Archive` implementation remains an isolated read-only prototype. It is not wired
into the engine VFS and must not be described as the runtime reader until compatibility fixtures,
encrypted/filter archive tests, and byte-for-byte comparisons against KiriKiri pass.

Android SAF caveat: converting a selected tree URI into a guessed filesystem path is not a
general-purpose Storage Access Framework bridge. If a selected provider does not expose a directly
accessible local path, the native engine needs a content-URI-aware stream/provider integration.
Do not silently copy multi-gigabyte user archives as a workaround.

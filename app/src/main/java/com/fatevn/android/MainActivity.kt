package com.fatevn.android

import android.app.AlertDialog
import androidx.activity.ComponentActivity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import java.io.File
import java.io.FileInputStream
import java.util.zip.CRC32
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Build
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.documentfile.provider.DocumentFile

class MainActivity : ComponentActivity() {
    private lateinit var status: TextView
    private lateinit var details: TextView
    private var engineLibraryPath: String? = null
    private var detectedGamePath: String? = null
    private var lastArchiveAudit: String? = null

    private val folderPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { contentResolver.takePersistableUriPermission(uri, flags) }
            inspectFolder(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyImmersiveMode()

        val background = Color.rgb(10, 15, 27)
        val panel = Color.rgb(20, 29, 47)
        val ivory = Color.rgb(241, 237, 224)
        val muted = Color.rgb(166, 176, 195)
        val accent = Color.rgb(190, 65, 76)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(28), dp(22), dp(28), dp(24))
            setBackgroundColor(background)
        }

        val topLine = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "FATEVN"
            textSize = 13f
            letterSpacing = 0.22f
            setTextColor(accent)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val edition = TextView(this).apply {
            text = "LECTEUR DE VISUAL NOVELS"
            textSize = 10f
            letterSpacing = 0.12f
            setTextColor(muted)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        topLine.addView(brand, LinearLayout.LayoutParams(0, dp(28), 1f))
        topLine.addView(edition)

        val heading = TextView(this).apply {
            text = "Votre bibliothèque"
            textSize = 29f
            setTextColor(ivory)
            typeface = Typeface.create("serif", Typeface.NORMAL)
            setPadding(0, dp(18), 0, dp(4))
        }
        val subtitle = TextView(this).apply {
            text = "Retrouvez vos histoires, là où vous les avez laissées."
            textSize = 13f
            setTextColor(muted)
        }

        val gameCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            setBackground(rounded(panel, 18))
        }
        val gameTag = TextView(this).apply {
            text = "JEU CIBLÉ"
            textSize = 10f
            letterSpacing = 0.16f
            setTextColor(accent)
            typeface = Typeface.DEFAULT_BOLD
        }
        val gameTitle = TextView(this).apply {
            text = "Fate/stay night\nRealta Nua Ultimate"
            textSize = 23f
            setTextColor(ivory)
            typeface = Typeface.create("serif", Typeface.BOLD)
            setPadding(0, dp(8), 0, dp(7))
        }
        val gameDescription = TextView(this).apply {
            text = "Sélectionnez le dossier contenant les fichiers du jeu. FateVN vérifiera les archives et les scripts détectables."
            textSize = 13f
            setTextColor(muted)
            setLineSpacing(dp(3).toFloat(), 1f)
        }
        status = TextView(this).apply {
            text = "Aucun dossier de jeu sélectionné"
            textSize = 12f
            setTextColor(ivory)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackground(rounded(Color.rgb(32, 43, 62), 9))
        }
        val choose = Button(this).apply {
            text = "  CHOISIR LE DOSSIER DU JEU  "
            isAllCaps = false
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setBackground(rounded(accent, 10))
            setPadding(dp(12), dp(5), dp(12), dp(5))
            setOnClickListener { folderPicker.launch(null) }
        }
        val launchEngine = Button(this).apply {
            text = "  OUVRIR LE MOTEUR KIRIKIRI  "
            isAllCaps = false
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ivory)
            setBackground(rounded(Color.rgb(48, 61, 83), 10))
            setPadding(dp(12), dp(5), dp(12), dp(5))
            setOnClickListener { openEngine() }
        }
        val safeLaunch = Button(this).apply {
            text = "  DIAGNOSTICER LES PATCHS  "
            isAllCaps = false
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ivory)
            setBackground(rounded(Color.rgb(75, 66, 55), 10))
            setPadding(dp(12), dp(5), dp(12), dp(5))
            setOnClickListener { showPatchCompatibilityDialog() }
        }

        val hdProfile = Button(this).apply {
            text = "  PROFIL HD OPTIMISÉ  "
            isAllCaps = false
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ivory)
            setBackground(rounded(Color.rgb(62, 76, 91), 10))
            setPadding(dp(12), dp(5), dp(12), dp(5))
            setOnClickListener { applyRecommendedHdProfile() }
        }

        val verifyArchives = Button(this).apply {
            text = "  VÉRIFIER L’INTÉGRITÉ DES ARCHIVES  "
            isAllCaps = false
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ivory)
            setBackground(rounded(Color.rgb(62, 76, 91), 10))
            setPadding(dp(12), dp(5), dp(12), dp(5))
            setOnClickListener { verifyPatchArchives(this) }
        }
        val exportReport = Button(this).apply {
            text = "  EXPORTER LE RAPPORT DE COMPATIBILITÉ  "
            isAllCaps = false
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ivory)
            setBackground(rounded(Color.rgb(48, 61, 83), 10))
            setPadding(dp(12), dp(5), dp(12), dp(5))
            setOnClickListener { shareDiagnosticsReport() }
        }
        val restorePatches = Button(this).apply {
            text = "  RESTAURER LES PATCHS  "
            isAllCaps = false
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ivory)
            setBackground(rounded(Color.rgb(48, 61, 83), 10))
            setPadding(dp(12), dp(5), dp(12), dp(5))
            setOnClickListener { restoreDisabledPatches() }
        }
        gameCard.addView(gameTag)
        gameCard.addView(gameTitle)
        gameCard.addView(gameDescription)
        gameCard.addView(space(14))
        gameCard.addView(status)
        gameCard.addView(space(12))
        gameCard.addView(choose)
        gameCard.addView(space(8))
        gameCard.addView(launchEngine)
        gameCard.addView(space(8))
        gameCard.addView(safeLaunch)
        gameCard.addView(space(8))
        gameCard.addView(hdProfile)
        gameCard.addView(space(8))
        gameCard.addView(restorePatches)
        gameCard.addView(space(8))
        gameCard.addView(verifyArchives)
        gameCard.addView(space(8))
        gameCard.addView(exportReport)

        val infoTitle = TextView(this).apply {
            text = "ÉTAT DU PROJET"
            textSize = 10f
            letterSpacing = 0.16f
            setTextColor(accent)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(18), 0, dp(8))
        }
        val info = TextView(this).apply {
            text = "Interface française • Mode plein écran • Analyse des dossiers\n\nMoteur KiriKiri SDL3 embarqué dans cette version alpha. Le lancement de Realta Nua Ultimate, les vidéos et le patch HD restent à tester sur appareil."
            textSize = 12f
            setTextColor(muted)
            setLineSpacing(dp(3).toFloat(), 1f)
        }
        details = TextView(this).apply {
            textSize = 12f
            setTextColor(ivory)
            setPadding(0, dp(12), 0, 0)
            setLineSpacing(dp(2).toFloat(), 1f)
        }

        root.addView(topLine)
        root.addView(heading)
        root.addView(subtitle)
        root.addView(space(18))
        root.addView(gameCard)
        root.addView(infoTitle)
        root.addView(info)
        root.addView(details)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(background)
            addView(root)
        }
        setContentView(scroll)
    }

    private fun openEngine() {
        val libraryPath = engineLibraryPath
        if (libraryPath.isNullOrBlank()) {
            status.text = "Sélectionne d’abord le dossier qui contient data.xp3."
            return
        }
        val gamePath = detectedGamePath
        if (!gamePath.isNullOrBlank()) {
            val activeHd = optionalPatchFiles(File(gamePath)).filter {
                it.name.lowercase().startsWith("patch_hd")
            }
            if (activeHd.size > 1) {
                status.text = "Plusieurs patchs HD sont actifs."
                details.text = "Pour éviter les conflits, active une seule résolution avec PROFIL HD OPTIMISÉ avant d'ouvrir le moteur.\n\n" +
                    activeHd.joinToString("\\n") { describePatch(it) }
                return
            }
        }
        getSharedPreferences("krkrsdl", MODE_PRIVATE)
            .edit()
            .putString("gamedir", libraryPath)
            .apply()
        startActivity(Intent(this, org.tvp.krkrsdl3.MainActivity::class.java))
    }


    private fun isManagedOptionalPatch(file: File): Boolean {
        if (!file.isFile || !file.name.endsWith(".xp3", ignoreCase = true)) return false
        val name = file.name.lowercase()
        return name.startsWith("patch_hd") ||
            name == "patch_op.xp3" ||
            name == "patch_vita_ost.xp3" ||
            name.startsWith("patch_lang_")
    }

    private fun optionalPatchFiles(gameDir: File): List<File> =
        gameDir.listFiles()?.filter(::isManagedOptionalPatch)?.sortedBy { it.name.lowercase() } ?: emptyList()

    private fun hasXp3Header(file: File): Boolean = runCatching {
        val expected = byteArrayOf(
            0x58, 0x50, 0x33, 0x0D, 0x0A, 0x20, 0x0A, 0x1A, 0x8B.toByte(), 0x67, 0x01
        )
        val actual = ByteArray(expected.size)
        FileInputStream(file).use { input ->
            var offset = 0
            while (offset < actual.size) {
                val count = input.read(actual, offset, actual.size - offset)
                if (count <= 0) return@use false
                offset += count
            }
            actual.contentEquals(expected)
        }
    }.getOrDefault(false)

    private fun formatArchiveSize(bytes: Long): String = when {
        bytes >= 1024L * 1024L * 1024L -> "${bytes / (1024L * 1024L * 1024L)} Go"
        bytes >= 1024L * 1024L -> "${bytes / (1024L * 1024L)} Mo"
        bytes >= 1024L -> "${bytes / 1024L} Ko"
        else -> "${bytes} octets"
    }

    private fun describePatch(file: File): String {
        val kind = when (file.name.lowercase()) {
            "patch_hd.xp3" -> "HD 1280 × 960"
            "patch_hd_1600.xp3" -> "HD 1600 × 1200"
            "patch_hd_1920.xp3" -> "HD 1920 × 1440"
            "patch_hd_2400.xp3" -> "HD 2400 × 1800"
            "patch_hd_3200.xp3" -> "HD 3200 × 2400"
            "patch_op.xp3" -> "Vidéos d'ouverture"
            "patch_vita_ost.xp3" -> "OST alternatif"
            else -> "Langue / traduction"
        }
        val signature = if (hasXp3Header(file)) "signature XP3 OK" else "signature XP3 invalide"
        return "$kind · ${formatArchiveSize(file.length())} · $signature · ${file.name}"
    }

    /**
     * Restore only archives renamed by FateVN. Nothing is deleted or overwritten.
     */
    private fun restoreDisabledPatchesIn(gameDir: File): Pair<Int, List<String>> {
        val suffix = ".fatevn-disabled"
        val disabled = gameDir.listFiles()?.filter { file ->
            if (!file.isFile || !file.name.endsWith(suffix, ignoreCase = true)) return@filter false
            val originalName = file.name.dropLast(suffix.length)
            isManagedOptionalPatch(File(file.parentFile, originalName))
        } ?: emptyList()
        var restored = 0
        val conflicts = mutableListOf<String>()
        for (file in disabled) {
            val originalName = file.name.dropLast(suffix.length)
            val original = File(file.parentFile, originalName)
            if (original.exists()) conflicts += originalName
            else if (file.renameTo(original)) restored++
            else conflicts += originalName
        }
        return restored to conflicts
    }

    /**
     * Controlled test: no optional patch, or exactly one optional archive.
     */
    private fun showPatchCompatibilityDialog() {
        val path = detectedGamePath
        if (path.isNullOrBlank()) {
            status.text = "Sélectionne d'abord le dossier du jeu."
            return
        }
        val gameDir = File(path)
        if (!gameDir.isDirectory) {
            status.text = "Le dossier du jeu n'est plus accessible."
            return
        }
        val (_, restoreConflicts) = restoreDisabledPatchesIn(gameDir)
        if (restoreConflicts.isNotEmpty()) {
            status.text = "Restauration incomplète : conflit de fichiers."
            details.text = restoreConflicts.joinToString("\n")
            return
        }
        val patches = optionalPatchFiles(gameDir)
        val labels = listOf("Démarrer sans patch optionnel") + patches.map(::describePatch)
        AlertDialog.Builder(this)
            .setTitle("Diagnostic de compatibilité")
            .setMessage("Pour isoler le problème, FateVN active une seule archive optionnelle à la fois. Les autres sont mises de côté temporairement et pourront être restaurées.")
            .setItems(labels.toTypedArray()) { _, index ->
                launchWithOnlyOptionalPatch(if (index == 0) null else patches[index - 1])
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun launchWithOnlyOptionalPatch(selected: File?) {
        val path = detectedGamePath
        if (path.isNullOrBlank()) return
        val gameDir = File(path)
        if (!gameDir.isDirectory) return

        val (_, restoreConflicts) = restoreDisabledPatchesIn(gameDir)
        if (restoreConflicts.isNotEmpty()) {
            status.text = "Restauration incomplète : conflit de fichiers."
            details.text = restoreConflicts.joinToString("\n")
            return
        }

        val patches = optionalPatchFiles(gameDir)
        if (selected != null && patches.none { it.name == selected.name }) {
            status.text = "L'archive sélectionnée n'est plus disponible."
            return
        }
        if (selected != null && !hasXp3Header(selected)) {
            status.text = "Archive XP3 invalide : test annulé."
            details.text = "La signature XP3 attendue n'a pas été trouvée dans ${selected.name}. Vérifie que le fichier est complet et qu'il s'agit bien d'une archive XP3."
            return
        }

        val disabled = mutableListOf<String>()
        val failed = mutableListOf<String>()
        for (file in patches) {
            if (selected != null && file.name == selected.name) continue
            val backup = File(file.parentFile, file.name + ".fatevn-disabled")
            if (backup.exists() || !file.renameTo(backup)) failed += file.name
            else disabled += file.name
        }

        if (failed.isNotEmpty()) {
            restoreDisabledPatchesIn(gameDir)
            status.text = "Impossible de préparer le test."
            details.text = "Archives non modifiées : " + failed.joinToString(", ")
            return
        }

        details.text = buildString {
            append("TEST DE COMPATIBILITÉ\n\n")
            append("Archive testée : ")
            append(selected?.let(::describePatch) ?: "aucun patch optionnel")
            append("\n\nAutres patchs optionnels temporairement désactivés : ")
            append(if (disabled.isEmpty()) "aucun" else disabled.joinToString(", "))
            append("\n\nLes archives originales sont conservées. Utilise RESTAURER LES PATCHS pour tout remettre.")
        }
        status.text = "Test préparé · ouverture du moteur…"
        openEngine()
    }

    /**
     * HD profile: keep exactly one HD resolution active; leave audio/video/language
     * patches alone so users can keep their preferred extras after diagnosis.
     */
    private fun applyRecommendedHdProfile() {
        val path = detectedGamePath
        if (path.isNullOrBlank()) {
            status.text = "Sélectionne d'abord le dossier du jeu."
            return
        }
        val gameDir = File(path)
        if (!gameDir.isDirectory) return

        val (_, restoreConflicts) = restoreDisabledPatchesIn(gameDir)
        if (restoreConflicts.isNotEmpty()) {
            status.text = "Restauration incomplète : conflit de fichiers."
            details.text = restoreConflicts.joinToString("\n")
            return
        }

        val hdPatches = optionalPatchFiles(gameDir).filter {
            it.name.lowercase().startsWith("patch_hd")
        }
        if (hdPatches.isEmpty()) {
            status.text = "Aucun patch HD reconnu dans ce dossier."
            details.text = "Aucune archive HD optionnelle n'a été détectée."
            return
        }

        val selected = hdPatches.firstOrNull { it.name.equals("patch_hd_1600.xp3", true) }
            ?: hdPatches.firstOrNull { it.name.equals("patch_hd.xp3", true) }
            ?: hdPatches.first()
        if (!hasXp3Header(selected)) {
            status.text = "Archive HD invalide : profil non appliqué."
            details.text = "La signature XP3 attendue n'a pas été trouvée dans ${selected.name}."
            return
        }

        val disabled = mutableListOf<String>()
        val failed = mutableListOf<String>()
        for (file in hdPatches) {
            if (file.name == selected.name) continue
            val backup = File(file.parentFile, file.name + ".fatevn-disabled")
            if (backup.exists() || !file.renameTo(backup)) failed += file.name
            else disabled += file.name
        }

        if (failed.isNotEmpty()) {
            restoreDisabledPatchesIn(gameDir)
            status.text = "Impossible d'appliquer le profil HD."
            details.text = failed.joinToString(", ")
            return
        }

        details.text = buildString {
            append("PROFIL HD\n\nRésolution sélectionnée : ")
            append(describePatch(selected))
            append("\n\nAutres archives HD désactivées : ")
            append(if (disabled.isEmpty()) "aucune" else disabled.joinToString(", "))
            append("\n\nLes patchs d'ouverture, de musique et de langue restent inchangés.")
            append("\nSi le jeu plante encore, utilise le diagnostic pour tester chaque archive séparément.")
        }
        status.text = "Profil HD appliqué · ouverture du moteur…"
        openEngine()
    }

    private fun restoreDisabledPatches() {
        val path = detectedGamePath
        if (path.isNullOrBlank()) {
            status.text = "Sélectionne d'abord le dossier du jeu pour restaurer ses patchs."
            return
        }
        val result = restoreDisabledPatchesIn(File(path))
        status.text = "Patchs restaurés : ${result.first}"
        details.text = if (result.second.isEmpty()) {
            "Toutes les archives désactivées par FateVN ont retrouvé leur nom d'origine."
        } else {
            "Conflits : ${result.second.joinToString(", ")}. Aucun fichier n'a été écrasé."
        }
    }



    private fun crc32(file: File): String {
        val crc = CRC32()
        val buffer = ByteArray(256 * 1024)
        FileInputStream(file).buffered(256 * 1024).use { input ->
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                crc.update(buffer, 0, count)
            }
        }
        return "%08X".format(java.util.Locale.ROOT, crc.value)
    }

    private fun verifyPatchArchives(button: Button) {
        val path = detectedGamePath
        if (path.isNullOrBlank()) {
            status.text = "Sélectionne d'abord le dossier du jeu."
            return
        }
        val gameDir = File(path)
        if (!gameDir.isDirectory) {
            status.text = "Le dossier du jeu n'est plus accessible."
            return
        }
        val archives = (listOf(File(gameDir, "patch.xp3").takeIf { it.isFile }) +
            optionalPatchFiles(gameDir)).filterNotNull().distinctBy { it.name.lowercase() }
        if (archives.isEmpty()) {
            status.text = "Aucune archive de patch à vérifier."
            return
        }

        val referenceCrc = mapOf(
            "patch.xp3" to "71A274D8",
            "patch_hd.xp3" to "62498802",
            "patch_hd_1600.xp3" to "5E2F6E43",
            "patch_hd_1920.xp3" to "EEA27A86",
            "patch_hd_2400.xp3" to "6D30E18B",
            "patch_hd_3200.xp3" to "507D2EE4",
            "patch_lang_english.xp3" to "79608733",
            "patch_lang_english-retrans.xp3" to "F4B5E411",
            "patch_op.xp3" to "94D5A513",
            "patch_vita_ost.xp3" to "F0214F69"
        )

        button.isEnabled = false
        status.text = "Vérification en arrière-plan…"
        details.text = "Calcul CRC-32 en lecture seule. Les archives ne seront ni modifiées ni extraites."
        Thread({
            val report = buildString {
                append("AUDIT DES ARCHIVES XP3\n\n")
                for (file in archives) {
                    append(file.name)
                    append(" · ")
                    append(formatArchiveSize(file.length()))
                    append("\n")
                    append(if (hasXp3Header(file)) "Signature XP3 : OK" else "Signature XP3 : INVALIDE")
                    append("\n")
                    val computed = try {
                        crc32(file)
                    } catch (_: Exception) {
                        append("CRC-32 : erreur de lecture\n\n")
                        continue
                    }
                    append("CRC-32 calculé : ")
                    append(computed)
                    val expected = referenceCrc[file.name.lowercase()]
                    when {
                        expected == null -> append(" · aucune référence publique connue")
                        computed.equals(expected, ignoreCase = true) -> append(" · correspond à la référence publiée")
                        else -> append(" · différent de la référence publiée (autre version ou fichier modifié)")
                    }
                    append("\n\n")
                }
                append("Note : une différence CRC ne prouve pas une corruption. Les références publiées peuvent correspondre à une autre révision d'Ultimate Edition.")
            }
            Handler(Looper.getMainLooper()).post {
                button.isEnabled = true
                lastArchiveAudit = report
                if (!isFinishing) {
                    status.text = "Audit terminé · aucune archive modifiée"
                    details.text = report
                }
            }
        }, "FateVN-XP3-Audit").start()
    }

    private fun shareDiagnosticsReport() {
        val path = detectedGamePath
        if (path.isNullOrBlank()) {
            status.text = "Sélectionne d'abord le dossier du jeu."
            return
        }
        val gameDir = File(path)
        val active = optionalPatchFiles(gameDir)
        val disabled = gameDir.listFiles()?.filter { file ->
            if (!file.isFile || !file.name.endsWith(".xp3.fatevn-disabled", ignoreCase = true)) return@filter false
            val originalName = file.name.removeSuffix(".fatevn-disabled")
            isManagedOptionalPatch(File(file.parentFile, originalName))
        } ?: emptyList()
        val logCandidates = listOf(
            File(gameDir, "savedata/krkr.console.log"),
            File(gameDir, "krkr.console.log")
        )
        val logFile = logCandidates.firstOrNull { it.isFile }
        val logText = logFile?.let {
            runCatching { it.readText(Charsets.UTF_8).takeLast(24000) }
                .getOrDefault("Impossible de lire le journal KiriKiri.")
        } ?: "Aucun journal trouvé. Lance le jeu au moins une fois avec cette version pour générer le journal."

        val report = buildString {
            append("FateVN — rapport de compatibilité\n")
            append("Android : \${Build.VERSION.RELEASE} (API \${Build.VERSION.SDK_INT})\n")
            append("Appareil : \${Build.MANUFACTURER} \${Build.MODEL}\n")
            append("Archives optionnelles actives :\n")
            if (active.isEmpty()) append("Aucune\n")
            active.forEach { append("• \${describePatch(it)}\n") }
            append("Archives mises de côté par FateVN :\n")
            if (disabled.isEmpty()) append("Aucune\n")
            disabled.forEach { append("• \${it.name} (\${formatArchiveSize(it.length())})\n") }
            lastArchiveAudit?.let {
                append("\nDernier audit CRC-32 :\n")
                append(it)
                append("\n")
            }
            append("\nJournal KiriKiri (fin du fichier) :\n")
            append(logText)
        }

        AlertDialog.Builder(this)
            .setTitle("Rapport de compatibilité")
            .setMessage("Le rapport contient les noms et tailles des archives, le modèle de l'appareil, l'audit CRC-32 et les dernières lignes du journal KiriKiri. Vérifie son contenu avant de le partager.")
            .setPositiveButton("Partager") { _, _ ->
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "FateVN — rapport de compatibilité")
                    putExtra(Intent.EXTRA_TEXT, report)
                }
                startActivity(Intent.createChooser(send, "Partager le rapport"))
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun inspectFolder(uri: Uri) {
        status.text = "Dossier sélectionné · Analyse en arrière-plan…"
        details.text = "Recherche des archives et scripts KiriKiri. L'interface reste disponible pendant l'analyse."
        Thread({
            val root = DocumentFile.fromTreeUri(this, uri)
            if (root == null || !root.isDirectory) {
                runOnUiThread { status.text = "Impossible d'ouvrir ce dossier." }
                return@Thread
            }

            val matches = mutableListOf<String>()
            var visited = 0
            val maxVisited = 20_000

            fun findGameRoot(directory: DocumentFile, depth: Int): DocumentFile? {
                if (depth > 8 || visited >= maxVisited) return null
                val children = runCatching { directory.listFiles() }.getOrDefault(emptyArray())
                if (children.size > maxVisited - visited) return null
                visited += children.size
                if (children.any {
                        it.isFile && it.name?.equals("data.xp3", ignoreCase = true) == true
                    }) return directory
                for (child in children) {
                    if (child.isDirectory) {
                        val found = findGameRoot(child, depth + 1)
                        if (found != null) return found
                    }
                }
                return null
            }

            val gameRoot = findGameRoot(root, 0)
            val gamePath = gameRoot?.let { documentTreeToPath(it.uri) }

            fun walk(directory: DocumentFile, depth: Int) {
                if (depth > 12 || visited >= maxVisited) return
                val children = runCatching { directory.listFiles() }.getOrDefault(emptyArray())
                for (file in children) {
                    if (visited++ >= maxVisited) break
                    if (file.isDirectory) {
                        walk(file, depth + 1)
                    } else {
                        val name = file.name ?: continue
                        val lower = name.lowercase()
                        if ((lower.endsWith(".xp3") && lower != "patch_h.xp3") ||
                            lower == "startup.tjs" || lower.endsWith(".ks")) {
                            matches += name
                        }
                    }
                }
            }

            walk(root, 0)
            val unique = matches.distinct().sorted()
            val libraryPath = if (!gamePath.isNullOrBlank()) File(gamePath).parent else null
            val resultStatus = if (gameRoot != null && !libraryPath.isNullOrBlank()) {
                "Jeu détecté · \${gameRoot.name ?: "Dossier du jeu"}"
            } else {
                "Dossier analysé · data.xp3 introuvable"
            }
            val resultDetails = buildString {
                append("RÉSULTAT DE L'ANALYSE\n\n")
                append("Fichiers liés à KiriKiri trouvés : \${unique.size}\n\n")
                if (unique.isEmpty()) {
                    append("Aucun fichier XP3, TJS ou KS trouvé dans ce dossier ou ses sous-dossiers.")
                } else {
                    append(unique.take(100).joinToString("\n"))
                    if (unique.size > 100) append("\n… et \${unique.size - 100} autres fichiers")
                }
                if (gameRoot != null && !libraryPath.isNullOrBlank()) {
                    append("\n\nDossier du jeu reconnu : \${gameRoot.name}\nLe lanceur sera ouvert sur son dossier parent pour éviter les sous-dossiers bonus.")
                } else {
                    append("\n\nJe n'ai pas trouvé data.xp3. Sélectionne le dossier exact de Realta Nua Ultimate.")
                }
                val hdCount = gamePath?.let { dir ->
                    File(dir).listFiles()?.count {
                        it.isFile && it.name.lowercase().startsWith("patch_hd") &&
                            it.name.lowercase().endsWith(".xp3")
                    } ?: 0
                } ?: 0
                if (hdCount > 1) {
                    append("\n\n⚠ Plusieurs patchs HD sont présents. Ultimate Edition recommande une seule résolution active.")
                }
                append("\n\nLa détection des fichiers ne garantit pas encore leur compatibilité avec le moteur.")
            }

            runOnUiThread {
                detectedGamePath = gamePath
                engineLibraryPath = libraryPath
                status.text = resultStatus
                details.text = resultDetails
            }
        }, "FateVN-Folder-Scan").start()
    }

    private fun documentTreeToPath(uri: Uri): String? = runCatching {
        val documentId = DocumentsContract.getTreeDocumentId(uri)
        val parts = documentId.split(":", limit = 2)
        val volume = parts[0]
        val base = if (volume.equals("primary", ignoreCase = true)) {
            Environment.getExternalStorageDirectory().absolutePath
        } else {
            "/storage/$volume"
        }
        val relative = if (parts.size > 1) Uri.decode(parts[1]) else ""
        File(base, relative).absolutePath
    }.getOrNull()

    private fun applyImmersiveMode() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun space(height: Int): View = View(this).apply {
        this.layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}

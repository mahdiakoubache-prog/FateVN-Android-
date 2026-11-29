package com.fatevn.android

import androidx.activity.ComponentActivity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import java.io.File
import android.os.Bundle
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
            text = "  TESTER SANS PATCHS OPTIONNELS  "
            isAllCaps = false
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ivory)
            setBackground(rounded(Color.rgb(75, 66, 55), 10))
            setPadding(dp(12), dp(5), dp(12), dp(5))
            setOnClickListener { launchWithoutOptionalPatches() }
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
        gameCard.addView(restorePatches)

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
        getSharedPreferences("krkrsdl", MODE_PRIVATE)
            .edit()
            .putString("gamedir", libraryPath)
            .apply()
        startActivity(Intent(this, org.tvp.krkrsdl3.MainActivity::class.java))
    }

    /**
     * Essai réversible : met temporairement de côté les patchs facultatifs.
     * Le patch.xp3 principal n'est jamais touché.
     */
    private fun launchWithoutOptionalPatches() {
        val path = detectedGamePath
        if (path.isNullOrBlank()) {
            status.text = "Sélectionne d’abord le dossier qui contient data.xp3."
            return
        }
        val gameDir = File(path)
        if (!gameDir.isDirectory) {
            status.text = "Le dossier du jeu n’est plus accessible."
            return
        }

        val optional = gameDir.listFiles()?.filter { file ->
            if (!file.isFile) return@filter false
            val name = file.name.lowercase()
            name.endsWith(".xp3") && (
                name.startsWith("patch_hd") ||
                name == "patch_op.xp3" ||
                name == "patch_vita_ost.xp3" ||
                name.startsWith("patch_lang_")
            )
        } ?: emptyList()

        val disabled = mutableListOf<String>()
        val failed = mutableListOf<String>()
        for (file in optional) {
            val backup = File(file.parentFile, file.name + ".fatevn-disabled")
            if (backup.exists()) {
                disabled += file.name
            } else if (file.renameTo(backup)) {
                disabled += file.name
            } else {
                failed += file.name
            }
        }

        details.text = buildString {
            append("TEST DE COMPATIBILITÉ\n\n")
            append("Patchs facultatifs temporairement désactivés : ")
            append(if (disabled.isEmpty()) "aucun" else disabled.joinToString(", "))
            if (failed.isNotEmpty()) {
                append("\nImpossible de désactiver : ${failed.joinToString(", ")}")
            }
            append("\n\nLe patch.xp3 principal et les archives de données n’ont pas été modifiés.")
            append("\nPour remettre les fichiers à leur place, utilise RESTAURER LES PATCHS.")
        }
        status.text = "Test sans patchs facultatifs · lancement…"
        openEngine()
    }

    private fun restoreDisabledPatches() {
        val path = detectedGamePath
        if (path.isNullOrBlank()) {
            status.text = "Sélectionne d’abord le dossier du jeu pour restaurer ses patchs."
            return
        }
        val gameDir = File(path)
        val disabled = gameDir.listFiles()?.filter {
            it.isFile && it.name.endsWith(".xp3.fatevn-disabled", ignoreCase = true)
        } ?: emptyList()
        var restored = 0
        val conflicts = mutableListOf<String>()
        for (file in disabled) {
            val originalName = file.name.removeSuffix(".fatevn-disabled")
            val original = File(file.parentFile, originalName)
            if (original.exists()) {
                conflicts += originalName
            } else if (file.renameTo(original)) {
                restored++
            } else {
                conflicts += originalName
            }
        }
        status.text = "Patchs restaurés : $restored"
        details.text = if (conflicts.isEmpty()) {
            "Tous les patchs désactivés par FateVN ont retrouvé leur nom d’origine."
        } else {
            "Conflits : ${conflicts.joinToString(", ")}. Les fichiers concernés n’ont pas été écrasés."
        }
    }

    private fun inspectFolder(uri: Uri) {
        val root = DocumentFile.fromTreeUri(this, uri)
        if (root == null || !root.isDirectory) {
            status.text = "Impossible d'ouvrir ce dossier."
            return
        }

        status.text = "Dossier sélectionné · Analyse en cours…"
        val matches = mutableListOf<String>()
        var visited = 0
        val maxVisited = 20_000

        // Recherche data.xp3 dans une arborescence raisonnable :
        // certaines installations ajoutent un ou plusieurs dossiers intermédiaires.
        fun findGameRoot(directory: DocumentFile, depth: Int): DocumentFile? {
            if (depth > 8 || visited >= maxVisited) return null
            val children = directory.listFiles()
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

        // Le lanceur affiche les sous-dossiers du répertoire choisi :
        // on lui transmet le parent du jeu, pas un sous-dossier bonus.
        val gameRoot = findGameRoot(root, 0)
        val gamePath = gameRoot?.let { documentTreeToPath(it.uri) }
        detectedGamePath = gamePath
        engineLibraryPath = if (!gamePath.isNullOrBlank()) File(gamePath).parent else null

        fun walk(directory: DocumentFile, depth: Int) {
            if (depth > 12 || visited >= maxVisited) return
            for (file in directory.listFiles()) {
                if (visited++ >= maxVisited) break
                if (file.isDirectory) {
                    walk(file, depth + 1)
                } else {
                    val name = file.name ?: continue
                    val lower = name.lowercase()
                    if (lower.endsWith(".xp3") || lower == "startup.tjs" || lower.endsWith(".ks")) {
                        matches += name
                    }
                }
            }
        }

        walk(root, 0)
        val unique = matches.distinct().sorted()
        status.text = if (gameRoot != null && engineLibraryPath != null) {
            "Jeu détecté · ${gameRoot.name ?: "Dossier du jeu"}"
        } else {
            "Dossier analysé · data.xp3 introuvable"
        }
        details.text = buildString {
            append("RÉSULTAT DE L'ANALYSE\n\n")
            append("Fichiers liés à KiriKiri trouvés : ${unique.size}\n\n")
            if (unique.isEmpty()) {
                append("Aucun fichier XP3, TJS ou KS trouvé dans ce dossier ou ses sous-dossiers.")
            } else {
                append(unique.take(100).joinToString("\n"))
                if (unique.size > 100) append("\n… et ${unique.size - 100} autres fichiers")
            }
            if (gameRoot != null && engineLibraryPath != null) {
                append("\n\nDossier du jeu reconnu : ${gameRoot.name}\nLe lanceur sera ouvert sur son dossier parent pour éviter les sous-dossiers bonus.")
            } else {
                append("\n\nJe n'ai pas trouvé data.xp3 à la racine du dossier sélectionné ni dans ses sous-dossiers immédiats. Sélectionne le dossier exact de Realta Nua Ultimate.")
            }
            append("\n\nLa détection des fichiers ne garantit pas encore leur compatibilité avec le moteur.")
        }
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

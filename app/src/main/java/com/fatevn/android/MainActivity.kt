package com.fatevn.android

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.documentfile.provider.DocumentFile

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var details: TextView

    private val folderPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                contentResolver.takePersistableUriPermission(uri, flags)
            }
            inspectFolder(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyImmersiveMode()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 24, 32, 24)
        }

        val title = TextView(this).apply {
            text = "FateVN"
            textSize = 30f
        }
        status = TextView(this).apply {
            text = "Sélectionne le dossier de jeu de Realta Nua Ultimate."
            textSize = 16f
            setPadding(0, 18, 0, 18)
        }
        val choose = Button(this).apply {
            text = "Choisir le dossier du jeu"
            setOnClickListener { folderPicker.launch(null) }
        }
        details = TextView(this).apply {
            textSize = 14f
            setPadding(0, 18, 0, 0)
        }

        root.addView(title)
        root.addView(status)
        root.addView(choose)
        root.addView(details)

        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
    }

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

    private fun inspectFolder(uri: Uri) {
        val root = DocumentFile.fromTreeUri(this, uri)
        if (root == null || !root.isDirectory) {
            status.text = "Impossible d'ouvrir ce dossier."
            return
        }

        status.text = "Dossier sélectionné. Analyse des fichiers…"
        val matches = mutableListOf<String>()
        var visited = 0
        val maxVisited = 20_000

        fun walk(directory: DocumentFile, depth: Int) {
            if (depth > 12 || visited >= maxVisited) return
            for (file in directory.listFiles()) {
                if (visited++ >= maxVisited) break
                if (file.isDirectory) {
                    walk(file, depth + 1)
                } else {
                    val name = file.name ?: continue
                    val lower = name.lowercase()
                    if (lower.endsWith(".xp3") ||
                        lower == "startup.tjs" ||
                        lower.endsWith(".ks")) {
                        matches += name
                    }
                }
            }
        }

        walk(root, 0)
        val unique = matches.distinct().sorted()
        details.text = buildString {
            append("Fichiers analysés : $visited\n")
            append("Fichiers liés à KiriKiri trouvés : ${unique.size}\n\n")
            if (unique.isEmpty()) {
                append("Aucun fichier XP3, TJS ou KS trouvé dans ce dossier ou ses sous-dossiers.")
            } else {
                append(unique.take(100).joinToString("\n"))
                if (unique.size > 100) append("\n… et ${unique.size - 100} autres")
            }
            append("\n\nRemarque : la détection des archives ne garantit pas que le jeu puisse déjà être lancé. L'intégration du moteur KiriKiri est encore en cours.")
        }
    }
}

package com.fatevn.android

import androidx.activity.ComponentActivity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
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
    private lateinit var report: TextView
    private lateinit var scanButton: Button
    private var selectedTree: Uri? = null

    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { contentResolver.takePersistableUriPermission(uri, flags) }
            selectedTree = uri
            getSharedPreferences("fatevn", MODE_PRIVATE).edit().putString("tree_uri", uri.toString()).apply()
            inspect(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)

        val bg = Color.rgb(12, 13, 22)
        val panel = Color.rgb(25, 27, 42)
        val ivory = Color.rgb(245, 239, 229)
        val muted = Color.rgb(166, 169, 184)
        val red = Color.rgb(190, 45, 59)
        fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
        fun text(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }
        fun gap(h: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(h)) }
        fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
            setColor(color); cornerRadius = dp(radius).toFloat()
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(30), dp(24), dp(30), dp(24))
            setBackgroundColor(bg)
        }
        val brand = text("F A T E V N", 13f, red, true)
        val eyebrow = text("LECTEUR VISUAL NOVEL · ANDROID", 10f, muted)
        val hero = text("Une nuit,\nune histoire.", 34f, ivory).apply {
            typeface = Typeface.create("serif", Typeface.NORMAL)
            setLineSpacing(dp(1).toFloat(), 1f)
        }
        val intro = text("Votre bibliothèque Realta Nua, préparée pour une lecture confortable sur mobile.", 14f, muted)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(20), dp(22), dp(20))
            background = rounded(panel, 20)
        }
        card.addView(text("VOTRE JEU", 10f, red, true))
        card.addView(gap(8))
        card.addView(text("Fate/stay night", 25f, ivory).apply { typeface = Typeface.create("serif", Typeface.BOLD) })
        card.addView(text("Realta Nua · Ultimate Edition", 14f, muted))
        card.addView(gap(16))
        status = text("Aucun dossier sélectionné", 13f, ivory).apply {
            setPadding(dp(13), dp(12), dp(13), dp(12))
            background = rounded(Color.rgb(37, 39, 56), 10)
        }
        card.addView(status)
        card.addView(gap(14))
        scanButton = Button(this).apply {
            text = "Choisir le dossier du jeu"
            isAllCaps = false
            textSize = 14f
            setTextColor(Color.WHITE)
            background = rounded(red, 12)
            setPadding(dp(12), dp(7), dp(12), dp(7))
            setOnClickListener { picker.launch(selectedTree) }
        }
        card.addView(scanButton)
        content.addView(brand)
        content.addView(gap(5))
        content.addView(eyebrow)
        content.addView(gap(22))
        content.addView(hero)
        content.addView(gap(9))
        content.addView(intro)
        content.addView(gap(22))
        content.addView(card)
        content.addView(gap(18))
        content.addView(text("ANALYSE AUTOMATIQUE", 10f, red, true))
        content.addView(gap(7))
        report = text("Choisissez le dossier contenant data.xp3. FateVN analysera les archives et repérera les patches sans modifier vos fichiers.", 13f, muted)
        report.setLineSpacing(dp(4).toFloat(), 1f)
        content.addView(report)
        content.addView(gap(18))
        content.addView(text("MOTEUR KIRIKIRI", 10f, red, true))
        content.addView(gap(6))
        val engineNote = text("Le lanceur et l'analyse XP3 sont en cours de stabilisation. Le moteur n'est pas encore intégré à cette version : aucun lancement de jeu ne sera simulé.", 12f, muted)
        engineNote.setLineSpacing(dp(3).toFloat(), 1f)
        content.addView(engineNote)
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(content) }
        setContentView(scroll)

        val saved = getSharedPreferences("fatevn", MODE_PRIVATE).getString("tree_uri", null)
        if (saved != null) {
            val uri = runCatching { Uri.parse(saved) }.getOrNull()
            if (uri != null && contentResolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }) {
                selectedTree = uri
                inspect(uri)
            }
        }
    }

    private fun inspect(uri: Uri) {
        status.text = "Analyse du dossier en cours…"
        report.text = "Lecture seule · recherche de data.xp3, des archives XP3 et des scripts."
        scanButton.isEnabled = false
        Thread({
            val root = DocumentFile.fromTreeUri(this, uri)
            var visited = 0
            val maxFiles = 25000
            var game: DocumentFile? = null
            val archives = mutableListOf<Pair<String, Long>>()
            val scripts = mutableListOf<String>()
            fun walk(dir: DocumentFile, depth: Int) {
                if (depth > 10 || visited >= maxFiles) return
                val children = runCatching { dir.listFiles() }.getOrDefault(emptyArray())
                for (child in children) {
                    if (visited++ >= maxFiles) break
                    if (child.isDirectory) walk(child, depth + 1)
                    else {
                        val name = child.name ?: continue
                        if (name.equals("data.xp3", true)) game = child.parentFile
                        if (name.endsWith(".xp3", true)) archives += name to child.length()
                        if (name.equals("startup.tjs", true) || name.endsWith(".ks", true)) scripts += name
                    }
                }
            }
            if (root != null) walk(root, 0)
            val patches = archives.filter { (name, _) ->
                name.startsWith("patch", true) || name.startsWith("plugin", true)
            }.sortedBy { it.first.lowercase() }
            val lines = buildString {
                append("FICHIERS XP3 : ${archives.size}\n")
                append("SCRIPTS TJS / KS : ${scripts.size}\n")
                append("DOSSIER DU JEU : ${if (game != null) "data.xp3 détecté" else "non identifié"}\n\n")
                if (patches.isEmpty()) append("Aucun patch XP3 reconnu.")
                else {
                    append("ARCHIVES DE PATCH DÉTECTÉES\n")
                    patches.forEach { (name, bytes) -> append("• $name · ${formatSize(bytes)}\n") }
                }
                if (visited >= maxFiles) append("\nAnalyse arrêtée par sécurité après $maxFiles éléments.")
                append("\n\nAnalyse en lecture seule : aucun fichier renommé, déplacé ou supprimé.")
                append("\nLa détection du nom d'un patch ne garantit pas encore sa compatibilité.")
            }
            runOnUiThread {
                scanButton.isEnabled = true
                status.text = if (game != null) "Dossier du jeu détecté" else "Dossier analysé · jeu non identifié"
                report.text = lines
            }
        }, "FateVN-Scan").start()
    }

    private fun formatSize(bytes: Long): String = when {
        bytes >= 1024L * 1024L * 1024L -> "${bytes / (1024L * 1024L * 1024L)} Go"
        bytes >= 1024L * 1024L -> "${bytes / (1024L * 1024L)} Mo"
        bytes >= 1024L -> "${bytes / 1024L} Ko"
        else -> "$bytes o"
    }
}

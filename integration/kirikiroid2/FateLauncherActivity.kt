package org.github.krkr2

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import org.tvp.kirikiri2.KR2Activity
import java.io.File

/**
 * FateVN's lightweight library front-end.
 *
 * The actual renderer and KiriKiri runtime remain in KR2Activity/MainActivity.
 * A selected game directory is remembered; the native engine receives its
 * startup path directly on subsequent launches.
 */
class FateLauncherActivity : ComponentActivity() {
    private var pendingFolderPicker = false
    private var pendingLaunchPath: String? = null
    private lateinit var status: TextView
    private lateinit var primaryAction: Button

    private val folderPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri == null) {
            status.text = "Aucun dossier sélectionné."
            return@registerForActivityResult
        }
        runCatching {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        val selected = runCatching { uriToPath(uri) }.getOrNull()
        val gameDir = selected?.let(::findGameRoot)
        if (gameDir == null) {
            status.text = "Je n'ai pas trouvé startup.tjs ou data.xp3 dans ce dossier."
            return@registerForActivityResult
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putString(KEY_GAME_DIR, gameDir.absolutePath)
            .apply()
        launchGame(gameDir)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyImmersive()
        showLibrary()
        val saved = getSharedPreferences(PREFS, MODE_PRIVATE)
            .getString(KEY_GAME_DIR, null)
        if (!saved.isNullOrBlank()) {
            val gameDir = findGameRoot(File(saved))
            if (gameDir != null) {
                ensurePermissionAndLaunch(gameDir)
                return
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            Environment.isExternalStorageManager()
        ) {
            val launch = pendingLaunchPath
            if (launch != null) {
                pendingLaunchPath = null
                launchGame(File(launch))
            } else if (pendingFolderPicker) {
                pendingFolderPicker = false
                folderPicker.launch(null)
            }
        }
    }

    private fun showLibrary() {
        val bg = Color.rgb(10, 14, 25)
        val panel = Color.rgb(22, 29, 45)
        val ivory = Color.rgb(244, 239, 226)
        val muted = Color.rgb(164, 174, 192)
        val red = Color.rgb(178, 55, 68)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(30), dp(28), dp(30))
            setBackgroundColor(bg)
        }
        val brand = TextView(this).apply {
            text = "F A T E V N"
            textSize = 12f
            letterSpacing = 0.18f
            setTextColor(red)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val title = TextView(this).apply {
            text = "Fate/stay night"
            textSize = 31f
            setTextColor(ivory)
            typeface = Typeface.create("serif", Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(15), 0, dp(4))
        }
        val edition = TextView(this).apply {
            text = "REALTA NUA · ULTIMATE EDITION"
            textSize = 10f
            letterSpacing = 0.12f
            setTextColor(muted)
            gravity = Gravity.CENTER
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(22), dp(22), dp(22))
            background = rounded(panel, 20)
        }
        val explanation = TextView(this).apply {
            text = "Sélectionne le dossier du jeu une seule fois. FateVN mémorisera son emplacement et lancera directement le moteur Kirikiroid2."
            textSize = 14f
            setTextColor(ivory)
            gravity = Gravity.CENTER
            setLineSpacing(dp(4).toFloat(), 1f)
        }
        status = TextView(this).apply {
            text = "En attente du dossier de jeu"
            textSize = 12f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, dp(16))
        }
        primaryAction = Button(this).apply {
            text = "Choisir le dossier du jeu"
            isAllCaps = false
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = rounded(red, 12)
            setPadding(dp(18), dp(8), dp(18), dp(8))
            setOnClickListener { requestPermissionThenPick() }
        }
        card.addView(explanation)
        card.addView(status)
        card.addView(primaryAction)
        root.addView(brand)
        root.addView(title)
        root.addView(edition)
        root.addView(space(28))
        root.addView(card)
        setContentView(root)
    }

    private fun requestPermissionThenPick() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            !Environment.isExternalStorageManager()
        ) {
            pendingFolderPicker = true
            val intent = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.fromParts("package", packageName, null)
            )
            startActivity(intent)
            return
        }
        folderPicker.launch(null)
    }

    private fun ensurePermissionAndLaunch(gameDir: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            !Environment.isExternalStorageManager()
        ) {
            pendingLaunchPath = gameDir.absolutePath
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.fromParts("package", packageName, null)
                )
            )
            return
        }
        launchGame(gameDir)
    }

    private fun launchGame(gameDir: File) {
        // Realta Nua is an XP3-based build: prefer its main data archive
        // when present, while retaining the fork's standard folder fallback.
        val dataArchive = File(gameDir, "data.xp3")
        val explicitStartup = dataArchive.takeIf { it.isFile }?.absolutePath
        when (val resolved = GameResolver.resolve(gameDir.absolutePath, explicitStartup)) {
            is GameResolver.Result.Error -> {
                status.text = "Impossible de lancer ce dossier : ${resolved.message}"
                return
            }
            is GameResolver.Result.Ok -> {
                // The 2400px Realta Nua asset set expects Fate64.exe identity.
                // Prefer it only when both files are actually present.
                val hd2400 = File(gameDir, "patch_hd_2400.xp3")
                val fate64 = File(gameDir, "Fate64.exe")
                val executablePath = if (hd2400.isFile && fate64.isFile) {
                    fate64.absolutePath
                } else {
                    resolved.executablePath
                }
                KR2Activity.setStartupPath(resolved.bootPath, executablePath)
            }
        }
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        })
        finish()
    }

    private fun uriToPath(uri: Uri): File {
        val documentId = DocumentsContract.getTreeDocumentId(uri)
        val parts = documentId.split(":", limit = 2)
        val volume = parts.first()
        val base = if (volume.equals("primary", ignoreCase = true)) {
            Environment.getExternalStorageDirectory()
        } else {
            File("/storage", volume)
        }
        val relative = if (parts.size > 1) Uri.decode(parts[1]) else ""
        return File(base, relative).canonicalFile
    }

    private fun findGameRoot(root: File): File? {
        if (!root.isDirectory || !root.canRead()) return null
        var visited = 0
        fun search(dir: File, depth: Int): File? {
            if (depth > 6 || visited > 12_000) return null
            visited++
            if (File(dir, "startup.tjs").isFile || File(dir, "data.xp3").isFile) {
                return dir.canonicalFile
            }
            val children = dir.listFiles()?.filter { it.isDirectory && !it.isHidden }
                ?.sortedBy { it.name.lowercase() } ?: return null
            for (child in children) {
                search(child, depth + 1)?.let { return it }
            }
            return null
        }
        return search(root, 0)
    }

    private fun applyImmersive() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersive()
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val PREFS = "fatevn_library"
        private const val KEY_GAME_DIR = "game_directory"
    }
}

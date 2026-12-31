package dev.shony.openemulator

import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import com.swordfish.libretrodroid.ShaderConfig
import dev.shony.openemulator.ui.ZetaConsole
import dev.shony.openemulator.ui.ZetaTheme
import java.io.File
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private var emulatorError by mutableStateOf<String?>(null)
    private var activeRetroView: GLRetroView? = null

    private val openRom = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) loadRom(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility =
            (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
        showLibraryScreen()
    }

    private fun showLibraryScreen() {
        activeRetroView?.let { oldView ->
            lifecycle.removeObserver(oldView)
            activeRetroView = null
        }
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        val title = TextView(this).apply {
            text = "Open Emulator"
            textSize = 26f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        val description = TextView(this).apply {
            text = "Elegí una ROM de Game Boy Advance para comenzar."
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(20))
        }
        val button = Button(this).apply {
            text = "Abrir archivo .gba"
            setOnClickListener { openRom.launch(arrayOf("*/*")) }
        }
        content.addView(title)
        content.addView(description)
        content.addView(button)
        root.addView(content, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        setContentView(root)
    }

    private fun loadRom(uri: Uri) {
        try {
            val romDirectory = File(filesDir, "roms").apply { mkdirs() }
            val displayName = queryDisplayName(uri) ?: "game.gba"
            val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val romFile = File(romDirectory, safeName)
            contentResolver.openInputStream(uri)?.use { input ->
                romFile.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Android no pudo abrir el archivo seleccionado.")

            val systemDirectory = File(filesDir, "system").apply { mkdirs() }
            val savesDirectory = File(filesDir, "saves").apply { mkdirs() }
            val config = GLRetroViewData(this).apply {
                coreFilePath = "libmgba_libretro_android.so"
                gameFilePath = romFile.absolutePath
                this.systemDirectory = systemDirectory.absolutePath
                this.savesDirectory = savesDirectory.absolutePath
                shader = ShaderConfig.Sharp
                preferLowLatencyAudio = true
                skipDuplicateFrames = false
            }

            val retroView = GLRetroView(this, config)
            activeRetroView = retroView
            lifecycle.addObserver(retroView)
            emulatorError = null

            setContent {
                ZetaTheme {
                    Box(Modifier.fillMaxSize()) {
                        ZetaConsole(
                            view = retroView,
                            title = romFile.nameWithoutExtension,
                            onMenu = { showLibraryScreen() },
                            onKey = { keyCode, pressed ->
                                retroView.sendKeyEvent(
                                    if (pressed) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP,
                                    keyCode
                                )
                            }
                        )
                        emulatorError?.let { message ->
                            Text(
                                text = message,
                                color = ComposeColor.White,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(10.dp)
                            )
                        }
                    }
                }
            }
            observeEmulatorErrors(retroView)
        } catch (error: Exception) {
            showError(error.message ?: "No se pudo abrir la ROM.")
        }
    }

    private fun observeEmulatorErrors(view: GLRetroView) {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                view.getGLRetroErrors().collect { code ->
                    runOnUiThread { emulatorError = "Error de LibretroDroid: $code" }
                }
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) return cursor.getString(index)
                }
            }
        return null
    }

    private fun showError(message: String) {
        val text = TextView(this).apply {
            this.text = "Error: $message"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(text, FrameLayout.LayoutParams(-1, -1))
        })
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}

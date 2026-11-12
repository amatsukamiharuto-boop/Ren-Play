package com.hitoya.renplay.runtime.host

import android.os.Bundle
import android.os.Process
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.hitoya.renplay.feature.cheatmenu.CheatController
import com.hitoya.renplay.feature.cheatmenu.GameHud
import com.hitoya.renplay.feature.controls.HudState
import com.hitoya.renplay.feature.controls.HudStore
import com.hitoya.renplay.feature.launcher.HookInstaller
import com.hitoya.renplay.runtime.bridge.CheatClient
import com.hitoya.renplay.ui.theme.Neon
import com.hitoya.renplay.ui.theme.RenPlayTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Host game: menampilkan surface runtime + HUD Compose (tombol virtual & menu cheat) di jendela yang sama,
 * jadi izin SYSTEM_ALERT_WINDOW tidak diperlukan.
 */
abstract class BaseGameActivity : ComponentActivity() {

    private lateinit var args: GameLaunchArgs
    private lateinit var runtime: GameRuntime
    private val client = CheatClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val parsed = GameLaunchArgs.from(intent)
        if (parsed == null) {
            finish()
            return
        }
        args = parsed

        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        runtime = NativeGameRuntime(this)
        val controller = CheatController(client, lifecycleScope)
        val hud = HudState(HudStore(this))
        val socketPath = File(noBackupFilesDir, "hitoya_${args.major}.sock").path

        setContent {
            RenPlayTheme {
                var result by remember { mutableStateOf<StartResult?>(null) }
                LaunchedEffect(Unit) {
                    val r = withContext(Dispatchers.Default) {
                        // Ekstrak runtime (sekali) dan beri tahu lapisan native lokasinya.
                        RuntimeInstaller.ensure(this@BaseGameActivity, args.major)?.let {
                            runCatching { android.system.Os.setenv("RENPLAY_RUNTIME_DIR", it.path, true) }
                        }
                        runtime.start(args, socketPath)
                    }
                    result = r
                    if (r is StartResult.Ok) controller.start(socketPath)
                }
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    AndroidView(factory = { runtime.createView(it) }, modifier = Modifier.fillMaxSize())
                    when (val r = result) {
                        is StartResult.Failed -> ErrorPanel(r.message) { finish() }
                        is StartResult.Ok -> GameHud(controller, hud) { code, down -> sendKey(code, down) }
                        null -> Unit
                    }
                }
            }
        }
    }

    /** Meneruskan tombol virtual ke runtime seolah-olah dari keyboard. */
    private fun sendKey(code: Int, down: Boolean) {
        dispatchKeyEvent(KeyEvent(if (down) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP, code))
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing && ::args.isInitialized) {
            client.close()
            runCatching { runtime.stop() }
            HookInstaller.uninstall(File(args.workDir))
            // Interpreter Python tidak bisa di-restart: akhiri proses :game agar game berikutnya bersih.
            Process.killProcess(Process.myPid())
        }
    }
}

@Composable
private fun ErrorPanel(message: String, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Neon.Bg), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Cannot start game", color = Neon.Magenta)
            Text(message, color = Neon.Text, modifier = Modifier.padding(vertical = 12.dp))
            Button(onClick = onClose) { Text("Back") }
        }
    }
}

package com.hitoya.renplay.runtime.host

import android.os.Bundle
import android.os.Process
import android.view.KeyEvent
import android.view.ViewGroup
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.hitoya.renplay.feature.cheatmenu.CheatController
import com.hitoya.renplay.feature.cheatmenu.GameHud
import com.hitoya.renplay.feature.controls.HudState
import com.hitoya.renplay.feature.controls.HudStore
import com.hitoya.renplay.feature.launcher.HookInstaller
import com.hitoya.renplay.runtime.bridge.CheatClient
import com.hitoya.renplay.ui.i18n.LocalStr
import com.hitoya.renplay.ui.i18n.strFor
import com.hitoya.renplay.ui.theme.Neon
import com.hitoya.renplay.ui.theme.RenPlayTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.renpy.android.PythonSDLActivity
import java.io.File

/**
 * Host game: turunan PythonSDLActivity resmi Ren'Py (SDL + Python di librenpython.so),
 * ditambah HUD Compose (menu cheat + tombol virtual) di atasnya, tanpa izin overlay.
 *
 * Cara game dimuat:
 *  - Engine Ren'Py + stdlib Python datang dari private.mp3 (dibuat tools/prepare_renpy.py).
 *  - ANDROID_PUBLIC diarahkan ke salinan kerja game; Ren'Py otomatis memuat <ANDROID_PUBLIC>/game lebih dulu.
 *  - ANDROID_OLD_PUBLIC juga diarahkan ke salinan kerja sehingga save berada di <workDir>/game/saves.
 */
class GameActivity : PythonSDLActivity() {

    @Volatile private var args: GameLaunchArgs? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val client = CheatClient()
    private var hudOwner: HudOwner? = null

    private val socketPath: String get() = File(noBackupFilesDir, "hitoya.sock").path

    override fun onCreate(savedInstanceState: Bundle?) {
        args = GameLaunchArgs.from(intent)
        args?.let { Neon.apply(it.themeId, it.amoled) }
        super.onCreate(savedInstanceState)
        if (args == null) {
            finish()
            return
        }
        attachHud()
    }

    /** Dipanggil dari thread native SDL sebelum Python dijalankan. */
    override fun preparePython() {
        super.preparePython()
        val a = args ?: return
        nativeSetEnv("ANDROID_PUBLIC", a.workDir)
        nativeSetEnv("ANDROID_OLD_PUBLIC", a.workDir)
        // Dibaca oleh hook .rpy (zz_hitoya_cheat_hook.rpy):
        nativeSetEnv("RENPLAY_SOCKET", socketPath)
        nativeSetEnv("RENPLAY_SAVEDIR", a.saveDir)
        nativeSetEnv("RENPLAY_GAMEDIR", a.workDir)
        nativeSetEnv("RENPLAY_CHEAT", if (a.cheatEnabled) "1" else "0")
        nativeSetEnv("RENPLAY_FPS", a.fps.toString())
    }

    private fun attachHud() {
        val a = args ?: return
        val frame = mFrameLayout ?: return
        val strs = strFor(a.lang)
        val owner = HudOwner().also { hudOwner = it }
        val decor = window.decorView
        decor.setViewTreeLifecycleOwner(owner)
        decor.setViewTreeSavedStateRegistryOwner(owner)
        decor.setViewTreeViewModelStoreOwner(owner)

        val controller = CheatController(client, scope)
        val hud = HudState(HudStore(this))
        val compose = ComposeView(this).apply {
            setContent {
                CompositionLocalProvider(LocalStr provides strs) {
                    RenPlayTheme {
                        GameHud(controller, hud, a.cheatEnabled) { code, down -> sendKey(code, down) }
                    }
                }
            }
        }
        frame.addView(
            compose,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        owner.setState(Lifecycle.State.STARTED)
        if (a.cheatEnabled) controller.start(socketPath)
    }

    /** Meneruskan tombol virtual ke SDL seolah-olah dari keyboard. */
    private fun sendKey(code: Int, down: Boolean) {
        dispatchKeyEvent(KeyEvent(if (down) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP, code))
    }

    override fun onResume() {
        super.onResume()
        hudOwner?.setState(Lifecycle.State.RESUMED)
    }

    override fun onPause() {
        hudOwner?.setState(Lifecycle.State.STARTED)
        super.onPause()
    }

    override fun onDestroy() {
        hudOwner?.destroy()
        client.close()
        scope.cancel()
        super.onDestroy()
        if (isFinishing) {
            args?.let { HookInstaller.uninstall(File(it.workDir)) }
            // Interpreter Python tidak bisa di-restart: akhiri proses :game agar game berikutnya bersih.
            Process.killProcess(Process.myPid())
        }
    }
}

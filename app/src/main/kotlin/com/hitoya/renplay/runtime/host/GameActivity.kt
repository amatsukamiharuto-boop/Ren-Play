package com.hitoya.renplay.runtime.host

import android.os.Bundle
import android.os.Process
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.hitoya.renplay.feature.cheatmenu.CheatController
import com.hitoya.renplay.feature.cheatmenu.GameHud
import com.hitoya.renplay.feature.cheatmenu.HudUiState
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
 * Host game: turunan PythonSDLActivity resmi Ren'Py (SDL + Python di librenpython.so).
 *
 * Game dimainkan LANGSUNG dari folder pengguna (tanpa impor):
 *  - ANDROID_PUBLIC     -> folder game pengguna; Ren'Py memuat <ANDROID_PUBLIC>/game lebih dulu.
 *  - ANDROID_OLD_PUBLIC -> akar save; save berada di <akar>/game/saves.
 * Tanpa tombol di layar: kontrol lewat gestur (lihat TouchGestures).
 */
class GameActivity : PythonSDLActivity() {

    @Volatile private var args: GameLaunchArgs? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val client = CheatClient()
    private val ui = HudUiState()
    private var controller: CheatController? = null
    private var hudOwner: HudOwner? = null
    private var gestures: TouchGestures? = null

    private val socketPath: String get() = File(noBackupFilesDir, "hitoya.sock").path

    override fun onCreate(savedInstanceState: Bundle?) {
        args = GameLaunchArgs.from(intent)
        args?.let { Neon.apply(it.themeId, it.amoled) }
        super.onCreate(savedInstanceState)
        val a = args
        if (a == null) {
            finish()
            return
        }
        attachHud(a)
    }

    /** Dipanggil dari thread native SDL sebelum Python dijalankan. */
    override fun preparePython() {
        super.preparePython()
        val a = args ?: return
        nativeSetEnv("ANDROID_PUBLIC", a.gameDir)
        nativeSetEnv("ANDROID_OLD_PUBLIC", a.savesRoot)
        // Dibaca oleh hook .rpy (zz_hitoya_cheat_hook.rpy):
        nativeSetEnv("RENPLAY_SOCKET", socketPath)
        nativeSetEnv("RENPLAY_SAVEDIR", a.saveDir)
        nativeSetEnv("RENPLAY_GAMEDIR", a.gameDir)
        nativeSetEnv("RENPLAY_ICON_OUT", a.thumbOut)
        nativeSetEnv("RENPLAY_CHEAT", if (a.cheatEnabled) "1" else "0")
        nativeSetEnv("RENPLAY_FPS", a.fps.toString())
    }

    private fun attachHud(a: GameLaunchArgs) {
        val frame = mFrameLayout ?: return
        val strs = strFor(a.lang)
        val owner = HudOwner().also { hudOwner = it }
        val decor = window.decorView
        decor.setViewTreeLifecycleOwner(owner)
        decor.setViewTreeSavedStateRegistryOwner(owner)
        decor.setViewTreeViewModelStoreOwner(owner)

        val ctl = CheatController(client, scope).also { controller = it }
        val compose = ComposeView(this).apply {
            setContent {
                CompositionLocalProvider(LocalStr provides strs) {
                    RenPlayTheme { GameHud(ctl, ui, a.cheatEnabled) }
                }
            }
        }
        frame.addView(
            compose,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        owner.setState(Lifecycle.State.STARTED)

        gestures = TouchGestures(
            context = this,
            forward = ::forwardTouch,
            holdEnabled = { a.holdSkip },
            holdMs = { a.holdMs.toLong() },
            onHoldStart = {
                ui.holding = true
                window.decorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                ctl.skipHold(true)
            },
            onHoldEnd = {
                ui.holding = false
                ctl.skipHold(false)
            },
            onTwoFingerTap = {
                if (a.cheatEnabled) {
                    window.decorView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    ui.menuOpen = !ui.menuOpen
                }
            },
        )
        // Server IPC hook selalu dipakai (skip-tahan juga lewat sini), bukan hanya untuk menu cheat.
        ctl.start(socketPath)
    }

    private fun forwardTouch(ev: MotionEvent): Boolean = super.dispatchTouchEvent(ev)

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        // Saat menu cheat terbuka, sentuhan langsung ke menu (Compose); selain itu lewat gestur.
        if (ui.menuOpen) return super.dispatchTouchEvent(ev)
        return gestures?.onTouch(ev) ?: super.dispatchTouchEvent(ev)
    }

    override fun onResume() {
        super.onResume()
        hudOwner?.setState(Lifecycle.State.RESUMED)
    }

    override fun onPause() {
        gestures?.reset()
        hudOwner?.setState(Lifecycle.State.STARTED)
        super.onPause()
    }

    override fun onDestroy() {
        hudOwner?.destroy()
        client.close()
        scope.cancel()
        super.onDestroy()
        if (isFinishing) {
            // Interpreter Python tidak bisa di-restart: akhiri proses :game agar game berikutnya bersih.
            Process.killProcess(Process.myPid())
        }
    }
}

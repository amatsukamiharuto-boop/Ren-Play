package com.hitoya.renplay.runtime.host

import android.app.Activity
import android.content.Context
import android.system.Os
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View

sealed interface StartResult {
    data object Ok : StartResult
    data class Failed(val message: String) : StartResult
}

/** Abstraksi runtime supaya host bisa diganti (mis. SDLActivity penuh) tanpa mengubah UI cheat. */
interface GameRuntime {
    fun createView(context: Context): View
    fun start(args: GameLaunchArgs, socketPath: String): StartResult
    fun stop()
}

/** Implementasi default: SurfaceView + librenpy_runtime{7,8}.so lewat JNI. */
class NativeGameRuntime(private val activity: Activity) : GameRuntime {

    override fun createView(context: Context): View =
        SurfaceView(context).also { sv ->
            sv.holder.addCallback(object : SurfaceHolder.Callback {
                override fun surfaceCreated(holder: SurfaceHolder) {
                    if (NativeBridge.ensureLoaded()) NativeBridge.nativeSetSurface(holder.surface)
                }
                override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit
                override fun surfaceDestroyed(holder: SurfaceHolder) {
                    if (NativeBridge.ensureLoaded()) NativeBridge.nativeSetSurface(null)
                }
            })
        }

    override fun start(args: GameLaunchArgs, socketPath: String): StartResult {
        if (!NativeBridge.ensureLoaded()) return StartResult.Failed("Native bridge (librenplay_native.so) failed to load.")
        // Dibaca oleh hook .rpy di dalam interpreter Python.
        runCatching {
            Os.setenv("RENPLAY_SOCKET", socketPath, true)
            Os.setenv("RENPLAY_SAVEDIR", args.saveDir, true)
            Os.setenv("RENPLAY_GAMEDIR", args.workDir, true)
        }
        return when (val code = NativeBridge.nativeStart(activity.applicationInfo.nativeLibraryDir, args.workDir, args.saveDir, args.major)) {
            NativeBridge.OK -> StartResult.Ok
            NativeBridge.NOT_INSTALLED ->
                StartResult.Failed("The Ren'Py ${args.major}.x runtime library is not installed in this build.\nSee docs/RUNTIME_INTEGRATION.md.")
            NativeBridge.BAD_RUNTIME ->
                StartResult.Failed("librenpy_runtime${args.major}.so does not export renplay_runtime_main.")
            else -> StartResult.Failed("Runtime failed to start (code $code).")
        }
    }

    override fun stop() {
        if (NativeBridge.ensureLoaded()) NativeBridge.nativeStop()
    }
}

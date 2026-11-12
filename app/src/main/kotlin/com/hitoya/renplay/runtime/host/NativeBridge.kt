package com.hitoya.renplay.runtime.host

import android.view.Surface

/** JNI ke librenplay_native.so (lihat app/src/main/cpp). */
object NativeBridge {
    const val OK = 0
    const val NOT_INSTALLED = 100
    const val BAD_RUNTIME = 101

    private var loaded = false

    fun ensureLoaded(): Boolean {
        if (!loaded) {
            loaded = try {
                System.loadLibrary("renplay_native")
                true
            } catch (e: UnsatisfiedLinkError) {
                false
            }
        }
        return loaded
    }

    @JvmStatic external fun nativeStart(runtimeDir: String, gameDir: String, saveDir: String, major: Int): Int
    @JvmStatic external fun nativeSetSurface(surface: Surface?)
    @JvmStatic external fun nativeStop()
}

package com.hitoya.renplay.feature.launcher

import android.content.Context
import java.io.File

/**
 * Hook cheat ditaruh di folder game PRIVAT milik runtime (config.gamedir = <filesDir>/game).
 * Ren'Py memuat skrip dari semua folder searchpath, jadi hook aktif untuk game apa pun
 * tanpa menyentuh folder game milik pengguna.
 */
object HookInstaller {
    const val HOOK_NAME = "zz_hitoya_cheat_hook.rpy"

    fun install(ctx: Context) {
        val dir = File(ctx.filesDir, "game").apply { mkdirs() }
        ctx.assets.open("hook/hitoya_cheat_hook.rpy").use { input ->
            File(dir, HOOK_NAME).outputStream().use { input.copyTo(it) }
        }
        // Paksa kompilasi ulang bila hook diperbarui.
        File(dir, HOOK_NAME + "c").delete()
    }
}

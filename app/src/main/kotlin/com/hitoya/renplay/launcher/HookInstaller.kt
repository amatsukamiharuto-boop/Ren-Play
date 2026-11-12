package com.hitoya.renplay.feature.launcher

import android.content.Context
import java.io.File

/**
 * Menyuntikkan hook cheat ke SALINAN KERJA game (bukan folder asli user).
 * File hook memakai awalan "zz_" agar dimuat terakhir; .rpyc lama dihapus agar dikompilasi ulang.
 */
object HookInstaller {
    const val HOOK_NAME = "zz_hitoya_cheat_hook.rpy"

    fun install(ctx: Context, workDir: File) {
        val gameDir = File(workDir, "game")
        require(gameDir.isDirectory) { "game/ directory not found in working copy" }
        File(gameDir, "saves").mkdirs()
        ctx.assets.open("hook/hitoya_cheat_hook.rpy").use { input ->
            File(gameDir, HOOK_NAME).outputStream().use { input.copyTo(it) }
        }
        File(gameDir, HOOK_NAME + "c").delete()
    }

    fun uninstall(workDir: File) {
        val gameDir = File(workDir, "game")
        File(gameDir, HOOK_NAME).delete()
        File(gameDir, HOOK_NAME + "c").delete()
    }
}

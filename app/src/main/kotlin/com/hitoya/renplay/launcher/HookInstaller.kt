package com.hitoya.renplay.feature.launcher

import android.content.Context
import java.io.File

object HookInstaller {
    const val HOOK_NAME = "zz_hitoya_cheat_hook.rpy"
    const val PERF_NAME = "zz_hitoya_perf_hook.rpy"

    fun install(ctx: Context) {
        val dir = File(ctx.filesDir, "game").apply { mkdirs() }
        copy(ctx, "hook/hitoya_cheat_hook.rpy", File(dir, HOOK_NAME))
        copy(ctx, "hook/hitoya_perf_hook.rpy", File(dir, PERF_NAME))
    }

    private fun copy(ctx: Context, asset: String, target: File) {
        ctx.assets.open(asset).use { input ->
            target.outputStream().use { input.copyTo(it) }
        }
        File(target.parentFile, target.name + "c").delete()
    }
}

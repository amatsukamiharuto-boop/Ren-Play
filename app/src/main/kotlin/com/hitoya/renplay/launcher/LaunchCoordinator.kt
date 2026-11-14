package com.hitoya.renplay.feature.launcher

import android.content.Context
import android.content.Intent
import com.hitoya.renplay.feature.library.data.GameEntity
import com.hitoya.renplay.feature.library.data.GameRepository
import com.hitoya.renplay.runtime.host.GameActivity
import com.hitoya.renplay.runtime.host.GameLaunchArgs
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LaunchCoordinator @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val repo: GameRepository,
) {
    private val prefs get() = ctx.getSharedPreferences("session", Context.MODE_PRIVATE)

    /** Menyiapkan hook + memilih runtime (7.x / 8.x) dan membuat Intent peluncur. Jalankan di IO thread. */
    suspend fun prepare(game: GameEntity): Intent {
        val work = game.workDir ?: throw IllegalStateException("Import the game first")
        if (game.effectiveMajor == 7) {
            throw IllegalStateException("Ren'Py 7.x games are not supported yet. Only Ren'Py 8.x for now.")
        }
        HookInstaller.install(ctx, File(work))
        repo.markPlayed(game.id)
        prefs.edit().putString("pending_sync", game.id).apply()

        return GameLaunchArgs(game.id, game.title, work, game.effectiveMajor)
            .writeTo(Intent(ctx, GameActivity::class.java))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun consumePendingSync(): String? {
        val id = prefs.getString("pending_sync", null)
        if (id != null) prefs.edit().remove("pending_sync").apply()
        return id
    }
}

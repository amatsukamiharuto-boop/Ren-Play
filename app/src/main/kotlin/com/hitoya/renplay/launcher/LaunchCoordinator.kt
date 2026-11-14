package com.hitoya.renplay.feature.launcher

import android.content.Context
import android.content.Intent
import com.hitoya.renplay.feature.library.data.GameEntity
import com.hitoya.renplay.feature.library.data.GameRepository
import com.hitoya.renplay.feature.settings.SettingsStore
import com.hitoya.renplay.runtime.host.GameActivity
import com.hitoya.renplay.runtime.host.GameLaunchArgs
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

class LaunchException(val kind: Kind) : Exception(kind.name) {
    enum class Kind { NEED_IMPORT, UNSUPPORTED_7 }
}

@Singleton
class LaunchCoordinator @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val repo: GameRepository,
    private val settingsStore: SettingsStore,
) {
    private val prefs get() = ctx.getSharedPreferences("session", Context.MODE_PRIVATE)

    /** Menyiapkan hook + intent peluncur dengan pengaturan saat ini. Jalankan di IO thread. */
    suspend fun prepare(game: GameEntity): Intent {
        val work = game.workDir ?: throw LaunchException(LaunchException.Kind.NEED_IMPORT)
        if (game.effectiveMajor == 7) throw LaunchException(LaunchException.Kind.UNSUPPORTED_7)

        val st = settingsStore.settings.value
        HookInstaller.install(ctx, File(work))
        repo.markPlayed(game.id)
        // Sinkron save otomatis hanya bila fitur "Simpan save di folder game" aktif.
        if (st.saveSync) prefs.edit().putString("pending_sync", game.id).apply()

        return GameLaunchArgs(
            gameId = game.id,
            title = game.title,
            workDir = work,
            major = game.effectiveMajor,
            cheatEnabled = st.cheatEnabled,
            fps = st.fps,
            themeId = st.themeId,
            amoled = st.amoled,
            lang = st.lang,
        ).writeTo(Intent(ctx, GameActivity::class.java))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun consumePendingSync(): String? {
        val id = prefs.getString("pending_sync", null)
        if (id != null) prefs.edit().remove("pending_sync").apply()
        return id
    }
}

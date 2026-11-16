package com.hitoya.renplay.feature.launcher

import android.content.Context
import android.content.Intent
import com.hitoya.renplay.core.storage.StorageAccess
import com.hitoya.renplay.core.storage.StoragePaths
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
    enum class Kind { NEED_STORAGE, FOLDER_MISSING, UNSUPPORTED_7 }
}

@Singleton
class LaunchCoordinator @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val repo: GameRepository,
    private val settingsStore: SettingsStore,
    private val paths: StoragePaths,
) {
    /** Menyiapkan hook + intent peluncur dengan pengaturan saat ini. Jalankan di IO thread. */
    suspend fun prepare(game: GameEntity): Intent {
        if (!StorageAccess.hasAccess(ctx)) throw LaunchException(LaunchException.Kind.NEED_STORAGE)
        val gameDir = File(game.path)
        if (!File(gameDir, "game").isDirectory) throw LaunchException(LaunchException.Kind.FOLDER_MISSING)
        if (game.effectiveMajor == 7) throw LaunchException(LaunchException.Kind.UNSUPPORTED_7)

        val st = settingsStore.settings.value
        HookInstaller.install(ctx)
        repo.markPlayed(game.id)

        // Save: langsung di <folder game>/game/saves (tetap ada walau aplikasi dihapus) atau di penyimpanan aplikasi.
        val savesRoot = if (st.saveSync) gameDir else paths.appDataRoot(game.id)
        File(savesRoot, "game/saves").mkdirs()

        return GameLaunchArgs(
            gameId = game.id,
            title = game.title,
            gameDir = gameDir.absolutePath,
            savesRoot = savesRoot.absolutePath,
            thumbOut = paths.thumbFile(game.id).absolutePath,
            major = game.effectiveMajor,
            cheatEnabled = st.cheatEnabled,
            fps = st.fps,
            themeId = st.themeId,
            amoled = st.amoled,
            lang = st.lang,
            holdSkip = st.holdSkip,
            holdMs = st.holdMs,
        ).writeTo(Intent(ctx, GameActivity::class.java))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

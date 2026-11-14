package com.hitoya.renplay.runtime.host

import android.content.Intent
import java.io.File

data class GameLaunchArgs(
    val gameId: String,
    val title: String,
    val workDir: String,
    val major: Int,
    val cheatEnabled: Boolean = true,
    /** 0 = otomatis. */
    val fps: Int = 0,
    val themeId: Int = 0,
    val amoled: Boolean = false,
    val lang: String = "id",
) {
    /** Direktori save (juga dicerminkan ke folder game asli bila fitur penyimpanan aktif). */
    val saveDir: String get() = File(workDir, "game/saves").path

    fun writeTo(intent: Intent): Intent = intent
        .putExtra(K_ID, gameId)
        .putExtra(K_TITLE, title)
        .putExtra(K_WORK, workDir)
        .putExtra(K_MAJOR, major)
        .putExtra(K_CHEAT, cheatEnabled)
        .putExtra(K_FPS, fps)
        .putExtra(K_THEME, themeId)
        .putExtra(K_AMOLED, amoled)
        .putExtra(K_LANG, lang)

    companion object {
        private const val K_ID = "game_id"
        private const val K_TITLE = "title"
        private const val K_WORK = "work_dir"
        private const val K_MAJOR = "major"
        private const val K_CHEAT = "cheat"
        private const val K_FPS = "fps"
        private const val K_THEME = "theme"
        private const val K_AMOLED = "amoled"
        private const val K_LANG = "lang"

        fun from(intent: Intent): GameLaunchArgs? {
            val id = intent.getStringExtra(K_ID) ?: return null
            val work = intent.getStringExtra(K_WORK) ?: return null
            return GameLaunchArgs(
                gameId = id,
                title = intent.getStringExtra(K_TITLE) ?: id,
                workDir = work,
                major = intent.getIntExtra(K_MAJOR, 8),
                cheatEnabled = intent.getBooleanExtra(K_CHEAT, true),
                fps = intent.getIntExtra(K_FPS, 0),
                themeId = intent.getIntExtra(K_THEME, 0),
                amoled = intent.getBooleanExtra(K_AMOLED, false),
                lang = intent.getStringExtra(K_LANG) ?: "id",
            )
        }
    }
}

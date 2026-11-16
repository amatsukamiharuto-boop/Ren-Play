package com.hitoya.renplay.runtime.host

import android.content.Intent
import java.io.File

data class GameLaunchArgs(
    val gameId: String,
    val title: String,
    /** Folder game pengguna (berisi game/), dimainkan langsung. */
    val gameDir: String,
    /** Akar folder save: <savesRoot>/game/saves. */
    val savesRoot: String,
    /** Tujuan ikon game yang diekspor hook. */
    val thumbOut: String,
    val major: Int,
    val cheatEnabled: Boolean = true,
    /** 0 = otomatis. */
    val fps: Int = 0,
    val themeId: Int = 0,
    val amoled: Boolean = false,
    val lang: String = "id",
    val holdSkip: Boolean = true,
    val holdMs: Int = 450,
) {
    val saveDir: String get() = File(savesRoot, "game/saves").path

    fun writeTo(intent: Intent): Intent = intent
        .putExtra(K_ID, gameId)
        .putExtra(K_TITLE, title)
        .putExtra(K_GAME, gameDir)
        .putExtra(K_SAVES, savesRoot)
        .putExtra(K_THUMB, thumbOut)
        .putExtra(K_MAJOR, major)
        .putExtra(K_CHEAT, cheatEnabled)
        .putExtra(K_FPS, fps)
        .putExtra(K_THEME, themeId)
        .putExtra(K_AMOLED, amoled)
        .putExtra(K_LANG, lang)
        .putExtra(K_HOLD, holdSkip)
        .putExtra(K_HOLD_MS, holdMs)

    companion object {
        private const val K_ID = "game_id"
        private const val K_TITLE = "title"
        private const val K_GAME = "game_dir"
        private const val K_SAVES = "saves_root"
        private const val K_THUMB = "thumb_out"
        private const val K_MAJOR = "major"
        private const val K_CHEAT = "cheat"
        private const val K_FPS = "fps"
        private const val K_THEME = "theme"
        private const val K_AMOLED = "amoled"
        private const val K_LANG = "lang"
        private const val K_HOLD = "hold"
        private const val K_HOLD_MS = "hold_ms"

        fun from(intent: Intent): GameLaunchArgs? {
            val id = intent.getStringExtra(K_ID) ?: return null
            val game = intent.getStringExtra(K_GAME) ?: return null
            return GameLaunchArgs(
                gameId = id,
                title = intent.getStringExtra(K_TITLE) ?: id,
                gameDir = game,
                savesRoot = intent.getStringExtra(K_SAVES) ?: game,
                thumbOut = intent.getStringExtra(K_THUMB) ?: "",
                major = intent.getIntExtra(K_MAJOR, 8),
                cheatEnabled = intent.getBooleanExtra(K_CHEAT, true),
                fps = intent.getIntExtra(K_FPS, 0),
                themeId = intent.getIntExtra(K_THEME, 0),
                amoled = intent.getBooleanExtra(K_AMOLED, false),
                lang = intent.getStringExtra(K_LANG) ?: "id",
                holdSkip = intent.getBooleanExtra(K_HOLD, true),
                holdMs = intent.getIntExtra(K_HOLD_MS, 450),
            )
        }
    }
}

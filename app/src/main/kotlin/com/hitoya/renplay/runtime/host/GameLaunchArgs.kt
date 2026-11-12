package com.hitoya.renplay.runtime.host

import android.content.Intent
import java.io.File

data class GameLaunchArgs(
    val gameId: String,
    val title: String,
    val workDir: String,
    val major: Int,
) {
    /** Direktori save yang dipaksa oleh hook (juga dicerminkan ke folder game asli). */
    val saveDir: String get() = File(workDir, "game/saves").path

    fun writeTo(intent: Intent): Intent = intent
        .putExtra(K_ID, gameId)
        .putExtra(K_TITLE, title)
        .putExtra(K_WORK, workDir)
        .putExtra(K_MAJOR, major)

    companion object {
        private const val K_ID = "game_id"
        private const val K_TITLE = "title"
        private const val K_WORK = "work_dir"
        private const val K_MAJOR = "major"

        fun from(intent: Intent): GameLaunchArgs? {
            val id = intent.getStringExtra(K_ID) ?: return null
            val work = intent.getStringExtra(K_WORK) ?: return null
            return GameLaunchArgs(id, intent.getStringExtra(K_TITLE) ?: id, work, intent.getIntExtra(K_MAJOR, 8))
        }
    }
}

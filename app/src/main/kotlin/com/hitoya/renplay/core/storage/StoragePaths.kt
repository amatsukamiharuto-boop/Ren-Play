package com.hitoya.renplay.core.storage

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StoragePaths @Inject constructor(@ApplicationContext private val ctx: Context) {
    /** Salinan kerja game (app-specific external storage: tanpa izin, tetap besar). */
    val gamesRoot: File
        get() = (ctx.getExternalFilesDir("games") ?: File(ctx.filesDir, "games")).also { it.mkdirs() }

    val thumbs: File
        get() = File(ctx.filesDir, "thumbs").also { it.mkdirs() }

    fun workDir(gameId: String): File = File(gamesRoot, gameId)
}

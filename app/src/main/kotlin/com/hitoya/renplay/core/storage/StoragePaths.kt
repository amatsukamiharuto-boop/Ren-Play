package com.hitoya.renplay.core.storage

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StoragePaths @Inject constructor(@ApplicationContext private val ctx: Context) {
    /** Folder thumbnail/ikon game (kecil). */
    val thumbs: File
        get() = File(ctx.filesDir, "thumbs").also { it.mkdirs() }

    fun thumbFile(gameId: String): File = File(thumbs, "$gameId.png")

    /** Data game di penyimpanan aplikasi (dipakai bila "simpan save di folder game" dimatikan). */
    fun appDataRoot(gameId: String): File = File(ctx.filesDir, "gamedata/$gameId")

    /** Salinan game versi lama (sebelum mode "tanpa impor"); dihapus sekali untuk membebaskan ruang. */
    fun deleteLegacyCopies() {
        val prefs = ctx.getSharedPreferences("migration", Context.MODE_PRIVATE)
        if (prefs.getBoolean("legacy_copies_deleted", false)) return
        (ctx.getExternalFilesDir("games") ?: File(ctx.filesDir, "games")).deleteRecursively()
        File(ctx.filesDir, "games").deleteRecursively()
        prefs.edit().putBoolean("legacy_copies_deleted", true).apply()
    }
}

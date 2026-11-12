package com.hitoya.renplay.core.storage

import android.content.Context
import androidx.documentfile.provider.DocumentFile
import com.hitoya.renplay.feature.library.data.GameEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Save game dikerjakan di salinan kerja: <workDir>/game/saves (dipaksa oleh hook .rpy).
 * Setelah game ditutup, isi folder itu disalin balik ke <folder game asli>/game/saves
 * lewat SAF, sehingga save tetap ada walau aplikasi di-uninstall.
 */
@Singleton
class SaveSync @Inject constructor(@ApplicationContext private val ctx: Context) {

    /** @return jumlah file yang disalin. */
    suspend fun syncBack(game: GameEntity): Int = withContext(Dispatchers.IO) {
        val work = game.workDir ?: return@withContext 0
        val localSaves = File(work, "game/saves")
        if (!localSaves.isDirectory) return@withContext 0
        val srcRoot = resolveGameRoot(ctx, game) ?: return@withContext 0
        val gameDoc = srcRoot.findFile("game") ?: return@withContext 0
        val savesDoc = gameDoc.findFile("saves") ?: gameDoc.createDirectory("saves") ?: return@withContext 0

        var count = 0
        fun push(localDir: File, docDir: DocumentFile) {
            val existing = docDir.listFiles().associateBy { it.name }
            for (f in localDir.listFiles().orEmpty()) {
                if (f.isDirectory) {
                    val sub = existing[f.name]?.takeIf { it.isDirectory }
                        ?: docDir.createDirectory(f.name)
                        ?: continue
                    push(f, sub)
                    continue
                }
                val ex = existing[f.name]
                if (ex != null && ex.length() == f.length() && ex.lastModified() >= f.lastModified()) continue
                val target = ex ?: docDir.createFile("application/octet-stream", f.name) ?: continue
                ctx.contentResolver.openOutputStream(target.uri, "wt")?.use { out ->
                    f.inputStream().use { it.copyTo(out) }
                }
                count++
            }
        }
        push(localSaves, savesDoc)
        count
    }
}

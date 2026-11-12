package com.hitoya.renplay.feature.library.data

import android.net.Uri
import kotlinx.coroutines.flow.Flow
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameRepository @Inject constructor(
    private val dao: GameDao,
    private val scanner: GameScanner,
) {
    val games: Flow<List<GameEntity>> = dao.observeAll()

    /** Memindai folder dan menambahkan game yang ditemukan. @return jumlah game ditemukan. */
    suspend fun addRoot(uri: Uri): Int {
        val scanned = scanner.scan(uri)
        for (s in scanned) {
            val old = dao.get(s.id)
            dao.upsert(
                GameEntity(
                    id = s.id,
                    title = s.title,
                    version = s.version,
                    rootUri = uri.toString(),
                    relPath = s.relPath,
                    workDir = old?.workDir,
                    thumbPath = s.thumbPath ?: old?.thumbPath,
                    renpyMajor = old?.renpyMajor ?: 0,
                    runtimeOverride = old?.runtimeOverride ?: 0,
                    importedAt = old?.importedAt,
                    lastPlayedAt = old?.lastPlayedAt,
                ),
            )
        }
        return scanned.size
    }

    suspend fun get(id: String): GameEntity? = dao.get(id)

    suspend fun markImported(id: String, workDir: String, major: Int) {
        dao.get(id)?.let {
            dao.upsert(it.copy(workDir = workDir, renpyMajor = major, importedAt = System.currentTimeMillis()))
        }
    }

    suspend fun markPlayed(id: String) {
        dao.get(id)?.let { dao.upsert(it.copy(lastPlayedAt = System.currentTimeMillis())) }
    }

    suspend fun setRuntimeOverride(id: String, major: Int) {
        dao.get(id)?.let { dao.upsert(it.copy(runtimeOverride = major)) }
    }

    /** Menghapus dari library dan salinan kerja. Folder game asli tidak disentuh. */
    suspend fun remove(id: String) {
        dao.get(id)?.workDir?.let { File(it).deleteRecursively() }
        dao.delete(id)
    }
}

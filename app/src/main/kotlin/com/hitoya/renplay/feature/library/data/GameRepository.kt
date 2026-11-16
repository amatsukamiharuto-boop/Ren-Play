package com.hitoya.renplay.feature.library.data

import com.hitoya.renplay.core.storage.StoragePaths
import kotlinx.coroutines.flow.Flow
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameRepository @Inject constructor(
    private val dao: GameDao,
    private val scanner: GameScanner,
    private val paths: StoragePaths,
) {
    val games: Flow<List<GameEntity>> = dao.observeAll()

    /** Memindai folder dan menambahkan game yang ditemukan. @return jumlah game ditemukan. */
    suspend fun addRoot(root: File): Int {
        val scanned = scanner.scan(root)
        for (s in scanned) {
            val old = dao.get(s.id)
            dao.upsert(
                GameEntity(
                    id = s.id,
                    title = s.title,
                    version = s.version,
                    path = s.path,
                    thumbPath = s.thumbPath,
                    renpyMajor = s.major,
                    runtimeOverride = old?.runtimeOverride ?: 0,
                    lastPlayedAt = old?.lastPlayedAt,
                ),
            )
        }
        return scanned.size
    }

    suspend fun get(id: String): GameEntity? = dao.get(id)

    suspend fun markPlayed(id: String) {
        dao.get(id)?.let { dao.upsert(it.copy(lastPlayedAt = System.currentTimeMillis())) }
    }

    suspend fun setRuntimeOverride(id: String, major: Int) {
        dao.get(id)?.let { dao.upsert(it.copy(runtimeOverride = major)) }
    }

    /** Hanya menghapus dari daftar. File game di folder pengguna TIDAK dihapus. */
    suspend fun remove(id: String) {
        dao.delete(id)
        paths.thumbFile(id).delete()
    }
}

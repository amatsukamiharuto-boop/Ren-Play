package com.hitoya.renplay.feature.library.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val id: String,
    val title: String,
    val version: String?,
    /** URI pohon SAF yang dipilih user (izin dipersist). */
    val rootUri: String,
    /** Path relatif game di dalam rootUri ("" jika root itu sendiri game). */
    val relPath: String,
    /** Salinan kerja di penyimpanan aplikasi; null jika belum diimpor. */
    val workDir: String?,
    val thumbPath: String?,
    /** Versi mayor Ren'Py terdeteksi (7 / 8), 0 = tidak diketahui. */
    val renpyMajor: Int,
    /** 0 = otomatis, 7 atau 8 = dipaksa user. */
    val runtimeOverride: Int,
    val importedAt: Long?,
    val lastPlayedAt: Long?,
) {
    val effectiveMajor: Int
        get() = when {
            runtimeOverride != 0 -> runtimeOverride
            renpyMajor != 0 -> renpyMajor
            else -> 8
        }
}

@Dao
interface GameDao {
    @Query("SELECT * FROM games ORDER BY lastPlayedAt DESC, title ASC")
    fun observeAll(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE id = :id")
    suspend fun get(id: String): GameEntity?

    @Upsert
    suspend fun upsert(game: GameEntity)

    @Query("DELETE FROM games WHERE id = :id")
    suspend fun delete(id: String)
}

@Database(entities = [GameEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
}

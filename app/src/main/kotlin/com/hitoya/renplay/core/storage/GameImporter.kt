package com.hitoya.renplay.core.storage

import android.content.Context
import android.os.SystemClock
import androidx.documentfile.provider.DocumentFile
import com.hitoya.renplay.feature.library.data.GameEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

data class ImportProgress(
    val copiedBytes: Long,
    val totalBytes: Long,
    val currentFile: String,
    val done: Boolean = false,
    val error: String? = null,
) {
    val fraction: Float get() = if (totalBytes <= 0) 0f else (copiedBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
}

/** Status impor yang diamati UI (gameId -> progres). */
@Singleton
class ImportTracker @Inject constructor() {
    val state = MutableStateFlow<Map<String, ImportProgress>>(emptyMap())
    fun update(id: String, p: ImportProgress) = state.update { it + (id to p) }
    fun clear(id: String) = state.update { it - id }
}

/**
 * Menyalin folder game dari SAF ke penyimpanan kerja aplikasi supaya Python/Ren'Py
 * mendapat path file POSIX biasa. Bisa dilanjutkan: file yang ukurannya sama dilewati.
 */
@Singleton
class GameImporter @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val paths: StoragePaths,
) {
    suspend fun import(game: GameEntity, onProgress: (ImportProgress) -> Unit): File =
        withContext(Dispatchers.IO) {
            val src = resolveGameRoot(ctx, game)
                ?: throw IOException("Folder is no longer accessible. Add the folder again.")
            val dest = paths.workDir(game.id).apply { mkdirs() }

            val jobs = ArrayList<Pair<DocumentFile, File>>()
            var total = 0L
            fun walk(dir: DocumentFile, out: File) {
                for (c in dir.listFiles()) {
                    val n = c.name ?: continue
                    if (n.contains('/') || n == ".." || n == ".") continue
                    if (c.isDirectory) {
                        val sub = File(out, n)
                        sub.mkdirs()
                        walk(c, sub)
                    } else {
                        jobs.add(Pair(c, File(out, n)))
                        total += c.length()
                    }
                }
            }
            walk(src, dest)

            var copied = 0L
            var lastTick = 0L
            val buf = ByteArray(256 * 1024)
            for ((doc, target) in jobs) {
                ensureActive()
                val len = doc.length()
                if (target.exists() && target.length() == len) {
                    copied += len
                    continue
                }
                target.parentFile?.mkdirs()
                val input = ctx.contentResolver.openInputStream(doc.uri)
                    ?: throw IOException("Cannot read ${doc.name}")
                input.use { ins ->
                    FileOutputStream(target).use { outs ->
                        while (true) {
                            val n = ins.read(buf)
                            if (n < 0) break
                            outs.write(buf, 0, n)
                            copied += n
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastTick > 300) {
                                lastTick = now
                                onProgress(ImportProgress(copied, total, doc.name ?: ""))
                            }
                        }
                    }
                }
            }
            onProgress(ImportProgress(total, total, "Done", done = true))
            dest
        }
}

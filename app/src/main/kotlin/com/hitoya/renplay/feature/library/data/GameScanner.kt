package com.hitoya.renplay.feature.library.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.hitoya.renplay.core.storage.GameIds
import com.hitoya.renplay.core.storage.StoragePaths
import com.hitoya.renplay.core.storage.child
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class ScannedGame(
    val id: String,
    val relPath: String,
    val title: String,
    val version: String?,
    val thumbPath: String?,
)

/** Memindai folder SAF: root itu sendiri game, atau tiap sub-folder yang punya direktori `game/`. */
@Singleton
class GameScanner @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val paths: StoragePaths,
) {
    suspend fun scan(rootUri: Uri): List<ScannedGame> = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(ctx, rootUri) ?: return@withContext emptyList()
        val found = ArrayList<ScannedGame>()
        if (isGame(root)) {
            found.add(describe(rootUri, root, ""))
        } else {
            for (d in root.listFiles()) {
                val n = d.name ?: continue
                if (d.isDirectory && isGame(d)) found.add(describe(rootUri, d, n))
            }
        }
        found
    }

    private fun isGame(dir: DocumentFile): Boolean = dir.findFile("game")?.isDirectory == true

    private fun describe(rootUri: Uri, dir: DocumentFile, rel: String): ScannedGame {
        val id = GameIds.of(rootUri.toString(), rel)
        var title: String? = null
        var version: String? = null

        dir.child("game/options.rpy")?.let { f ->
            val text = try {
                ctx.contentResolver.openInputStream(f.uri)?.bufferedReader()?.use { it.readText().take(200_000) }
            } catch (e: Exception) {
                null
            }
            if (text != null) {
                val parsed = MetadataParser.parse(text)
                title = parsed.first
                version = parsed.second
            }
        }

        val thumb = listOf("game/gui/window_icon.png", "game/icon.png", "icon.png")
            .firstNotNullOfOrNull { p -> dir.child(p)?.takeIf { it.isFile }?.let { makeThumb(it, id) } }

        return ScannedGame(id, rel, title ?: dir.name ?: "Unknown game", version, thumb)
    }

    private fun makeThumb(file: DocumentFile, id: String): String? {
        if (file.length() > 8_000_000) return null
        return try {
            val bytes = ctx.contentResolver.openInputStream(file.uri)?.use { it.readBytes() } ?: return null
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val scaled = Bitmap.createScaledBitmap(bmp, 192, 192, true)
            val out = File(paths.thumbs, "$id.png")
            FileOutputStream(out).use { scaled.compress(Bitmap.CompressFormat.PNG, 90, it) }
            out.absolutePath
        } catch (e: Exception) {
            null
        }
    }
}

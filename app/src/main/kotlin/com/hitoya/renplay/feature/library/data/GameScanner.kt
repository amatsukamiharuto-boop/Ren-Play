package com.hitoya.renplay.feature.library.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.hitoya.renplay.core.storage.GameIds
import com.hitoya.renplay.core.storage.StoragePaths
import com.hitoya.renplay.feature.launcher.RuntimeDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.Inflater
import javax.inject.Inject
import javax.inject.Singleton

data class ScannedGame(
    val id: String,
    val path: String,
    val title: String,
    val version: String?,
    val thumbPath: String,
    val major: Int,
)

/** Memindai folder: folder itu sendiri game, atau tiap sub-folder yang punya direktori `game/`. */
@Singleton
class GameScanner @Inject constructor(private val paths: StoragePaths) {

    suspend fun scan(root: File): List<ScannedGame> = withContext(Dispatchers.IO) {
        val found = ArrayList<ScannedGame>()
        if (isGame(root)) {
            found.add(describe(root))
        } else {
            root.listFiles()?.sortedBy { it.name.lowercase() }?.forEach { d ->
                if (d.isDirectory && isGame(d)) found.add(describe(d))
            }
        }
        found
    }

    private fun isGame(dir: File): Boolean = File(dir, "game").isDirectory

    private fun describe(dir: File): ScannedGame {
        val id = GameIds.of(dir.absolutePath)
        val game = File(dir, "game")
        var title: String? = null
        var version: String? = null

        // 1) options.rpy (teks biasa)
        val rpy = File(game, "options.rpy")
        if (rpy.isFile) {
            runCatching {
                val text = rpy.readText().take(300_000)
                val parsed = MetadataParser.parse(text)
                title = parsed.first
                version = parsed.second
            }
        }
        // 2) options.rpyc (terkompresi) bila options.rpy tidak ada
        if (title == null) {
            val rpyc = File(game, "options.rpyc")
            if (rpyc.isFile) {
                runCatching {
                    val text = RpycText.read(rpyc)
                    title = RpycText.findQuoted(text, "config.name")
                    if (version == null) version = RpycText.findQuoted(text, "config.version")
                }
            }
        }

        val thumb = paths.thumbFile(id)
        findIcon(dir)?.let { saveThumb(it, thumb) }

        return ScannedGame(
            id = id,
            path = dir.absolutePath,
            title = title?.takeIf { it.isNotBlank() } ?: dir.name,
            version = version,
            thumbPath = thumb.absolutePath,
            major = RuntimeDetector.detectMajor(dir),
        )
    }

    /** Ikon di disk. Game yang gambarnya terbungkus .rpa dapat ikon dari hook setelah dijalankan. */
    private fun findIcon(dir: File): File? {
        val game = File(dir, "game")
        val fixed = listOf(
            "game/gui/window_icon.png", "game/gui/window_icon.jpg", "game/gui/icon.png",
            "game/icon.png", "game/icon.jpg", "game/images/icon.png", "icon.png", "icon.jpg", "icon.ico",
            "game/gui/logo.png", "game/gui/game_menu.png",
        )
        for (rel in fixed) File(dir, rel).takeIf { it.isFile }?.let { return it }
        // gambar di root game/ atau game/gui bernama mirip ikon/cover
        val keys = listOf("icon", "cover", "logo", "thumb")
        for (folder in listOf(game, File(game, "gui"), File(game, "images"), dir)) {
            folder.listFiles()?.forEach { f ->
                val n = f.name.lowercase()
                if (f.isFile && keys.any { n.contains(it) } && n.substringAfterLast('.') in setOf("png", "jpg", "jpeg", "webp")) return f
            }
        }
        return null
    }

    private fun saveThumb(src: File, dst: File) {
        try {
            if (src.length() > 12_000_000) return
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(src.path, opts)
            var sample = 1
            while (opts.outWidth / (sample * 2) >= 256 && opts.outHeight / (sample * 2) >= 256) sample *= 2
            val bmp = BitmapFactory.decodeFile(src.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return
            val scaled = Bitmap.createScaledBitmap(bmp, 192, 192, true)
            FileOutputStream(dst).use { scaled.compress(Bitmap.CompressFormat.PNG, 90, it) }
        } catch (e: Exception) {
            // abaikan: tidak ada ikon
        }
    }
}

/** Pembaca teks dari .rpyc (format RPC2: slot-slot zlib) untuk mengambil judul game bila options.rpy tidak ada. */
object RpycText {
    fun read(file: File): String {
        val data = file.readBytes()
        val magic = "RENPY RPC2".toByteArray()
        if (data.size < magic.size + 12 || !data.copyOfRange(0, magic.size).contentEquals(magic)) return ""
        var pos = magic.size
        fun u32(p: Int) = (data[p].toInt() and 0xFF) or ((data[p + 1].toInt() and 0xFF) shl 8) or
            ((data[p + 2].toInt() and 0xFF) shl 16) or ((data[p + 3].toInt() and 0xFF) shl 24)
        val sb = StringBuilder()
        while (pos + 12 <= data.size) {
            val slot = u32(pos)
            val start = u32(pos + 4)
            val len = u32(pos + 8)
            pos += 12
            if (slot == 0) break
            if (start < 0 || len < 0 || start + len > data.size) break
            val inf = Inflater()
            inf.setInput(data, start, len)
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            try {
                while (!inf.finished()) {
                    val n = inf.inflate(buf)
                    if (n == 0 && (inf.needsInput() || inf.needsDictionary())) break
                    out.write(buf, 0, n)
                    if (out.size() > 3_000_000) break
                }
            } catch (e: Exception) {
                // slot rusak: lewati
            } finally {
                inf.end()
            }
            sb.append(String(out.toByteArray(), Charsets.ISO_8859_1))
            if (sb.length > 3_000_000) break
        }
        return sb.toString()
    }

    /** Cari string bertanda kutip pertama setelah kemunculan [key]. */
    fun findQuoted(text: String, key: String): String? {
        var from = 0
        while (true) {
            val i = text.indexOf(key, from)
            if (i < 0) return null
            val window = text.substring(i + key.length, minOf(text.length, i + key.length + 400))
            val m = Regex("""["']([^"'\u0000-\u001F]{2,120})["']""").find(window)
            if (m != null) return String(m.groupValues[1].toByteArray(Charsets.ISO_8859_1), Charsets.UTF_8).trim()
            from = i + key.length
        }
    }
}

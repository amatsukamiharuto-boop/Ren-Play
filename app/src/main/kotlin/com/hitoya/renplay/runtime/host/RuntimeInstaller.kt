package com.hitoya.renplay.runtime.host

import android.content.Context
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Mengekstrak data runtime (stdlib Python + engine Ren'Py) dari assets ke penyimpanan privat saat pertama jalan.
 *
 * Layout assets yang diharapkan (lihat docs/RUNTIME_INTEGRATION.md):
 *   assets/runtime/py8/python-stdlib.zip   assets/runtime/py8/renpy-engine.zip   (Ren'Py 8.x)
 *   assets/runtime/py7/python-stdlib.zip   assets/runtime/py7/renpy-engine.zip   (Ren'Py 7.x)
 *
 * Hasil: <filesDir>/runtime/<major>/{python-stdlib, renpy-engine}
 */
object RuntimeInstaller {
    private const val STAMP = ".installed_v1"

    /** @return direktori runtime, atau null bila assets runtime tidak disertakan di build ini. */
    fun ensure(ctx: Context, major: Int): File? {
        val key = if (major == 7) "py7" else "py8"
        val names = ctx.assets.list("runtime/$key")?.toSet().orEmpty()
        if ("python-stdlib.zip" !in names || "renpy-engine.zip" !in names) return null

        val dest = File(ctx.filesDir, "runtime/$major")
        val stamp = File(dest, STAMP)
        if (stamp.exists()) return dest

        dest.deleteRecursively()
        dest.mkdirs()
        extract(ctx, "runtime/$key/python-stdlib.zip", File(dest, "python-stdlib"))
        extract(ctx, "runtime/$key/renpy-engine.zip", File(dest, "renpy-engine"))
        // boot script milik Ren'Play
        ctx.assets.open("runtime/renplay_boot.py").use { i -> File(dest, "renplay_boot.py").outputStream().use { i.copyTo(it) } }
        stamp.writeText("ok")
        return dest
    }

    private fun extract(ctx: Context, asset: String, out: File) {
        out.mkdirs()
        val root = out.canonicalPath + File.separator
        ZipInputStream(ctx.assets.open(asset).buffered()).use { zin ->
            var e = zin.nextEntry
            while (e != null) {
                val f = File(out, e.name)
                // cegah zip-slip
                if (!f.canonicalPath.startsWith(root)) throw SecurityException("Bad zip entry: ${e.name}")
                if (e.isDirectory) f.mkdirs() else {
                    f.parentFile?.mkdirs()
                    f.outputStream().use { zin.copyTo(it) }
                }
                zin.closeEntry()
                e = zin.nextEntry
            }
        }
    }
}

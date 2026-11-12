package com.hitoya.renplay.feature.launcher

import java.io.File

/**
 * Mendeteksi versi mayor Ren'Py dari salinan game.
 *  - Ren'Py 7.x memakai Python 2, Ren'Py 8.x memakai Python 3.
 *  - Mengembalikan 0 jika tidak bisa dipastikan (UI lalu memakai 8 dan user bisa memaksa lewat menu).
 */
object RuntimeDetector {
    private val VERSION_TUPLE = Regex("""version_tuple\s*=\s*\(\s*(\d+)""")

    fun detectMajor(workDir: File): Int {
        File(workDir, "lib").list()?.forEach { n ->
            if (n.startsWith("py3-")) return 8
            if (n.startsWith("py2-")) return 7
        }
        val init = File(workDir, "renpy/__init__.py")
        if (init.isFile) {
            val m = VERSION_TUPLE.find(init.readText().take(30_000))
            val major = m?.groupValues?.get(1)?.toIntOrNull()
            if (major != null && major >= 6) return if (major >= 8) 8 else 7
        }
        return 0
    }
}

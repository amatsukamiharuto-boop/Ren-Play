package com.hitoya.renplay.feature.library.data

/** Mengambil judul & versi dari options.rpy (config.name / config.version). */
object MetadataParser {
    private val NAME = Regex("""config\.name\s*=\s*_?\(?\s*(["'])(.+?)\1""")
    private val VERSION = Regex("""config\.version\s*=\s*(["'])(.+?)\1""")

    fun parse(text: String): Pair<String?, String?> =
        Pair(
            NAME.find(text)?.groupValues?.get(2)?.trim(),
            VERSION.find(text)?.groupValues?.get(2)?.trim(),
        )
}

package com.hitoya.renplay.feature.settings

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class AppSettings(
    /** 0 Cyan, 1 Magenta, 2 Hijau, 3 Oranye (lihat AccentTheme). */
    val themeId: Int = 0,
    val amoled: Boolean = false,
    /** "id" atau "en". */
    val lang: String = defaultLang(),
    val cheatEnabled: Boolean = true,
    /** Salin save ke folder game asli supaya tetap ada saat aplikasi dihapus. */
    val saveSync: Boolean = true,
    /** 0 = otomatis, selain itu batas FPS. */
    val fps: Int = 0,
    /** Tahan jari di layar game = skip. */
    val holdSkip: Boolean = true,
    /** Lama menahan (ms) sebelum skip aktif. */
    val holdMs: Int = 450,
) {
    companion object {
        fun defaultLang(): String = if (Locale.getDefault().language in setOf("in", "id")) "id" else "en"
        val FPS_OPTIONS = listOf(0, 30, 60, 90, 120)
    }
}

/** Pengaturan aplikasi (proses launcher). Proses game menerimanya lewat Intent saat Play. */
@Singleton
class SettingsStore @Inject constructor(@ApplicationContext ctx: Context) {
    private val prefs = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings

    private fun load(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            themeId = prefs.getInt("themeId", d.themeId),
            amoled = prefs.getBoolean("amoled", d.amoled),
            lang = prefs.getString("lang", d.lang) ?: d.lang,
            cheatEnabled = prefs.getBoolean("cheatEnabled", d.cheatEnabled),
            saveSync = prefs.getBoolean("saveSync", d.saveSync),
            fps = prefs.getInt("fps", d.fps),
            holdSkip = prefs.getBoolean("holdSkip", d.holdSkip),
            holdMs = prefs.getInt("holdMs", d.holdMs),
        )
    }

    fun update(change: (AppSettings) -> AppSettings) {
        val n = change(_settings.value)
        _settings.value = n
        prefs.edit()
            .putInt("themeId", n.themeId)
            .putBoolean("amoled", n.amoled)
            .putString("lang", n.lang)
            .putBoolean("cheatEnabled", n.cheatEnabled)
            .putBoolean("saveSync", n.saveSync)
            .putInt("fps", n.fps)
            .putBoolean("holdSkip", n.holdSkip)
            .putInt("holdMs", n.holdMs)
            .apply()
    }
}

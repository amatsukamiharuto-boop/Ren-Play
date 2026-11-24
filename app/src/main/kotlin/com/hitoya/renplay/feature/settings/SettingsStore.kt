package com.hitoya.renplay.feature.settings

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class AppSettings(
    val themeId: Int = 0,
    val amoled: Boolean = false,
    val lang: String = defaultLang(),
    val cheatEnabled: Boolean = true,
    val saveSync: Boolean = true,
    val fps: Int = 0,
    val perf: Int = 1,
    val holdSkip: Boolean = true,
    val holdMs: Int = 450,
    val onboardingDone: Boolean = false,
) {
    companion object {
        fun defaultLang(): String = if (Locale.getDefault().language in setOf("in", "id")) "id" else "en"
        val FPS_OPTIONS = listOf(0, 30, 60, 90, 120)
    }
}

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
            perf = prefs.getInt("perf", d.perf).coerceIn(0, 2),
            holdSkip = prefs.getBoolean("holdSkip", d.holdSkip),
            holdMs = prefs.getInt("holdMs", d.holdMs),
            onboardingDone = prefs.getBoolean("onboardingDone", d.onboardingDone),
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
            .putInt("perf", n.perf)
            .putBoolean("holdSkip", n.holdSkip)
            .putInt("holdMs", n.holdMs)
            .putBoolean("onboardingDone", n.onboardingDone)
            .apply()
    }
}

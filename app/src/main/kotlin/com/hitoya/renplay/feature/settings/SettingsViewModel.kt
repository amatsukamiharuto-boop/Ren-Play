package com.hitoya.renplay.feature.settings

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val store: SettingsStore,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = store.settings

    fun setTheme(id: Int) = store.update { it.copy(themeId = id) }
    fun setAmoled(on: Boolean) = store.update { it.copy(amoled = on) }
    fun setLang(lang: String) = store.update { it.copy(lang = lang) }
    fun setCheat(on: Boolean) = store.update { it.copy(cheatEnabled = on) }
    fun setSaveSync(on: Boolean) = store.update { it.copy(saveSync = on) }
    fun setFps(fps: Int) = store.update { it.copy(fps = fps) }
    fun setPerf(level: Int) = store.update { it.copy(perf = level.coerceIn(0, 2)) }
    fun setHoldSkip(on: Boolean) = store.update { it.copy(holdSkip = on) }
    fun setHoldMs(ms: Int) = store.update { it.copy(holdMs = ms.coerceIn(250, 1000)) }
    fun setOnboardingDone(done: Boolean) = store.update { it.copy(onboardingDone = done) }
}

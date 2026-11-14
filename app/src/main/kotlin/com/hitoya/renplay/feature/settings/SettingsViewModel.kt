package com.hitoya.renplay.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import com.hitoya.renplay.feature.controls.HudLayout
import com.hitoya.renplay.feature.controls.HudStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val store: SettingsStore,
    @ApplicationContext ctx: Context,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = store.settings

    private val hudStore = HudStore(ctx)
    val hud = MutableStateFlow(hudStore.load(hudStore.activeName()))

    fun setTheme(id: Int) = store.update { it.copy(themeId = id) }
    fun setAmoled(on: Boolean) = store.update { it.copy(amoled = on) }
    fun setLang(lang: String) = store.update { it.copy(lang = lang) }
    fun setCheat(on: Boolean) = store.update { it.copy(cheatEnabled = on) }
    fun setSaveSync(on: Boolean) = store.update { it.copy(saveSync = on) }
    fun setFps(fps: Int) = store.update { it.copy(fps = fps) }

    /** Perubahan HUD (kontrol) memengaruhi preset yang aktif; dibaca proses game saat mulai. */
    fun previewHud(l: HudLayout) {
        hud.value = l
    }

    fun persistHud() {
        hudStore.save(hudStore.activeName(), hud.value)
    }

    fun resetHudPositions() {
        val d = HudLayout()
        hud.value = hud.value.copy(trigger = d.trigger, keys = HudLayout.defaultKeys())
        persistHud()
    }
}

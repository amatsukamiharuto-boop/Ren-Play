package com.hitoya.renplay.feature.controls

import android.content.Context
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.io.File

/** Tombol layar. SKIP ditahan lewat hook (keyCode tidak dipakai); sisanya dikirim sebagai tombol keyboard ke SDL. */
enum class VKey(val id: String, val label: String, val keyCode: Int) {
    ENTER("enter", "Enter", KeyEvent.KEYCODE_ENTER),
    SKIP("skip", "Skip", 0),
    ROLLBACK("rollback", "Back", KeyEvent.KEYCODE_PAGE_UP),
    HIDE("hide", "H", KeyEvent.KEYCODE_H),
    ESC("esc", "Esc", KeyEvent.KEYCODE_ESCAPE),
}

/** Posisi sebagai pecahan layar (0..1) agar tetap benar di ukuran layar berbeda. */
data class KeyPos(val x: Float, val y: Float)

data class HudLayout(
    val opacity: Float = 0.55f,
    val scale: Float = 1f,
    val keysVisible: Boolean = true,
    val trigger: KeyPos = KeyPos(0.03f, 0.03f),
    val keys: Map<String, KeyPos> = defaultKeys(),
) {
    companion object {
        fun defaultKeys(): Map<String, KeyPos> = mapOf(
            VKey.ENTER.id to KeyPos(0.92f, 0.62f),
            VKey.SKIP.id to KeyPos(0.92f, 0.46f),
            VKey.ROLLBACK.id to KeyPos(0.92f, 0.30f),
            VKey.HIDE.id to KeyPos(0.92f, 0.14f),
            VKey.ESC.id to KeyPos(0.92f, 0.02f),
        )
    }
}

/** Menyimpan preset layout HUD sebagai JSON di filesDir/hud (dipakai dari proses game). */
class HudStore(context: Context) {
    private val dir = File(context.filesDir, "hud").apply { mkdirs() }

    fun presets(): List<String> =
        dir.listFiles { f -> f.extension == "json" }?.map { it.nameWithoutExtension }?.sorted() ?: emptyList()

    fun activeName(): String {
        val f = File(dir, "active.txt")
        val n = if (f.exists()) f.readText().trim() else ""
        return n.ifEmpty { "default" }
    }

    fun setActive(name: String) = File(dir, "active.txt").writeText(name)

    fun load(name: String): HudLayout {
        val f = File(dir, "$name.json")
        if (!f.exists()) return HudLayout()
        return try {
            val o = JSONObject(f.readText())
            val keysObj = o.optJSONObject("keys")
            val keys = HudLayout.defaultKeys().toMutableMap()
            if (keysObj != null) for (k in keysObj.keys()) {
                if (k !in keys) continue
                val p = keysObj.getJSONObject(k)
                keys[k] = KeyPos(p.getDouble("x").toFloat(), p.getDouble("y").toFloat())
            }
            val t = o.optJSONObject("trigger")
            HudLayout(
                opacity = o.optDouble("opacity", 0.55).toFloat(),
                scale = o.optDouble("scale", 1.0).toFloat(),
                keysVisible = o.optBoolean("keysVisible", true),
                trigger = t?.let { KeyPos(it.getDouble("x").toFloat(), it.getDouble("y").toFloat()) } ?: HudLayout().trigger,
                keys = keys,
            )
        } catch (e: Exception) {
            HudLayout()
        }
    }

    fun save(name: String, l: HudLayout) {
        val keys = JSONObject()
        l.keys.forEach { (k, p) -> keys.put(k, JSONObject().put("x", p.x.toDouble()).put("y", p.y.toDouble())) }
        val o = JSONObject()
            .put("opacity", l.opacity.toDouble())
            .put("scale", l.scale.toDouble())
            .put("keysVisible", l.keysVisible)
            .put("trigger", JSONObject().put("x", l.trigger.x.toDouble()).put("y", l.trigger.y.toDouble()))
            .put("keys", keys)
        File(dir, "$name.json").writeText(o.toString())
    }
}

/** State HUD yang bisa diamati Compose. */
class HudState(private val store: HudStore) {
    var presetName by mutableStateOf(store.activeName())
        private set
    var layout by mutableStateOf(store.load(presetName))
    var presets by mutableStateOf(store.presets())
        private set

    fun persist() {
        store.save(presetName, layout)
        store.setActive(presetName)
        presets = store.presets()
    }

    fun saveAs(name: String) {
        val clean = name.trim().replace(Regex("[^A-Za-z0-9_\\- ]"), "").ifEmpty { return }
        presetName = clean
        persist()
    }

    fun loadPreset(name: String) {
        presetName = name
        layout = store.load(name)
        store.setActive(name)
    }
}

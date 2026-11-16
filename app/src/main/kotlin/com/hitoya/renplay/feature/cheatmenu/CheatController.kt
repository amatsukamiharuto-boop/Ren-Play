package com.hitoya.renplay.feature.cheatmenu

import com.hitoya.renplay.runtime.bridge.CheatClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/** Satu variabel; [name] berupa path (mis. `money`, `player.love`, `items[0]`, `stats['str']`). */
data class VarEntry(val name: String, val type: String, val value: String)
data class LabelEntry(val name: String, val file: String, val line: Int)
data class ChoiceHint(val caption: String, val effects: List<String>)
data class GamePrefs(
    val textCps: Int,
    val afmTime: Float,
    val afmEnable: Boolean,
    val transitions: Int,
    val rollback: Boolean,
)

private fun <T> JSONArray.mapObjects(f: (JSONObject) -> T): List<T> =
    (0 until length()).map { f(getJSONObject(it)) }

private fun JSONObject.toVar() = VarEntry(getString("name"), getString("type"), get("value").toString())

/** Logika menu cheat: semua operasi berbicara dengan hook Python lewat [CheatClient]. */
class CheatController(
    private val client: CheatClient,
    private val scope: CoroutineScope,
) {
    val connected = MutableStateFlow(false)
    val status = MutableStateFlow<String?>(null)

    val vars = MutableStateFlow<List<VarEntry>>(emptyList())
    val locks = MutableStateFlow<Set<String>>(emptySet())
    /** Nilai semua variabel saat tombol Snapshot ditekan (untuk filter "Berubah"). */
    val snapshot = MutableStateFlow<Map<String, String>?>(null)

    val persistentFlags = MutableStateFlow<List<VarEntry>>(emptyList())
    val labels = MutableStateFlow<List<LabelEntry>>(emptyList())
    val hints = MutableStateFlow<List<ChoiceHint>>(emptyList())
    val prefs = MutableStateFlow<GamePrefs?>(null)
    val console = MutableStateFlow<List<String>>(emptyList())

    val turbo = MutableStateFlow(false)
    val skipUnseen = MutableStateFlow(true)
    val skipAfterChoices = MutableStateFlow(true)
    val hintsEnabled = MutableStateFlow(true)

    fun start(socketPath: String) {
        scope.launch {
            val ok = client.connect(socketPath)
            connected.value = ok
            if (!ok) {
                status.value = "Could not reach the game hook."
            } else {
                status.value = null
                poll()
            }
        }
    }

    private fun poll() = scope.launch {
        while (isActive) {
            if (hintsEnabled.value) {
                try {
                    val arr = client.call("current_menu") as? JSONArray
                    hints.value = arr?.mapObjects { o ->
                        val fx = o.optJSONArray("effects")
                        ChoiceHint(o.getString("caption"), fx?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList())
                    } ?: emptyList()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // game sedang sibuk; coba lagi di putaran berikutnya
                }
            } else {
                hints.value = emptyList()
            }
            delay(700)
        }
    }

    private fun launchSafe(block: suspend () -> Unit) = scope.launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            status.value = e.message
        }
    }

    // --- Skip dengan tahan (gestur) ---------------------------------------------------------

    fun skipHold(on: Boolean) {
        scope.launch {
            try {
                client.call("skip_hold", JSONObject().put("on", on).put("unseen", skipUnseen.value))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // abaikan: hook belum siap
            }
        }
    }

    // --- Editor variabel (ala MTool) -----------------------------------------------------------

    fun refreshVars() = launchSafe {
        val arr = client.call("list_vars") as JSONArray
        vars.value = arr.mapObjects { it.toVar() }
    }

    fun setVar(v: VarEntry, value: String) = launchSafe {
        client.call("set_var", JSONObject().put("name", v.name).put("type", v.type).put("value", value))
        vars.value = vars.value.map { if (it.name == v.name) it.copy(value = value) else it }
        status.value = "${v.name} = $value"
    }

    /** Tambah/kurangi variabel angka sebesar [step]. */
    fun stepVar(v: VarEntry, sign: Int, step: Int) {
        val cur = v.value.toDoubleOrNull() ?: 0.0
        val next = cur + sign * step
        val text = if (v.type == "int") next.toLong().toString() else next.toString()
        setVar(v, text)
    }

    fun loadLocks() = launchSafe {
        val arr = client.call("list_locks") as JSONArray
        locks.value = (0 until arr.length()).map { arr.getString(it) }.toSet()
    }

    /** Kunci nilai: variabel dijaga tetap pada nilainya meski game mengubahnya. */
    fun toggleLock(v: VarEntry) = launchSafe {
        val on = v.name !in locks.value
        client.call(
            "lock_var",
            JSONObject().put("name", v.name).put("type", v.type).put("value", v.value).put("on", on),
        )
        locks.value = if (on) locks.value + v.name else locks.value - v.name
    }

    fun takeSnapshot() {
        snapshot.value = vars.value.associate { it.name to it.value }
    }

    fun clearSnapshot() {
        snapshot.value = null
    }

    // --- Tab Game: kecepatan teks, auto-forward, transisi, rollback, skip ---------------------

    fun loadPrefs() = launchSafe {
        val o = client.call("get_prefs") as JSONObject
        prefs.value = GamePrefs(
            textCps = o.optInt("text_cps"),
            afmTime = o.optDouble("afm_time", 15.0).toFloat(),
            afmEnable = o.optBoolean("afm_enable"),
            transitions = o.optInt("transitions", 2),
            rollback = o.optBoolean("rollback"),
        )
    }

    fun setPref(key: String, value: Any) = launchSafe {
        client.call("set_prefs", JSONObject().put(key, value))
        loadPrefs()
    }

    fun applySkip() = launchSafe {
        client.call(
            "set_skip",
            JSONObject().put("turbo", turbo.value).put("unseen", skipUnseen.value).put("after_choices", skipAfterChoices.value),
        )
    }

    // --- Konsol Python --------------------------------------------------------------------------

    fun runCode(code: String) {
        if (code.isBlank()) return
        launchSafe {
            val o = client.call("run_code", JSONObject().put("code", code)) as JSONObject
            val out = o.optString("out")
            console.value = (console.value + listOf("> $code") + (if (out.isNotEmpty()) listOf(out) else emptyList())).takeLast(200)
        }
    }

    fun clearConsole() {
        console.value = emptyList()
    }

    // --- Unlock galeri & ending ------------------------------------------------------------------

    fun unlockAll(enableFlags: Boolean) = launchSafe {
        val o = client.call("unlock_all", JSONObject().put("flags", enableFlags)) as JSONObject
        status.value = "Unlocked ${o.optInt("images")} images, ${o.optInt("audio")} audio, " +
            "${o.optInt("labels")} labels, ${o.optInt("flags")} flags"
        loadPersistent()
    }

    fun refreshPersistent() = launchSafe { loadPersistent() }

    private suspend fun loadPersistent() {
        val arr = client.call("list_persistent") as JSONArray
        persistentFlags.value = arr.mapObjects { it.toVar() }
    }

    fun setPersistent(v: VarEntry, value: String) = launchSafe {
        client.call("set_persistent", JSONObject().put("name", v.name).put("type", v.type).put("value", value))
        loadPersistent()
    }

    // --- Lompat label ------------------------------------------------------------------------------

    fun refreshLabels() = launchSafe {
        val arr = client.call("list_labels") as JSONArray
        labels.value = arr.mapObjects { LabelEntry(it.getString("name"), it.optString("file"), it.optInt("line")) }
    }

    fun jump(label: String) = launchSafe {
        client.call("jump", JSONObject().put("label", label))
        status.value = "Jumping to $label…"
    }

    fun close() = client.close()
}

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

data class VarEntry(val name: String, val type: String, val value: String)
data class LabelEntry(val name: String, val file: String, val line: Int)
data class ChoiceHint(val caption: String, val effects: List<String>)

private fun <T> JSONArray.mapObjects(f: (JSONObject) -> T): List<T> =
    (0 until length()).map { f(getJSONObject(it)) }

/** Logika menu cheat: semua operasi berbicara dengan hook Python lewat [CheatClient]. */
class CheatController(
    private val client: CheatClient,
    private val scope: CoroutineScope,
) {
    val connected = MutableStateFlow(false)
    val status = MutableStateFlow<String?>(null)

    val vars = MutableStateFlow<List<VarEntry>>(emptyList())
    val persistentFlags = MutableStateFlow<List<VarEntry>>(emptyList())
    val labels = MutableStateFlow<List<LabelEntry>>(emptyList())
    val hints = MutableStateFlow<List<ChoiceHint>>(emptyList())

    val turbo = MutableStateFlow(false)
    val skipUnseen = MutableStateFlow(false)
    val skipAfterChoices = MutableStateFlow(true)
    val hintsEnabled = MutableStateFlow(true)

    private var lastFilter = ""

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

    // --- Live variable editor -------------------------------------------------------------

    fun refreshVars(filter: String = lastFilter) = launchSafe {
        lastFilter = filter
        val arr = client.call("list_vars", JSONObject().put("filter", filter)) as JSONArray
        vars.value = arr.mapObjects { VarEntry(it.getString("name"), it.getString("type"), it.get("value").toString()) }
    }

    fun setVar(v: VarEntry, value: String) = launchSafe {
        client.call("set_var", JSONObject().put("name", v.name).put("type", v.type).put("value", value))
        status.value = "${v.name} = $value"
        val arr = client.call("list_vars", JSONObject().put("filter", lastFilter)) as JSONArray
        vars.value = arr.mapObjects { VarEntry(it.getString("name"), it.getString("type"), it.get("value").toString()) }
    }

    // --- Turbo skip ------------------------------------------------------------------------

    fun applySkip() = launchSafe {
        client.call(
            "set_skip",
            JSONObject().put("turbo", turbo.value).put("unseen", skipUnseen.value).put("after_choices", skipAfterChoices.value),
        )
    }

    // --- Gallery & ending unlocker ---------------------------------------------------------

    fun unlockAll(enableFlags: Boolean) = launchSafe {
        val o = client.call("unlock_all", JSONObject().put("flags", enableFlags)) as JSONObject
        status.value = "Unlocked ${o.optInt("images")} images, ${o.optInt("audio")} audio, " +
            "${o.optInt("labels")} labels, ${o.optInt("flags")} flags"
        loadPersistent()
    }

    fun refreshPersistent() = launchSafe { loadPersistent() }

    private suspend fun loadPersistent() {
        val arr = client.call("list_persistent") as JSONArray
        persistentFlags.value = arr.mapObjects { VarEntry(it.getString("name"), it.getString("type"), it.get("value").toString()) }
    }

    fun setPersistent(v: VarEntry, value: String) = launchSafe {
        client.call("set_persistent", JSONObject().put("name", v.name).put("type", v.type).put("value", value))
        loadPersistent()
    }

    // --- Scene / label jumper --------------------------------------------------------------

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

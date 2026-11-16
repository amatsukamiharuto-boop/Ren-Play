package com.hitoya.renplay.feature.cheatmenu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hitoya.renplay.ui.i18n.LocalStr
import com.hitoya.renplay.ui.theme.Neon
import kotlinx.coroutines.delay

/** Status UI game yang dibaca/diubah dari luar Compose (gestur di GameActivity). */
class HudUiState {
    var menuOpen by mutableStateOf(false)
    var holding by mutableStateOf(false)
}

/**
 * Lapisan UI di atas layar game. TIDAK ada tombol: menu cheat dibuka dengan ketuk dua jari,
 * skip dengan menahan jari. Yang tampil hanya indikator skip, petunjuk pilihan, dan dashboard.
 */
@Composable
fun GameHud(controller: CheatController, ui: HudUiState, cheatEnabled: Boolean) {
    val s = LocalStr.current
    val hints by controller.hints.collectAsState()
    val hintsEnabled by controller.hintsEnabled.collectAsState()
    val connected by controller.connected.collectAsState()

    Box(Modifier.fillMaxSize()) {
        if (ui.holding) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 16.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xCC0B0F1A))
                    .border(1.dp, Neon.Cyan, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text(s.holdingSkip, color = Neon.Cyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        // Petunjuk pilihan: tidak menangkap sentuhan
        if (cheatEnabled && hintsEnabled && hints.isNotEmpty() && !ui.menuOpen) {
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .widthIn(max = 420.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xCC0B0F1A))
                    .border(1.dp, Neon.Cyan.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(8.dp),
            ) {
                hints.forEach { hint ->
                    val has = hint.effects.isNotEmpty()
                    Text(
                        text = (if (has) "★ " else "• ") + hint.caption + if (has) "  →  " + hint.effects.joinToString(", ") else "",
                        color = if (has) Neon.Cyan else Neon.Dim,
                        fontSize = 12.sp,
                        fontWeight = if (has) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }

        if (cheatEnabled && ui.menuOpen) {
            Dashboard(
                controller = controller,
                connected = connected,
                onClose = { ui.menuOpen = false },
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun Dashboard(controller: CheatController, connected: Boolean, onClose: () -> Unit, modifier: Modifier) {
    val s = LocalStr.current
    var tab by remember { mutableStateOf(0) }
    val status by controller.status.collectAsState()

    Surface(
        modifier = modifier.fillMaxHeight(0.94f).fillMaxWidth(0.94f).widthIn(max = 760.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xF2121829),
        border = BorderStroke(1.dp, Neon.Cyan.copy(alpha = 0.5f)),
    ) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.hudMenuTitle, color = Neon.Cyan, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    if (connected) s.hudConnected else s.hudWaiting,
                    color = if (connected) Neon.Cyan else Neon.Dim, fontSize = 11.sp,
                )
                IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Neon.Text)
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                s.tabs.forEachIndexed { i, t ->
                    FilterChip(selected = tab == i, onClick = { tab = i }, label = { Text(t, fontSize = 12.sp) })
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    0 -> VariablesTab(controller)
                    1 -> GameTab(controller)
                    2 -> UnlockTab(controller)
                    3 -> JumpTab(controller, onClose)
                    4 -> ChoicesTab(controller)
                    else -> ConsoleTab(controller)
                }
            }
            status?.let { Text(it, color = Neon.Dim, fontSize = 10.sp, maxLines = 1) }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Komponen kecil
// ---------------------------------------------------------------------------------------------

@Composable
private fun CompactField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    onDone: (() -> Unit)? = null,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = Neon.Text, fontSize = 13.sp),
        cursorBrush = SolidColor(Neon.Cyan),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        modifier = modifier,
        decorationBox = { inner ->
            Box(
                Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Neon.SurfaceHi)
                    .border(1.dp, Neon.Outline, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) Text(placeholder, color = Neon.Dim, fontSize = 12.sp, maxLines = 1)
                inner()
            }
        },
    )
}

@Composable
private fun SmallBtn(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(36.dp)) {
        Text(label, fontSize = 18.sp, color = Neon.Cyan)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Neon.Text, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Satu baris variabel: nama/path, tipe, editor nilai, dan (opsional) kunci nilai. */
@Composable
private fun VarRow(
    v: VarEntry,
    locked: Boolean,
    changed: Boolean,
    onSet: (String) -> Unit,
    onStep: ((Int) -> Unit)?,
    onLock: (() -> Unit)?,
) {
    val s = LocalStr.current
    var text by remember(v.value) { mutableStateOf(v.value) }
    val numeric = v.type == "int" || v.type == "float"
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                v.name, color = if (changed) Neon.Magenta else Neon.Text, fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1,
            )
            Text(v.type + if (changed) "  ★" else "", color = Neon.Dim, fontSize = 10.sp)
        }
        if (v.type == "bool") {
            Switch(checked = v.value.equals("true", ignoreCase = true), onCheckedChange = { onSet(it.toString()) })
        } else {
            if (numeric && onStep != null) SmallBtn("−") { onStep(-1) }
            CompactField(text, { text = it }, Modifier.width(if (numeric) 100.dp else 170.dp), onDone = { onSet(text) })
            if (numeric && onStep != null) SmallBtn("+") { onStep(1) }
            Spacer(Modifier.width(4.dp))
            Button(
                onClick = { onSet(text) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier.height(34.dp),
            ) { Text(s.btnSet, fontSize = 12.sp) }
        }
        if (onLock != null) {
            IconButton(onClick = onLock, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = if (locked) Neon.Cyan else Neon.Dim)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tab 1: Variabel (editor langsung, ala MTool)
// ---------------------------------------------------------------------------------------------

@Composable
private fun VariablesTab(c: CheatController) {
    val s = LocalStr.current
    val vars by c.vars.collectAsState()
    val locks by c.locks.collectAsState()
    val snapshot by c.snapshot.collectAsState()
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(0) }
    var step by remember { mutableStateOf(1) }
    var auto by remember { mutableStateOf(true) }

    // Muat sekali; bila "Auto" aktif, segarkan terus agar nilai berubah live saat game berjalan.
    LaunchedEffect(auto) {
        c.loadLocks()
        do {
            c.refreshVars()
            delay(1500)
        } while (auto)
    }

    val q = query.trim().lowercase()
    val shown = remember(vars, q, filter, snapshot) {
        vars.filter { v ->
            (q.isEmpty() || v.name.lowercase().contains(q) || v.value.lowercase().contains(q)) &&
                when (filter) {
                    1 -> v.type == "int" || v.type == "float"
                    2 -> v.type == "bool"
                    3 -> v.type == "str"
                    4 -> snapshot?.let { it[v.name] != v.value } ?: false
                    else -> true
                }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CompactField(query, { query = it }, Modifier.weight(1f), placeholder = s.searchVar)
            Spacer(Modifier.width(8.dp))
            Text(s.autoRefresh, color = Neon.Dim, fontSize = 11.sp)
            Switch(checked = auto, onCheckedChange = { auto = it })
            IconButton(onClick = { c.refreshVars() }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = Neon.Cyan)
            }
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(s.filterAll, s.filterNumbers, s.filterFlags, s.filterText, s.filterChanged).forEachIndexed { i, label ->
                FilterChip(selected = filter == i, onClick = { filter = i }, label = { Text(label, fontSize = 12.sp) })
            }
            Spacer(Modifier.width(6.dp))
            Text(s.stepLabel, color = Neon.Dim, fontSize = 11.sp)
            listOf(1, 10, 100, 1000).forEach { st ->
                FilterChip(selected = step == st, onClick = { step = st }, label = { Text("±$st", fontSize = 12.sp) })
            }
            Spacer(Modifier.width(6.dp))
            if (snapshot == null) {
                OutlinedButton(onClick = { c.takeSnapshot() }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp), modifier = Modifier.height(34.dp)) {
                    Text(s.snapshot, fontSize = 12.sp)
                }
            } else {
                OutlinedButton(onClick = { c.clearSnapshot() }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp), modifier = Modifier.height(34.dp)) {
                    Text(s.clearSnapshot, fontSize = 12.sp)
                }
            }
        }
        if (snapshot != null) Text(s.snapshotInfo, color = Neon.Dim, fontSize = 10.sp)
        if (shown.isEmpty()) Text(s.noVars, color = Neon.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(shown, key = { it.name }) { v ->
                VarRow(
                    v = v,
                    locked = v.name in locks,
                    changed = snapshot?.let { it[v.name] != v.value } ?: false,
                    onSet = { value -> c.setVar(v, value) },
                    onStep = { sign -> c.stepVar(v, sign, step) },
                    onLock = { c.toggleLock(v) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tab 2: Game (kecepatan teks, auto-forward, transisi, rollback, skip)
// ---------------------------------------------------------------------------------------------

@Composable
private fun GameTab(c: CheatController) {
    val s = LocalStr.current
    val prefs by c.prefs.collectAsState()
    val turbo by c.turbo.collectAsState()
    val unseen by c.skipUnseen.collectAsState()
    val after by c.skipAfterChoices.collectAsState()
    LaunchedEffect(Unit) { c.loadPrefs() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        prefs?.let { p ->
            var cps by remember(p.textCps) { mutableStateOf(p.textCps.toFloat()) }
            Text(
                s.textSpeed + ": " + if (cps.toInt() == 0) s.instant else "${cps.toInt()} cps",
                color = Neon.Text, fontSize = 13.sp,
            )
            Slider(value = cps, onValueChange = { cps = it }, onValueChangeFinished = { c.setPref("text_cps", cps.toInt()) }, valueRange = 0f..300f)

            SwitchRow(s.autoForward, p.afmEnable) { c.setPref("afm_enable", it) }
            var afm by remember(p.afmTime) { mutableStateOf(p.afmTime) }
            Text(s.autoTime + ": " + "%.1f".format(afm), color = Neon.Text, fontSize = 13.sp)
            Slider(value = afm, onValueChange = { afm = it }, onValueChangeFinished = { c.setPref("afm_time", afm.toDouble()) }, valueRange = 0f..30f)

            Text(s.transitions, color = Neon.Text, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(s.transNone, s.transSome, s.transAll).forEachIndexed { i, label ->
                    FilterChip(selected = p.transitions == i, onClick = { c.setPref("transitions", i) }, label = { Text(label, fontSize = 12.sp) })
                }
            }
            SwitchRow(s.rollbackEnable, p.rollback) { c.setPref("rollback", it) }
        }
        SwitchRow(s.skipTurbo, turbo) { c.turbo.value = it; c.applySkip() }
        SwitchRow(s.skipUnseen, unseen) { c.skipUnseen.value = it; c.applySkip() }
        SwitchRow(s.skipAfter, after) { c.skipAfterChoices.value = it; c.applySkip() }
        Text(s.skipTip, color = Neon.Dim, fontSize = 11.sp)
    }
}

// ---------------------------------------------------------------------------------------------
// Tab 3: Unlock
// ---------------------------------------------------------------------------------------------

@Composable
private fun UnlockTab(c: CheatController) {
    val s = LocalStr.current
    val flags by c.persistentFlags.collectAsState()
    LaunchedEffect(Unit) { c.refreshPersistent() }
    Column(Modifier.fillMaxSize()) {
        Button(onClick = { c.unlockAll(false) }, modifier = Modifier.fillMaxWidth()) { Text(s.unlockMain) }
        OutlinedButton(onClick = { c.unlockAll(true) }, modifier = Modifier.fillMaxWidth()) { Text(s.unlockFlags) }
        Spacer(Modifier.height(6.dp))
        Text(s.persistentFlags, color = Neon.Dim, fontSize = 11.sp)
        LazyColumn(Modifier.weight(1f)) {
            items(flags, key = { it.name }) { v ->
                VarRow(v = v, locked = false, changed = false, onSet = { value -> c.setPersistent(v, value) }, onStep = null, onLock = null)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tab 4: Lompat label
// ---------------------------------------------------------------------------------------------

@Composable
private fun JumpTab(c: CheatController, onClose: () -> Unit) {
    val s = LocalStr.current
    val labels by c.labels.collectAsState()
    var filter by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<LabelEntry?>(null) }
    LaunchedEffect(Unit) { c.refreshLabels() }
    val shown = remember(labels, filter) { labels.filter { it.name.contains(filter, ignoreCase = true) } }
    Column(Modifier.fillMaxSize()) {
        CompactField(filter, { filter = it }, Modifier.fillMaxWidth(), placeholder = s.searchLabel)
        LazyColumn(Modifier.weight(1f)) {
            items(shown, key = { it.name }) { l ->
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp)
                        .pointerInput(l) { detectTapGestures(onTap = { pending = l }) },
                ) {
                    Text(l.name, color = Neon.Text, fontSize = 13.sp)
                    Text("${l.file}:${l.line}", color = Neon.Dim, fontSize = 10.sp)
                }
            }
        }
    }
    pending?.let { l ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(s.jumpTitle(l.name)) },
            text = { Text(s.jumpBody) },
            confirmButton = { TextButton(onClick = { c.jump(l.name); pending = null; onClose() }) { Text(s.btnJump) } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(s.cancel) } },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Tab 5: Petunjuk pilihan
// ---------------------------------------------------------------------------------------------

@Composable
private fun ChoicesTab(c: CheatController) {
    val s = LocalStr.current
    val enabled by c.hintsEnabled.collectAsState()
    val hints by c.hints.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SwitchRow(s.choicesSwitch, enabled) { c.hintsEnabled.value = it }
        Text(s.choicesInfo, color = Neon.Dim, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        hints.forEach {
            Text(
                (if (it.effects.isEmpty()) "• " else "★ ") + it.caption + if (it.effects.isEmpty()) "" else "  →  " + it.effects.joinToString(", "),
                color = Neon.Text, fontSize = 12.sp,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tab 6: Konsol Python
// ---------------------------------------------------------------------------------------------

@Composable
private fun ConsoleTab(c: CheatController) {
    val s = LocalStr.current
    val out by c.console.collectAsState()
    var code by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CompactField(code, { code = it }, Modifier.weight(1f), placeholder = s.consoleHint, onDone = { c.runCode(code) })
            Spacer(Modifier.width(6.dp))
            Button(onClick = { c.runCode(code) }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp), modifier = Modifier.height(34.dp)) {
                Text(s.run, fontSize = 12.sp)
            }
            TextButton(onClick = { c.clearConsole() }) { Text(s.clear, fontSize = 12.sp) }
        }
        LazyColumn(Modifier.weight(1f).padding(top = 6.dp)) {
            items(out.size) { i ->
                val line = out[i]
                Text(
                    line,
                    color = if (line.startsWith("> ")) Neon.Cyan else Neon.Text,
                    fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                )
            }
        }
    }
}

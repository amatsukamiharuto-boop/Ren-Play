package com.hitoya.renplay.feature.cheatmenu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hitoya.renplay.feature.controls.HudState
import com.hitoya.renplay.feature.controls.KeyPos
import com.hitoya.renplay.feature.controls.VKey
import com.hitoya.renplay.feature.controls.VirtualKeyButton
import com.hitoya.renplay.feature.controls.dragToMove
import com.hitoya.renplay.ui.theme.Neon
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val TABS = listOf("Variables", "Skip", "Unlock", "Jump", "Choices", "HUD")

private fun clamp01(v: Float) = v.coerceIn(0f, 0.95f)

/**
 * Lapisan HUD yang digambar DI DALAM GameActivity (tanpa izin overlay):
 * tombol virtual, tombol melayang HiToYa, kartu petunjuk pilihan, dan dashboard cheat.
 */
@Composable
fun GameHud(
    controller: CheatController,
    hud: HudState,
    onKey: (keyCode: Int, down: Boolean) -> Unit,
) {
    var dashboardOpen by remember { mutableStateOf(false) }
    var editMode by remember { mutableStateOf(false) }
    val hints by controller.hints.collectAsState()
    val hintsEnabled by controller.hintsEnabled.collectAsState()
    val connected by controller.connected.collectAsState()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val layout = hud.layout

        if (layout.keysVisible) {
            VKey.values().forEach { k ->
                val pos = layout.keys[k.id] ?: KeyPos(0.5f, 0.5f)
                VirtualKeyButton(
                    label = k.label,
                    pos = pos,
                    screenW = w,
                    screenH = h,
                    scale = layout.scale,
                    alpha = layout.opacity,
                    editMode = editMode,
                    onKey = { down ->
                        if (k.hold) onKey(k.keyCode, down) else if (down) {
                            onKey(k.keyCode, true)
                            onKey(k.keyCode, false)
                        }
                    },
                    onMove = { d ->
                        val cur = hud.layout.keys[k.id] ?: pos
                        hud.layout = hud.layout.copy(
                            keys = hud.layout.keys + (k.id to KeyPos(clamp01(cur.x + d.x / w), clamp01(cur.y + d.y / h))),
                        )
                    },
                )
            }
        }

        // Tombol melayang (draggable, semi-transparan)
        val tp = layout.trigger
        Box(
            modifier = Modifier
                .offset { IntOffset((tp.x * w).roundToInt(), (tp.y * h).roundToInt()) }
                .size((46 * layout.scale).dp)
                .alpha(layout.opacity)
                .clip(CircleShape)
                .background(Neon.Surface)
                .border(2.dp, Neon.Magenta, CircleShape)
                .dragToMove(true) { d ->
                    val cur = hud.layout.trigger
                    hud.layout = hud.layout.copy(trigger = KeyPos(clamp01(cur.x + d.x / w), clamp01(cur.y + d.y / h)))
                }
                .pointerInput(Unit) { detectTapGestures(onTap = { dashboardOpen = !dashboardOpen }) },
            contentAlignment = Alignment.Center,
        ) {
            Text("HY", color = Neon.Cyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }

        // Petunjuk pilihan: tidak menangkap sentuhan (Box biasa)
        if (hintsEnabled && hints.isNotEmpty() && !dashboardOpen) {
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

        if (editMode) {
            Button(
                onClick = { editMode = false; hud.persist() },
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
            ) { Text("Done editing layout") }
        }

        if (dashboardOpen && !editMode) {
            Dashboard(
                controller = controller,
                hud = hud,
                connected = connected,
                onClose = { dashboardOpen = false; hud.persist() },
                onEditLayout = { dashboardOpen = false; editMode = true },
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun Dashboard(
    controller: CheatController,
    hud: HudState,
    connected: Boolean,
    onClose: () -> Unit,
    onEditLayout: () -> Unit,
    modifier: Modifier,
) {
    var tab by remember { mutableStateOf(0) }
    val status by controller.status.collectAsState()

    Surface(
        modifier = modifier.fillMaxHeight(0.9f).fillMaxWidth(0.88f).widthIn(max = 620.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xF2121829),
        border = BorderStroke(1.dp, Neon.Cyan.copy(alpha = 0.5f)),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("HiToYa Cheat Menu", color = Neon.Cyan, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(if (connected) "● connected" else "○ waiting for game…", color = if (connected) Neon.Cyan else Neon.Dim, fontSize = 11.sp)
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "Close", tint = Neon.Text) }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TABS.forEachIndexed { i, t -> FilterChip(selected = tab == i, onClick = { tab = i }, label = { Text(t) }) }
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.weight(1f)) {
                when (tab) {
                    0 -> VariablesTab(controller)
                    1 -> SkipTab(controller)
                    2 -> UnlockTab(controller)
                    3 -> JumpTab(controller, onClose)
                    4 -> ChoicesTab(controller)
                    else -> HudTab(hud, onEditLayout)
                }
            }
            status?.let { Text(it, color = Neon.Dim, fontSize = 11.sp, maxLines = 2) }
        }
    }
}

@Composable
private fun VariablesTab(c: CheatController) {
    val vars by c.vars.collectAsState()
    var filter by remember { mutableStateOf("") }
    LaunchedEffect(filter) { delay(250); c.refreshVars(filter) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(filter, { filter = it }, label = { Text("Search variable") }, singleLine = true, modifier = Modifier.weight(1f))
            IconButton(onClick = { c.refreshVars(filter) }) { Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Neon.Cyan) }
        }
        if (vars.isEmpty()) Text("No editable variables found yet. Start or load a game first.", color = Neon.Dim, fontSize = 12.sp)
        LazyColumn { items(vars, key = { it.name }) { v -> VarRow(v) { value -> c.setVar(v, value) } } }
    }
}

@Composable
private fun VarRow(v: VarEntry, onSet: (String) -> Unit) {
    var text by remember(v.value) { mutableStateOf(v.value) }
    val numeric = v.type == "int" || v.type == "float"
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(v.name, color = Neon.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(v.type, color = Neon.Dim, fontSize = 10.sp)
        }
        if (v.type == "bool") {
            Switch(checked = v.value.equals("true", ignoreCase = true), onCheckedChange = { onSet(it.toString()) })
        } else {
            if (numeric) TextButton(onClick = { onSet(shift(v, -1.0)) }) { Text("−1") }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                modifier = Modifier.width(110.dp),
                keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text),
            )
            if (numeric) TextButton(onClick = { onSet(shift(v, 1.0)) }) { Text("+1") }
            Button(onClick = { onSet(text) }) { Text("Set") }
        }
    }
}

private fun shift(v: VarEntry, d: Double): String {
    val n = v.value.toDoubleOrNull() ?: 0.0
    return if (v.type == "int") (n + d).toLong().toString() else (n + d).toString()
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Neon.Text, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SkipTab(c: CheatController) {
    val turbo by c.turbo.collectAsState()
    val unseen by c.skipUnseen.collectAsState()
    val after by c.skipAfterChoices.collectAsState()
    Column {
        SwitchRow("Turbo skip (ignore skip locks)", turbo) { c.turbo.value = it; c.applySkip() }
        SwitchRow("Skip unread text", unseen) { c.skipUnseen.value = it; c.applySkip() }
        SwitchRow("Keep skipping after choices", after) { c.skipAfterChoices.value = it; c.applySkip() }
        Text("Tip: the on-screen Tab button toggles skipping.", color = Neon.Dim, fontSize = 11.sp)
    }
}

@Composable
private fun UnlockTab(c: CheatController) {
    val flags by c.persistentFlags.collectAsState()
    LaunchedEffect(Unit) { c.refreshPersistent() }
    Column {
        Button(onClick = { c.unlockAll(false) }, modifier = Modifier.fillMaxWidth()) { Text("Unlock gallery, music room & replays") }
        OutlinedButton(onClick = { c.unlockAll(true) }, modifier = Modifier.fillMaxWidth()) { Text("…and enable every persistent flag") }
        Spacer(Modifier.height(8.dp))
        Text("Persistent flags", color = Neon.Dim, fontSize = 11.sp)
        LazyColumn { items(flags, key = { it.name }) { v -> VarRow(v) { value -> c.setPersistent(v, value) } } }
    }
}

@Composable
private fun JumpTab(c: CheatController, onClose: () -> Unit) {
    val labels by c.labels.collectAsState()
    var filter by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<LabelEntry?>(null) }
    LaunchedEffect(Unit) { c.refreshLabels() }
    val shown = remember(labels, filter) { labels.filter { it.name.contains(filter, ignoreCase = true) } }
    Column {
        OutlinedTextField(filter, { filter = it }, label = { Text("Search label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        LazyColumn {
            items(shown, key = { it.name }) { l ->
                Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).pointerInput(l) { detectTapGestures(onTap = { pending = l }) }) {
                    Text(l.name, color = Neon.Text, fontSize = 13.sp)
                    Text("${l.file}:${l.line}", color = Neon.Dim, fontSize = 10.sp)
                }
            }
        }
    }
    pending?.let { l ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Jump to “${l.name}”?") },
            text = { Text("Unsaved progress in the current scene will be lost.") },
            confirmButton = { TextButton(onClick = { c.jump(l.name); pending = null; onClose() }) { Text("Jump") } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ChoicesTab(c: CheatController) {
    val enabled by c.hintsEnabled.collectAsState()
    val hints by c.hints.collectAsState()
    Column {
        SwitchRow("Highlight choices that change variables", enabled) { c.hintsEnabled.value = it }
        Text("Hints appear at the top of the screen while a choice menu is showing (★ = changes a variable).", color = Neon.Dim, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        hints.forEach {
            Text((if (it.effects.isEmpty()) "• " else "★ ") + it.caption + if (it.effects.isEmpty()) "" else "  →  " + it.effects.joinToString(", "), color = Neon.Text, fontSize = 12.sp)
        }
    }
}

@Composable
private fun HudTab(hud: HudState, onEditLayout: () -> Unit) {
    var presetName by remember { mutableStateOf("") }
    val layout = hud.layout
    Column(Modifier.fillMaxWidth()) {
        SwitchRow("Show virtual keys", layout.keysVisible) { hud.layout = layout.copy(keysVisible = it) }
        Text("Opacity", color = Neon.Dim, fontSize = 11.sp)
        Slider(value = layout.opacity, onValueChange = { hud.layout = layout.copy(opacity = it) }, valueRange = 0.2f..1f)
        Text("Scale", color = Neon.Dim, fontSize = 11.sp)
        Slider(value = layout.scale, onValueChange = { hud.layout = layout.copy(scale = it) }, valueRange = 0.6f..1.6f)
        Button(onClick = onEditLayout) { Text("Move buttons…") }
        Spacer(Modifier.height(8.dp))
        Text("Presets (active: ${hud.presetName})", color = Neon.Dim, fontSize = 11.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            hud.presets.forEach { p -> FilterChip(selected = p == hud.presetName, onClick = { hud.loadPreset(p) }, label = { Text(p) }) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(presetName, { presetName = it }, label = { Text("Preset name") }, singleLine = true, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Button(onClick = { hud.saveAs(presetName); presetName = "" }) { Text("Save") }
        }
    }
}

package com.hitoya.renplay.feature.controls

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hitoya.renplay.feature.cheatmenu.HudUiState
import com.hitoya.renplay.ui.i18n.LocalHud
import com.hitoya.renplay.ui.theme.Neon
import kotlin.math.roundToInt

/** Status kontrol layar. Dibaca dari GameActivity untuk memutuskan sentuhan mana yang melewati deteksi gestur. */
class ControlsState {
    var popupOpen by mutableStateOf(false)
    private val rects = HashMap<String, Rect>()

    fun setRects(m: Map<String, Rect>) {
        rects.clear()
        rects.putAll(m)
    }

    fun hits(x: Float, y: Float): Boolean {
        val p = Offset(x, y)
        return rects.values.any { it.contains(p) }
    }
}

private const val MENU_DP = 44
private const val KEY_DP = 52

/**
 * Tombol menu (≡) di pojok + tombol layar (Enter, Skip, dst). Menu berisi: 1) Gamepad on/off, 2) Cheat, 3) Keluar.
 */
@Composable
fun GameControls(
    hud: HudState,
    ui: HudUiState,
    cs: ControlsState,
    cheatEnabled: Boolean,
    onKey: (VKey, Boolean) -> Unit,
    onExit: () -> Unit,
) {
    val t = LocalHud.current
    val density = LocalDensity.current.density
    var size by remember { mutableStateOf(IntSize.Zero) }
    var confirmExit by remember { mutableStateOf(false) }
    val l = hud.layout
    val w = size.width.toFloat()
    val h = size.height.toFloat()
    val menuPx = MENU_DP * density
    val hidden = ui.menuOpen

    SideEffect {
        val m = HashMap<String, Rect>()
        if (w > 0f && !hidden) {
            m["menu"] = Rect(l.trigger.x * w, l.trigger.y * h, l.trigger.x * w + menuPx, l.trigger.y * h + menuPx)
            if (l.keysVisible) {
                val s = KEY_DP * l.scale * density
                for (k in VKey.values()) {
                    val p = l.keys[k.id] ?: continue
                    m[k.id] = Rect(p.x * w, p.y * h, p.x * w + s, p.y * h + s)
                }
            }
        }
        cs.setRects(m)
    }

    Box(Modifier.fillMaxSize().onSizeChanged { size = it }) {
        if (!hidden && w > 0f) {
            if (l.keysVisible) {
                for (k in VKey.values()) {
                    val p = l.keys[k.id] ?: continue
                    VirtualKeyButton(
                        label = k.label,
                        pos = p,
                        screenW = w,
                        screenH = h,
                        scale = l.scale,
                        alpha = l.opacity,
                        editMode = false,
                        onKey = { down -> onKey(k, down) },
                        onMove = {},
                    )
                }
            }

            Box(
                Modifier
                    .offset { IntOffset((l.trigger.x * w).roundToInt(), (l.trigger.y * h).roundToInt()) }
                    .size(MENU_DP.dp)
                    .alpha(l.opacity.coerceAtLeast(0.45f))
                    .clip(CircleShape)
                    .background(Neon.Surface)
                    .border(1.5.dp, Neon.Cyan, CircleShape)
                    .pointerInput(Unit) { detectTapGestures(onTap = { cs.popupOpen = true }) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Menu, contentDescription = t.menu, tint = Neon.Text)
            }

            if (cs.popupOpen) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) { detectTapGestures(onTap = { cs.popupOpen = false }) },
                )
                Surface(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (l.trigger.x * w).roundToInt(),
                                (l.trigger.y * h + menuPx + 8 * density).roundToInt(),
                            )
                        }
                        .width(220.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xF2121829),
                    border = BorderStroke(1.dp, Neon.Cyan.copy(alpha = 0.5f)),
                ) {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(t.gamepad, color = Neon.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Switch(
                                checked = l.keysVisible,
                                onCheckedChange = {
                                    hud.layout = hud.layout.copy(keysVisible = it)
                                    hud.persist()
                                },
                            )
                        }
                        if (cheatEnabled) {
                            MenuRow(t.cheat) {
                                cs.popupOpen = false
                                ui.menuOpen = true
                            }
                        }
                        MenuRow(t.exit) {
                            cs.popupOpen = false
                            confirmExit = true
                        }
                    }
                }
            }
        }

        if (confirmExit) {
            AlertDialog(
                onDismissRequest = { confirmExit = false },
                title = { Text(t.exitTitle) },
                text = { Text(t.exitBody) },
                confirmButton = { TextButton(onClick = { confirmExit = false; onExit() }) { Text(t.exitConfirm) } },
                dismissButton = { TextButton(onClick = { confirmExit = false }) { Text(t.cancel) } },
            )
        }
    }
}

@Composable
private fun MenuRow(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = Neon.Text,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
    )
}

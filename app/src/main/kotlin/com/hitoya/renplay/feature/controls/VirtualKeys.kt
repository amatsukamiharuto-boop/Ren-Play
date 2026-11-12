package com.hitoya.renplay.feature.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hitoya.renplay.ui.theme.Neon
import kotlin.math.roundToInt

/** Modifier untuk menggeser elemen dengan jari (hanya aktif jika [enabled]). */
@Composable
fun Modifier.dragToMove(enabled: Boolean, onDrag: (Offset) -> Unit): Modifier {
    if (!enabled) return this
    val current by rememberUpdatedState(onDrag)
    return this.pointerInput(Unit) {
        detectDragGestures { change, amount ->
            change.consume()
            current(amount)
        }
    }
}

/**
 * Tombol virtual. Mode normal: menekan = key down, melepas = key up (cocok untuk Ctrl-hold).
 * Mode edit: tombol bisa digeser untuk mengatur posisi.
 */
@Composable
fun VirtualKeyButton(
    label: String,
    pos: KeyPos,
    screenW: Float,
    screenH: Float,
    scale: Float,
    alpha: Float,
    editMode: Boolean,
    onKey: (down: Boolean) -> Unit,
    onMove: (Offset) -> Unit,
) {
    val keyCb by rememberUpdatedState(onKey)
    Box(
        modifier = Modifier
            .offset { IntOffset((pos.x * screenW).roundToInt(), (pos.y * screenH).roundToInt()) }
            .size((52 * scale).dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(Neon.Surface)
            .border(1.5.dp, if (editMode) Neon.Magenta else Neon.Cyan, CircleShape)
            .dragToMove(editMode, onMove)
            .then(
                if (editMode) Modifier else Modifier.pointerInput(Unit) {
                    detectTapGestures(onPress = {
                        keyCb(true)
                        tryAwaitRelease()
                        keyCb(false)
                    })
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Neon.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

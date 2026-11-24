package com.hitoya.renplay.feature.onboarding

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import com.hitoya.renplay.ui.theme.Neon

/** Tooltip: muncul saat tombol ditekan lama. Bungkus tombol ikon/aksi yang tidak punya label. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Tip(text: String, content: @Composable () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip(containerColor = Neon.SurfaceHi, contentColor = Neon.Text) { Text(text) }
        },
        state = rememberTooltipState(),
        content = content,
    )
}

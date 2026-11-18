package com.hitoya.renplay.feature.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

private val Ink = Color(0xFF0A0A0A)

@Composable
fun HitoyaLogo(size: Dp = 76.dp, modifier: Modifier = Modifier) {
    val gap = size / 26
    val letter = with(LocalDensity.current) { (size * 0.34f).toSp() }
    Column(
        modifier.size(size).background(Ink).padding(gap),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            LogoCell("R", false, letter, Modifier.weight(1f))
            LogoCell("R", true, letter, Modifier.weight(1f))
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            LogoCell("A", false, letter, Modifier.weight(1f))
            LogoCell("L", false, letter, Modifier.weight(1f))
        }
    }
}

@Composable
private fun LogoCell(text: String, filled: Boolean, fontSize: TextUnit, modifier: Modifier) {
    Box(
        modifier.fillMaxHeight().background(if (filled) Ink else Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (filled) Color.White else Ink,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

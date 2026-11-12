package com.hitoya.renplay.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Palet HiToYa Interactive: dark + aksen neon cyber-minimalis. */
object Neon {
    val Bg = Color(0xFF0B0F1A)
    val Surface = Color(0xFF121829)
    val SurfaceHi = Color(0xFF1B2338)
    val Cyan = Color(0xFF00E5FF)
    val Magenta = Color(0xFFFF2BD6)
    val Text = Color(0xFFE6EEF8)
    val Dim = Color(0xFF8A96A8)
    val Outline = Color(0xFF2B3550)
}

@Composable
fun RenPlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Neon.Cyan,
            onPrimary = Color.Black,
            secondary = Neon.Magenta,
            background = Neon.Bg,
            onBackground = Neon.Text,
            surface = Neon.Surface,
            onSurface = Neon.Text,
            surfaceVariant = Neon.SurfaceHi,
            onSurfaceVariant = Neon.Dim,
            outline = Neon.Outline,
        ),
        content = content,
    )
}

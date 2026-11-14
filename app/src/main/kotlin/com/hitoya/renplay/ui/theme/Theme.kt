package com.hitoya.renplay.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Pilihan tema warna aksen (semuanya gelap + neon). */
enum class AccentTheme(val id: Int, val accent: Color, val secondary: Color) {
    CYAN(0, Color(0xFF00E5FF), Color(0xFFFF2BD6)),
    MAGENTA(1, Color(0xFFFF2BD6), Color(0xFF00E5FF)),
    GREEN(2, Color(0xFF3DFF7A), Color(0xFFFFD60A)),
    ORANGE(3, Color(0xFFFF9100), Color(0xFF00E5FF));

    companion object {
        fun of(id: Int): AccentTheme = values().firstOrNull { it.id == id } ?: CYAN
    }
}

/**
 * Palet HiToYa/HITOYA Interactive. Nilainya mengikuti tema terpilih lewat [apply];
 * pemanggil membungkus UI dengan key(themeId, amoled) agar seluruh UI dibangun ulang saat tema berganti.
 * (Nama `Cyan` dipertahankan = warna aksen utama, `Magenta` = aksen kedua.)
 */
object Neon {
    private var theme = AccentTheme.CYAN
    private var amoled = false

    fun apply(themeId: Int, amoledBackground: Boolean) {
        theme = AccentTheme.of(themeId)
        amoled = amoledBackground
    }

    val Bg: Color get() = if (amoled) Color.Black else Color(0xFF0B0F1A)
    val Surface: Color get() = if (amoled) Color(0xFF0A0A0A) else Color(0xFF121829)
    val SurfaceHi: Color get() = if (amoled) Color(0xFF161616) else Color(0xFF1B2338)
    val Cyan: Color get() = theme.accent
    val Magenta: Color get() = theme.secondary
    val Text: Color = Color(0xFFE6EEF8)
    val Dim: Color = Color(0xFF8A96A8)
    val Outline: Color get() = if (amoled) Color(0xFF262626) else Color(0xFF2B3550)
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

package com.rrgindia.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.rrgindia.app.data.Quadrant

// TradingView-inspired palette tokens
data class RrgPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val border: Color,
    val gridLine: Color,
    val axisLine: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val leading: Color = Color(0xFF26A69A),
    val weakening: Color = Color(0xFFF59E0B),
    val lagging: Color = Color(0xFFEF5350),
    val improving: Color = Color(0xFF2962FF)
) {
    fun colorFor(quadrant: Quadrant): Color = when (quadrant) {
        Quadrant.LEADING -> leading
        Quadrant.WEAKENING -> weakening
        Quadrant.LAGGING -> lagging
        Quadrant.IMPROVING -> improving
    }

    fun tintFor(quadrant: Quadrant): Color = colorFor(quadrant).copy(alpha = if (isDark) 0.10f else 0.08f)
}

private val DarkPalette = RrgPalette(
    isDark = true,
    background = Color(0xFF131722),
    surface = Color(0xFF1E222D),
    surfaceVariant = Color(0xFF262B38),
    border = Color(0xFF2A2E39),
    gridLine = Color(0x22D1D4DC),
    axisLine = Color(0x66D1D4DC),
    textPrimary = Color(0xFFD1D4DC),
    textMuted = Color(0xFF787B86)
)

private val LightPalette = RrgPalette(
    isDark = false,
    background = Color(0xFFF3F4F6),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF0F3FA),
    border = Color(0xFFE0E3EB),
    gridLine = Color(0x18131722),
    axisLine = Color(0x55131722),
    textPrimary = Color(0xFF131722),
    textMuted = Color(0xFF6B7280)
)

val LocalRrgPalette = staticCompositionLocalOf { DarkPalette }

@Composable
fun RrgIndiaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.improving,
            onPrimary = Color.White,
            secondary = palette.leading,
            background = palette.background,
            surface = palette.surface,
            surfaceVariant = palette.surfaceVariant,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border
        )
    } else {
        lightColorScheme(
            primary = palette.improving,
            onPrimary = Color.White,
            secondary = palette.leading,
            background = palette.background,
            surface = palette.surface,
            surfaceVariant = palette.surfaceVariant,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border
        )
    }

    CompositionLocalProvider(LocalRrgPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

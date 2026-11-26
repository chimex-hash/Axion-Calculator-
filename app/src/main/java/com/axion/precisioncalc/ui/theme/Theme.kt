package com.axion.precisioncalc.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class AxionPalette(
    val isDark: Boolean,
    val background: Color,
    val surfacePanel: Color,
    val keyDigitSurface: Color,
    val keySciSurface: Color,
    val keyOperatorSurface: Color,
    val keyPrimaryEquals: Color,
    val keyPrimaryEqualsText: Color,
    val keyBorder: Color,
    val keyOperatorBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentCyan: Color,
    val errorText: Color
)

val DarkAxionPalette = AxionPalette(
    isDark = true,
    background = Color(0xFF0A0D12),
    surfacePanel = Color(0xFF10151E),
    keyDigitSurface = Color(0xFF141923),
    keySciSurface = Color(0xFF111722),
    keyOperatorSurface = Color(0xFF16222E),
    keyPrimaryEquals = Color(0xFF00E5FF),
    keyPrimaryEqualsText = Color(0xFF04131A),
    keyBorder = Color(0xFF232D3F),
    keyOperatorBorder = Color(0xFF00E5FF).copy(alpha = 0.32f),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFFCBD5E1),
    textMuted = Color(0xFF64748B),
    accentCyan = Color(0xFF00E5FF),
    errorText = Color(0xFFFB7185)
)

val LightAxionPalette = AxionPalette(
    isDark = false,
    background = Color(0xFFF4F7FA),
    surfacePanel = Color(0xFFEAF0F6),
    keyDigitSurface = Color(0xFFFFFFFF),
    keySciSurface = Color(0xFFF8FAFC),
    keyOperatorSurface = Color(0xFFE6F4F8),
    keyPrimaryEquals = Color(0xFF007C91),
    keyPrimaryEqualsText = Color(0xFFFFFFFF),
    keyBorder = Color(0xFFDCE3EC),
    keyOperatorBorder = Color(0xFF007C91).copy(alpha = 0.28f),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF334155),
    textMuted = Color(0xFF64748B),
    accentCyan = Color(0xFF007C91),
    errorText = Color(0xFFE11D48)
)

val LocalAxionPalette = staticCompositionLocalOf { DarkAxionPalette }

val TabularExpressionStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    fontSize = 32.sp,
    lineHeight = 40.sp,
    fontFeatureSettings = "tnum"
)

val TabularPreviewStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.SemiBold,
    fontSize = 22.sp,
    fontFeatureSettings = "tnum"
)

@Composable
fun AxionCalculatorTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkAxionPalette else LightAxionPalette
    val m3Colors = if (darkTheme) {
        darkColorScheme(
            primary = palette.accentCyan,
            background = palette.background,
            surface = palette.surfacePanel,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = palette.accentCyan,
            background = palette.background,
            surface = palette.surfacePanel,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    }

    CompositionLocalProvider(LocalAxionPalette provides palette) {
        MaterialTheme(
            colorScheme = m3Colors,
            content = content
        )
    }
}

package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class CyberColors(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorder: Color,
    val subtleBorder: Color,
    val cyanAccent: Color,
    val emeraldAccent: Color,
    val indigoAccent: Color,
    val amberAccent: Color,
    val roseAccent: Color,
    val purpleAccent: Color,
    val gridLine: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

val DarkCyberColors = CyberColors(
    isDark = true,
    glassSurface = CyberCardGlass,
    glassSurfaceElevated = CyberSurfaceElevated,
    glassBorder = CyberBorderGlow,
    subtleBorder = CyberBorderSubtle,
    cyanAccent = NeonCyan,
    emeraldAccent = NeonEmerald,
    indigoAccent = NeonIndigo,
    amberAccent = NeonAmber,
    roseAccent = NeonRose,
    purpleAccent = NeonPurple,
    gridLine = Color(0x1422D3EE),
    orbPrimary = Color(0x2E06B6D4),
    orbSecondary = Color(0x2810B981),
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary
)

val LightCyberColors = CyberColors(
    isDark = false,
    glassSurface = LightCardGlass,
    glassSurfaceElevated = LightSurfaceElevated,
    glassBorder = LightBorderGlow,
    subtleBorder = LightBorderSubtle,
    cyanAccent = LightCyan,
    emeraldAccent = LightEmerald,
    indigoAccent = LightIndigo,
    amberAccent = Color(0xFFD97706),
    roseAccent = Color(0xFFE11D48),
    purpleAccent = Color(0xFF7C3AED),
    gridLine = Color(0x0D0891B2),
    orbPrimary = Color(0x180891B2),
    orbSecondary = Color(0x16059669),
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary
)

val LocalCyberColors = staticCompositionLocalOf { DarkCyberColors }

private val DarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = Color(0xFF042029),
    primaryContainer = Color(0xFF0E3A4D),
    onPrimaryContainer = Color(0xFFA5F3FC),
    secondary = NeonEmerald,
    onSecondary = Color(0xFF022C22),
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = NeonIndigo,
    onTertiary = Color(0xFF1E1B4B),
    background = CyberVoid,
    onBackground = DarkTextPrimary,
    surface = CyberSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = CyberSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = CyberBorderSubtle,
    error = NeonRose,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = LightCyan,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFFAFE),
    onPrimaryContainer = Color(0xFF0E7490),
    secondary = LightEmerald,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = LightIndigo,
    onTertiary = Color.White,
    background = LightVoid,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorderSubtle,
    error = Color(0xFFE11D48),
    onError = Color.White
)

@Composable
fun StockInventoryTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val cyberColors = if (darkTheme) DarkCyberColors else LightCyberColors

    CompositionLocalProvider(LocalCyberColors provides cyberColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}

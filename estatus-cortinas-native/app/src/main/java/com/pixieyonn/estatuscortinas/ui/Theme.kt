package com.pixieyonn.estatuscortinas.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Neon dark palette — elegant dark with neon accents
val NeonBackground = Color(0xFF050510)
val NeonSurface = Color(0xFF12121F)
val NeonSurfaceVariant = Color(0xFF1A1A2E)
val NeonSurfaceContainer = Color(0xFF16162A)
val NeonOnSurface = Color(0xFFF5F5FF)
val NeonOnSurfaceVariant = Color(0xFFA0A0C0)
val NeonOutline = Color(0xFF2A2A45)
val NeonOutlineVariant = Color(0xFF23233A)

val NeonCyan = Color(0xFF00E5FF)
val NeonMint = Color(0xFF00FF9D)
val NeonPurple = Color(0xFFB388FF)
val NeonViolet = Color(0xFF9D6BFF)
val NeonAmber = Color(0xFFFFAB00)
val NeonPink = Color(0xFFFF2E9A)
val NeonRed = Color(0xFFFF3B5C)
val NeonOnNeon = Color(0xFF050510)

private val NeonDarkColors = darkColorScheme(
    primary = NeonCyan,
    onPrimary = NeonOnNeon,
    primaryContainer = Color(0xFF0F2A33),
    onPrimaryContainer = Color(0xFF7DEFFF),
    secondary = NeonPurple,
    onSecondary = NeonOnNeon,
    secondaryContainer = Color(0xFF2A1F4A),
    onSecondaryContainer = Color(0xFFD8C4FF),
    tertiary = NeonPink,
    onTertiary = NeonOnNeon,
    tertiaryContainer = Color(0xFF3A0F2A),
    onTertiaryContainer = Color(0xFFFFB3DC),
    background = NeonBackground,
    onBackground = NeonOnSurface,
    surface = NeonSurface,
    onSurface = NeonOnSurface,
    surfaceVariant = NeonSurfaceVariant,
    onSurfaceVariant = NeonOnSurfaceVariant,
    surfaceContainer = NeonSurfaceContainer,
    surfaceContainerHigh = Color(0xFF1E1E33),
    surfaceContainerHighest = Color(0xFF24243D),
    outline = NeonOutline,
    outlineVariant = NeonOutlineVariant,
    error = NeonRed,
    onError = NeonOnNeon,
    errorContainer = Color(0xFF3A0F1A),
    onErrorContainer = Color(0xFFFFB3C1)
)

@Composable
fun EstatusTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NeonDarkColors, content = content)
}

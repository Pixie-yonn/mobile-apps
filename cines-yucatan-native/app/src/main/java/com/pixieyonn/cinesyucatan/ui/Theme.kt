package com.pixieyonn.cinesyucatan.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta v1.1: Black Metal #0A050C + Prestige Mauve #FBAEE9, acentos #ADDFF1 y #003152
val NeonBackground = Color(0xFF0A050C)
val NeonSurface = Color(0xFF1C1218)
val NeonSurfaceVariant = Color(0xFF2A1A24)
val NeonSurfaceContainer = Color(0xFF221419)
val NeonOnSurface = Color(0xFFFFF5FA)
val NeonOnSurfaceVariant = Color(0xFFC2A6B8)
val NeonOutline = Color(0xFF4A2E3E)
val NeonOutlineVariant = Color(0xFF331E2A)

val NeonCyan = Color(0xFFFBAEE9)
val NeonMint = Color(0xFFADDFF1)
val NeonPurple = Color(0xFFADDFF1)
val NeonViolet = Color(0xFF003152)
val NeonAmber = Color(0xFFFBAEE9)
val NeonPink = Color(0xFFFBAEE9)
val NeonRed = Color(0xFFFF6B81)
val NeonOnNeon = Color(0xFF0A050C)

private val NeonDarkColors = darkColorScheme(
    primary = NeonCyan,
    onPrimary = NeonOnNeon,
    primaryContainer = Color(0xFF3A1F30),
    onPrimaryContainer = Color(0xFFFFD6F0),
    secondary = NeonPurple,
    onSecondary = NeonOnNeon,
    secondaryContainer = Color(0xFF1A2E44),
    onSecondaryContainer = Color(0xFFD6EAF8),
    tertiary = NeonPink,
    onTertiary = NeonOnNeon,
    tertiaryContainer = Color(0xFF3A1F30),
    onTertiaryContainer = Color(0xFFFFD6F0),
    background = NeonBackground,
    onBackground = NeonOnSurface,
    surface = NeonSurface,
    onSurface = NeonOnSurface,
    surfaceVariant = NeonSurfaceVariant,
    onSurfaceVariant = NeonOnSurfaceVariant,
    surfaceContainer = NeonSurfaceContainer,
    surfaceContainerHigh = Color(0xFF2E1C28),
    surfaceContainerHighest = Color(0xFF38222E),
    outline = NeonOutline,
    outlineVariant = NeonOutlineVariant,
    error = NeonRed,
    onError = NeonOnNeon,
    errorContainer = Color(0xFF3A1F30),
    onErrorContainer = Color(0xFFFFD6F0)
)

@Composable
fun CinesTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NeonDarkColors, content = content)
}

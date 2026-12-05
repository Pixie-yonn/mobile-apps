package com.pixieyonn.estatuscortinas.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme

private val LightColors = lightColorScheme(
    primary = Color(0xFFD97706),
    onPrimary = Color(0xFF1B1E1A),
    secondary = Color(0xFF5D645C),
    background = Color(0xFFECEEE9),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1E1A)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF59E0B),
    onPrimary = Color(0xFF1B1E1A),
    secondary = Color(0xFF9AA294),
    background = Color(0xFF101311),
    surface = Color(0xFF1A1E1A),
    onSurface = Color(0xFFEDF0E9)
)

@Composable
fun EstatusTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, content = content)
}

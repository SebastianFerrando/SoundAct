package com.teatro.sonidos.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Gris carbón (no negro puro) y texto marfil (no blanco puro) para no cansar la vista.
private val Colors = darkColorScheme(
    primary = Color(0xFFE0B16A),
    onPrimary = Color(0xFF2B1D05),
    primaryContainer = Color(0xFF4A3819),
    onPrimaryContainer = Color(0xFFF5DDB5),
    secondary = Color(0xFF8FBFB0),
    onSecondary = Color(0xFF0C2A22),
    secondaryContainer = Color(0xFF26433B),
    onSecondaryContainer = Color(0xFFCBE8DF),
    background = Color(0xFF121417),
    onBackground = Color(0xFFDEDBD4),
    surface = Color(0xFF121417),
    onSurface = Color(0xFFDEDBD4),
    surfaceVariant = Color(0xFF262A31),
    onSurfaceVariant = Color(0xFFB4B1AA),
    surfaceContainerLowest = Color(0xFF0E1013),
    surfaceContainerLow = Color(0xFF181B1F),
    surfaceContainer = Color(0xFF1B1E23),
    surfaceContainerHigh = Color(0xFF22262C),
    surfaceContainerHighest = Color(0xFF2A2E35),
    outline = Color(0xFF6E6C67),
    error = Color(0xFFE39A91),
)

@Composable
fun TeatroTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}

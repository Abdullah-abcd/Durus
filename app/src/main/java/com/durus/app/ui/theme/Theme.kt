package com.durus.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Bg = Color(0xFF0E0F0E)
val Surface = Color(0xFF1A1C1A)
val Accent = Color(0xFFD9B45B)
val Green = Color(0xFF1F7A5A)
val Muted = Color(0xFF9AA29C)

@Composable
fun DurusTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            onPrimary = Color(0xFF1A1405),
            secondary = Green,
            background = Bg,
            surface = Surface,
            surfaceVariant = Color(0xFF242724),
            onBackground = Color(0xFFF1F3F1),
            onSurface = Color(0xFFF1F3F1),
            onSurfaceVariant = Muted,
        ),
        content = content
    )
}

package com.durus.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.durus.app.data.repo.SettingsRepository.ThemeMode

/** Gold of the Haram's doors and minarets: the app's signature colour. */
val Accent = Color(0xFFC9A227)
/** Warm dark surfaces (no blue tint): a block (video + its buttons) and a subject tile. */
val Card = Color(0xFF1C1A17)
val Tile = Color(0xFF221F1B)

private val Dark = darkColorScheme(
    primary = Color(0xFFD4AF37),
    onPrimary = Color(0xFF1A1405),
    secondary = Color(0xFF2E2716),
    onSecondary = Color(0xFFF3E9CC),
    background = Color(0xFF0B0B0A),
    surface = Color(0xFF151513),
    surfaceVariant = Color(0xFF22211D),
    onBackground = Color(0xFFF2EFE6),
    onSurface = Color(0xFFF2EFE6),
    onSurfaceVariant = Color(0xFFA8A293),
    outline = Color(0xFF4A4535),
)

private val Light = lightColorScheme(
    primary = Color(0xFF9C7A1E),
    onPrimary = Color.White,
    secondary = Color(0xFFF1E6C6),
    onSecondary = Color(0xFF3A2E0C),
    background = Color(0xFFFBF8F1),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF0EBDF),
    onBackground = Color(0xFF1C1A15),
    onSurface = Color(0xFF1C1A15),
    onSurfaceVariant = Color(0xFF6E6757),
    outline = Color(0xFFD9CFB6),
)

@Composable
fun DurusTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}

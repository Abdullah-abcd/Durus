package com.durus.app.ui2.design

import android.app.Activity
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** « Encre et ambre » (docs/refonte/EXPERIENCE.md §9). The names are the roles, the values those of maquette/app.css. */
@Immutable
data class DurusColors(
    val background: Color,
    /** Cards, tab bar. */
    val surface: Color,
    /** Discreet buttons, tags, on [background] or [surface]. */
    val surface2: Color,
    val text: Color,
    val text2: Color,
    val line: Color,
    /** The one full button of a screen. */
    val brand: Color,
    val onBrand: Color,
    /** Today, and only today; and what is chosen. Never for text: see [amberText]. */
    val amber: Color,
    val onAmber: Color,
    val amberText: Color,
    val success: Color,
    val onSuccess: Color,
    val alert: Color,
    /** The block of a calligraphic name, the cover of a book. */
    val seal: Color,
    val onSeal: Color,
    val isDark: Boolean,
)

val LightInk = DurusColors(
    background = Color(0xFFF1F4F2), surface = Color(0xFFFFFFFF), surface2 = Color(0xFFE4EAE7),
    text = Color(0xFF0E1F1E), text2 = Color(0xFF4D605D), line = Color(0xFFD3DCD8),
    brand = Color(0xFF0F4B47), onBrand = Color(0xFFFFFFFF),
    amber = Color(0xFFE39A2D), onAmber = Color(0xFF1A1203), amberText = Color(0xFF8A5A0A),
    success = Color(0xFF1F7A4D), onSuccess = Color.White, alert = Color(0xFFB3402A),
    seal = Color(0xFF0F4B47), onSeal = Color.White, isDark = false,
)

val DarkInk = DurusColors(
    background = Color(0xFF0A1415), surface = Color(0xFF122021), surface2 = Color(0xFF1A2C2D),
    text = Color(0xFFE8EFEC), text2 = Color(0xFF9FB2AE), line = Color(0xFF263A3B),
    brand = Color(0xFFF0B04A), onBrand = Color(0xFF1A1203),
    amber = Color(0xFFF0B04A), onAmber = Color(0xFF1A1203), amberText = Color(0xFFF0B04A),
    success = Color(0xFF5CC48D), onSuccess = Color(0xFF0A1415), alert = Color(0xFFF0876F),
    seal = Color(0xFF12403D), onSeal = Color(0xFFF3EBDD), isDark = true,
)

/** On a picture, whatever the theme. */
object OnPicture {
    val veil = Color(0xC7060E0E)
    val text = Color.White
    /** Behind a picture that is not there yet. */
    val empty = Color(0xFF0D1A1A)
}

/** Grid of 4 dp. */
object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    /** The margin of a screen. */
    val screen = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    /** The smallest thing a finger must hit. */
    val touch = 48.dp
}

object Radius {
    val card = RoundedCornerShape(20.dp)
    val tile = RoundedCornerShape(16.dp)
    val button = RoundedCornerShape(14.dp)
    val badge = RoundedCornerShape(8.dp)
    val pill = RoundedCornerShape(percent = 50)
    val sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
}

/** Large text (docs/refonte/EXPERIENCE-2.md §0): LARGE from 130 %, HUGE (rows become columns) from 170 %. */
enum class TextSize { NORMAL, LARGE, HUGE;
    val isLarge get() = this != NORMAL
    val isHuge get() = this == HUGE
}

private val LocalColors = staticCompositionLocalOf { LightInk }
private val LocalTextSize = staticCompositionLocalOf { TextSize.NORMAL }
private val LocalReducedMotion = staticCompositionLocalOf { false }

object Durus {
    val colors: DurusColors @Composable @ReadOnlyComposable get() = LocalColors.current
    val textSize: TextSize @Composable @ReadOnlyComposable get() = LocalTextSize.current
    /** « Réduire les animations » of the phone: nothing moves by itself, no slide. */
    val reducedMotion: Boolean @Composable @ReadOnlyComposable get() = LocalReducedMotion.current
}

/** What Material's own parts (sheet, switch, field) use. */
private fun material(c: DurusColors): ColorScheme = (if (c.isDark) darkColorScheme() else lightColorScheme()).copy(
    primary = c.brand, onPrimary = c.onBrand, primaryContainer = c.seal, onPrimaryContainer = c.onSeal,
    secondary = c.text2, onSecondary = c.background, secondaryContainer = c.surface2, onSecondaryContainer = c.text,
    tertiary = c.amber, onTertiary = c.onAmber, background = c.background, onBackground = c.text,
    surface = c.background, onSurface = c.text, surfaceVariant = c.surface2, onSurfaceVariant = c.text2,
    surfaceContainerLowest = c.surface, surfaceContainerLow = c.background, surfaceContainer = c.surface,
    surfaceContainerHigh = c.surface, surfaceContainerHighest = c.surface2, surfaceTint = Color.Transparent,
    outline = c.line, outlineVariant = c.line, error = c.alert, onError = c.background, inverseSurface = c.text, inverseOnSurface = c.background,
)

/** The theme of every new screen. Never the colours of the phone: the identity stays the same. */
@Composable
fun InkTheme(dark: Boolean = isSystemInDarkTheme(), reducedMotion: Boolean = animationsOff(), content: @Composable () -> Unit) {
    val colors = if (dark) DarkInk else LightInk
    val size = LocalDensity.current.fontScale.let { if (it >= 1.7f) TextSize.HUGE else if (it >= 1.3f) TextSize.LARGE else TextSize.NORMAL }
    MaterialTheme(
        colorScheme = remember(colors) { material(colors) },
        typography = InkTypography,
        shapes = Shapes(small = Radius.badge, medium = Radius.button, large = Radius.card, extraLarge = Radius.sheet),
    ) {
        CompositionLocalProvider(
            LocalColors provides colors, LocalTextSize provides size, LocalReducedMotion provides reducedMotion,
            LocalContentColor provides colors.text, LocalTextStyle provides Type.body, content = content,
        )
    }
}

private val InkTypography = Typography(
    headlineLarge = Type.screenTitle, headlineMedium = Type.screenTitle, titleLarge = Type.title, titleMedium = Type.section,
    bodyLarge = Type.body, bodyMedium = Type.small, bodySmall = Type.tiny, labelLarge = Type.button, labelMedium = Type.chip, labelSmall = Type.tiny,
)

/** Android puts this at 0 for « Supprimer les animations » ; Compose then ends its own animations at once. */
@Composable
fun animationsOff(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** Dark icons of the system bars on a light screen, light ones on a dark screen (and over the player). As before when it goes. */
@Composable
fun SystemBarIcons(darkIcons: Boolean, darkNavigation: Boolean = darkIcons) {
    val view = LocalView.current
    val window = (view.context as? Activity)?.window ?: return
    DisposableEffect(darkIcons, darkNavigation) {
        val bars = WindowCompat.getInsetsController(window, view)
        val before = bars.isAppearanceLightStatusBars to bars.isAppearanceLightNavigationBars
        bars.isAppearanceLightStatusBars = darkIcons
        bars.isAppearanceLightNavigationBars = darkNavigation
        onDispose { bars.isAppearanceLightStatusBars = before.first; bars.isAppearanceLightNavigationBars = before.second }
    }
}

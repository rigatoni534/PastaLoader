package com.rigatoni534.pastaloader.modern

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec

/**
 * The same Material 3 Expressive theme as Pastaboard: Material You wallpaper colors, or a picked
 * seed color (generated with the 2025 color spec and the Expressive palette), plus springy motion.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PastaLoaderTheme(prefs: Prefs, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = when (prefs.mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val scheme: ColorScheme = remember(dark, prefs.dynamic, prefs.seed, prefs.amoled) {
        val base = if (prefs.dynamic) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            dynamicColorScheme(
                seedColor = Color(SeedColors[prefs.seed]),
                isDark = dark,
                style = PaletteStyle.Expressive,
                specVersion = ColorSpec.SpecVersion.SPEC_2025,
            )
        }
        if (prefs.amoled && dark) base.pureBlack() else base
    }
    MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MotionScheme.expressive(), content = content)
}

private fun ColorScheme.pureBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0B0B0B),
    surfaceContainer = Color(0xFF0B0B0B),
    surfaceContainerHigh = Color(0xFF161616),
    surfaceContainerHighest = Color(0xFF202020),
)

/** A highlighted card's colors (same idea as Pastaboard's accent card): tinted in dark themes so it doesn't glare. */
val ColorScheme.accentCard: Color
    get() = if (surface.luminance() < 0.5f) androidx.compose.ui.graphics.lerp(surfaceContainerHigh, tertiary, 0.14f) else tertiaryContainer

val ColorScheme.onAccentCard: Color
    get() = if (surface.luminance() < 0.5f) onSurface else onTertiaryContainer

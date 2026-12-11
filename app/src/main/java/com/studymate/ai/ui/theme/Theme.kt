package com.studymate.ai.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.studymate.ai.model.AccentPalette

private val LightColors = lightColorScheme(
    primary = Indigo500,
    onPrimary = SurfaceLight,
    primaryContainer = Indigo50,
    onPrimaryContainer = Indigo900,
    inversePrimary = Indigo200,
    secondary = Teal500,
    onSecondary = SurfaceLight,
    secondaryContainer = Teal50,
    onSecondaryContainer = Color(0xFF0F3D3A),
    tertiary = Amber500,
    onTertiary = Ink900,
    tertiaryContainer = Amber50,
    onTertiaryContainer = Color(0xFF5C3D00),
    background = BackgroundLight,
    onBackground = Ink900,
    surface = SurfaceLight,
    onSurface = Ink900,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = Ink700,
    surfaceContainer = Color(0xFFF2F4FC),
    surfaceContainerHigh = SurfaceVariantLight,
    surfaceContainerHighest = Ink200,
    outline = Color(0xFFB8C0D4),
    outlineVariant = Ink200,
    error = Rose500,
    onError = SurfaceLight,
    errorContainer = Rose50,
    onErrorContainer = Color(0xFF8A1030),
)

private val DarkColors = darkColorScheme(
    primary = Indigo400,
    onPrimary = Color(0xFF1A1650),
    primaryContainer = Color(0xFF2B2A66),
    onPrimaryContainer = Indigo200,
    inversePrimary = Indigo500,
    secondary = Teal300,
    onSecondary = Color(0xFF00332F),
    secondaryContainer = Color(0xFF0B4A46),
    onSecondaryContainer = Teal50,
    tertiary = Amber300,
    onTertiary = Color(0xFF3A2A00),
    tertiaryContainer = Color(0xFF4A3600),
    onTertiaryContainer = Amber50,
    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainer = Color(0xFF11182B),
    surfaceContainerHigh = SurfaceVariantDark,
    surfaceContainerHighest = Color(0xFF273353),
    outline = Color(0xFF7C89A8),
    outlineVariant = Color(0xFF33405E),
    error = Rose300,
    onError = Color(0xFF4A0018),
    errorContainer = Color(0xFF6B1230),
    onErrorContainer = Rose50,
)

private val StudyMateShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/**
 * Applies the StudyMate Material 3 theme.
 *
 * Dynamic color is off by default so the StudyMate brand looks the same on
 * every device. Pass `dynamicColor = true` to follow the user's wallpaper.
 *
 * [accent] and [fontScale] come from Settings and re-theme the whole app: the
 * root NavHost reads them from DataStore, so changing either one repaints every
 * screen immediately, without restarting.
 */
@Composable
fun StudyMateTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    accent: AccentPalette = AccentPalette.INDIGO,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColors
        else -> LightColors
    }
    val colorScheme = baseScheme.withAccent(accent = accent, dark = darkTheme)

    // Swapping only the font scale keeps the device density untouched, so dp
    // sizes stay the same while every sp value grows or shrinks.
    val density = LocalDensity.current
    val scaledDensity = remember(density, fontScale) {
        Density(density = density.density, fontScale = fontScale)
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StudyMateTypography,
            shapes = StudyMateShapes,
            content = content,
        )
    }
}

/** Replaces the brand roles of [ColorScheme] with the chosen accent. */
private fun ColorScheme.withAccent(accent: AccentPalette, dark: Boolean): ColorScheme {
    val colors = accentColors(accent)
    return if (dark) {
        copy(
            primary = colors.darkPrimary,
            onPrimary = colors.darkOnPrimary,
            primaryContainer = colors.darkPrimaryContainer,
            onPrimaryContainer = colors.darkOnPrimaryContainer,
            inversePrimary = colors.lightPrimary,
        )
    } else {
        copy(
            primary = colors.lightPrimary,
            onPrimary = colors.lightOnPrimary,
            primaryContainer = colors.lightPrimaryContainer,
            onPrimaryContainer = colors.lightOnPrimaryContainer,
            inversePrimary = colors.darkPrimary,
        )
    }
}

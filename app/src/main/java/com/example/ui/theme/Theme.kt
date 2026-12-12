package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class DoseyAccessibilityConfig(
    val largeTextMode: Boolean = false,
    val highContrastMode: Boolean = false,
    val darkMode: Boolean = false
)

val LocalDoseyAccessibility = staticCompositionLocalOf { DoseyAccessibilityConfig() }

private val DoseyLightColorScheme = lightColorScheme(
    primary = DoseyGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = DoseyGreenContainer,
    onPrimaryContainer = DoseyOnGreenContainer,
    secondary = DoseyTealSecondary,
    onSecondary = Color.White,
    secondaryContainer = DoseyTealContainer,
    onSecondaryContainer = DoseyOnTealContainer,
    tertiary = DoseyAmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = DoseyAmberContainer,
    onTertiaryContainer = DoseyOnAmberContainer,
    background = DoseyBackground,
    onBackground = DoseyInk,
    surface = DoseySurface,
    onSurface = DoseyInk,
    surfaceVariant = DoseySurfaceVariant,
    onSurfaceVariant = DoseyInkMuted,
    surfaceDim = Color(0xFFEAF2EC),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6FAF7),
    surfaceContainer = Color(0xFFEFF5F0),
    surfaceContainerHigh = Color(0xFFE8F1EB),
    surfaceContainerHighest = Color(0xFFE1ECE5),
    outline = DoseyOutline,
    outlineVariant = Color(0xFFE0ECE4),
    error = DoseyError,
    onError = Color.White,
    errorContainer = DoseyErrorContainer,
    onErrorContainer = DoseyOnErrorContainer
)

private val DoseyHighContrastColorScheme = lightColorScheme(
    primary = HighContrastPrimary,
    onPrimary = Color.White,
    primaryContainer = HighContrastPrimaryContainer,
    onPrimaryContainer = HighContrastInk,
    secondary = HighContrastSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC2E8EE),
    onSecondaryContainer = HighContrastInk,
    tertiary = HighContrastTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE0A3),
    onTertiaryContainer = HighContrastInk,
    background = HighContrastBackground,
    onBackground = HighContrastInk,
    surface = HighContrastSurface,
    onSurface = HighContrastInk,
    surfaceVariant = HighContrastSurfaceVariant,
    onSurfaceVariant = HighContrastInk,
    surfaceDim = Color(0xFFEDF2EE),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FBF9),
    surfaceContainer = Color(0xFFF1F5F2),
    surfaceContainerHigh = Color(0xFFE9F0EC),
    surfaceContainerHighest = Color(0xFFE1EAE4),
    outline = HighContrastOutline,
    outlineVariant = HighContrastOutline,
    error = HighContrastError,
    onError = Color.White,
    errorContainer = Color(0xFFFFD4D4),
    onErrorContainer = HighContrastInk
)

private val DoseyDarkColorScheme = darkColorScheme(
    primary = DoseyDarkGreenPrimary,
    onPrimary = DoseyDarkOnPrimary,
    primaryContainer = DoseyDarkGreenContainer,
    onPrimaryContainer = DoseyDarkOnGreenContainer,
    secondary = DoseyDarkTealSecondary,
    onSecondary = DoseyDarkOnSecondary,
    secondaryContainer = DoseyDarkTealContainer,
    onSecondaryContainer = DoseyDarkOnTealContainer,
    tertiary = DoseyDarkAmberTertiary,
    onTertiary = DoseyDarkOnTertiary,
    tertiaryContainer = DoseyDarkAmberContainer,
    onTertiaryContainer = DoseyDarkOnAmberContainer,
    background = DoseyDarkBackground,
    onBackground = DoseyDarkInk,
    surface = DoseyDarkSurface,
    onSurface = DoseyDarkInk,
    surfaceVariant = DoseyDarkSurfaceVariant,
    onSurfaceVariant = DoseyDarkInkMuted,
    surfaceDim = Color(0xFF0A110D),
    surfaceBright = Color(0xFF283B30),
    surfaceContainerLowest = Color(0xFF09100C),
    surfaceContainerLow = Color(0xFF131D17),
    surfaceContainer = Color(0xFF18251D),
    surfaceContainerHigh = Color(0xFF203027),
    surfaceContainerHighest = Color(0xFF293C31),
    outline = DoseyDarkOutline,
    outlineVariant = Color(0xFF2B4034),
    error = DoseyDarkError,
    onError = DoseyDarkOnError,
    errorContainer = DoseyDarkErrorContainer,
    onErrorContainer = DoseyDarkOnErrorContainer
)

private val DoseyHighContrastDarkColorScheme = darkColorScheme(
    primary = HighContrastDarkPrimary,
    onPrimary = Color.Black,
    primaryContainer = HighContrastDarkPrimaryContainer,
    onPrimaryContainer = HighContrastDarkInk,
    secondary = HighContrastDarkSecondary,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF0C4852),
    onSecondaryContainer = HighContrastDarkInk,
    tertiary = HighContrastDarkTertiary,
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF563400),
    onTertiaryContainer = HighContrastDarkInk,
    background = HighContrastDarkBackground,
    onBackground = HighContrastDarkInk,
    surface = HighContrastDarkSurface,
    onSurface = HighContrastDarkInk,
    surfaceVariant = HighContrastDarkSurfaceVariant,
    onSurfaceVariant = HighContrastDarkInk,
    surfaceDim = Color(0xFF000000),
    surfaceBright = Color(0xFF1E2D24),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF090E0B),
    surfaceContainer = Color(0xFF101813),
    surfaceContainerHigh = Color(0xFF17231C),
    surfaceContainerHighest = Color(0xFF203026),
    outline = HighContrastDarkOutline,
    outlineVariant = HighContrastDarkOutline,
    error = HighContrastDarkError,
    onError = Color.Black,
    errorContainer = Color(0xFF6B1313),
    onErrorContainer = HighContrastDarkInk
)

private val DoseyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DoseyTheme(
    largeTextMode: Boolean = false,
    highContrastMode: Boolean = false,
    darkMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        darkMode && highContrastMode -> DoseyHighContrastDarkColorScheme
        darkMode -> DoseyDarkColorScheme
        highContrastMode -> DoseyHighContrastColorScheme
        else -> DoseyLightColorScheme
    }
    val typography = createDoseyTypography(largeTextMode = largeTextMode)
    val accessibility = DoseyAccessibilityConfig(
        largeTextMode = largeTextMode,
        highContrastMode = highContrastMode,
        darkMode = darkMode
    )

    CompositionLocalProvider(LocalDoseyAccessibility provides accessibility) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = DoseyShapes,
            content = content
        )
    }
}

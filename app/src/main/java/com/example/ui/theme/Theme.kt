package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class DoseyAccessibilityConfig(
    val largeTextMode: Boolean = false,
    val highContrastMode: Boolean = false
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
    outline = HighContrastOutline,
    outlineVariant = HighContrastOutline,
    error = HighContrastError,
    onError = Color.White,
    errorContainer = Color(0xFFFFD4D4),
    onErrorContainer = HighContrastInk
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
    content: @Composable () -> Unit
) {
    val colorScheme = if (highContrastMode) DoseyHighContrastColorScheme else DoseyLightColorScheme
    val typography = createDoseyTypography(largeTextMode = largeTextMode)
    val accessibility = DoseyAccessibilityConfig(
        largeTextMode = largeTextMode,
        highContrastMode = highContrastMode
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

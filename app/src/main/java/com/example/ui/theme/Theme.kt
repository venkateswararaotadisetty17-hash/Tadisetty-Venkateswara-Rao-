package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val DayGridLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    background = LightCanvas,
    onBackground = LightInk,
    surface = LightSheet,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightMutedInk,
    outline = LightGridBorder,
    outlineVariant = LightGridBorder,
    error = LightError,
    onError = LightOnPrimary
)

private val DayGridDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSheet,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedInk,
    outline = DarkGridBorder,
    outlineVariant = DarkGridBorder,
    error = DarkError,
    onError = DarkOnPrimary
)

private val DayGridShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp)
)

@Composable
fun DayGridTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DayGridDarkColorScheme else DayGridLightColorScheme
    val extendedColors = if (darkTheme) DarkDayGridExtendedColors else LightDayGridExtendedColors

    CompositionLocalProvider(LocalDayGridColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DayGridTypography,
            shapes = DayGridShapes,
            content = content
        )
    }
}

package com.example.myapplication.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SimonDarkColorScheme = darkColorScheme(
    primary = GlowTeal,
    onPrimary = TealOnPrimary,
    primaryContainer = TealPrimaryContainer,
    onPrimaryContainer = TealOnPrimaryContainer,
    secondary = TealSecondary,
    onSecondary = Color.White,
    secondaryContainer = TealSecondaryContainer,
    onSecondaryContainer = Color.White,
    tertiary = TealTertiary,
    onTertiary = Color.White,
    background = Night,
    onBackground = Fog,
    surface = NightElevated,
    onSurface = Fog,
    surfaceVariant = TealSurfaceVariant,
    onSurfaceVariant = FogMuted,
    outline = TealOutline,
    error = ErrorRed,
    onError = Color.White,
    inverseSurface = Fog,
    inverseOnSurface = Night
)

@Composable
fun SimonTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SimonDarkColorScheme,
        typography = SimonTypography,
        shapes = SimonShapes,
        content = content
    )
}

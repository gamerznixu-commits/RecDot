package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NothingDarkColorScheme = darkColorScheme(
    primary = NothingWhite,
    onPrimary = NothingBlack,
    primaryContainer = NothingSurfaceHigh,
    onPrimaryContainer = NothingWhite,
    secondary = NothingOffWhite,
    onSecondary = NothingBlack,
    secondaryContainer = NothingSurfaceHigh,
    onSecondaryContainer = NothingOffWhite,
    tertiary = NothingRed,
    onTertiary = NothingWhite,
    tertiaryContainer = NothingRedContainer,
    onTertiaryContainer = NothingRed,
    background = NothingBlack,
    onBackground = NothingWhite,
    surface = NothingBlack,
    onSurface = NothingWhite,
    surfaceVariant = NothingSurface,
    onSurfaceVariant = NothingMuted,
    outline = NothingHairline,
    outlineVariant = NothingHairlineBright,
    error = NothingRed,
    onError = NothingWhite
)

private val NothingShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RecDotTheme(
    content: @Composable () -> Unit
) {
    // Nothing OS RecDot 3a deliberately uses pure OLED #000000 dark mode
    MaterialTheme(
        colorScheme = NothingDarkColorScheme,
        typography = RecDotTypography,
        shapes = NothingShapes,
        content = content
    )
}

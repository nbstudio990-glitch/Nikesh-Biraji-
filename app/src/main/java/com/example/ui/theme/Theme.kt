package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = BazaarRoyalPurple,
    onPrimary = BazaarOnPurple,
    primaryContainer = BazaarLavenderContainer,
    onPrimaryContainer = BazaarOnLavenderContainer,
    secondary = BazaarMagenta,
    onSecondary = BazaarOnMagenta,
    secondaryContainer = BazaarPinkContainer,
    onSecondaryContainer = BazaarOnPinkContainer,
    tertiary = BazaarRatingGreen,
    onTertiary = BazaarOnRatingGreen,
    tertiaryContainer = BazaarUpiMintBg,
    onTertiaryContainer = BazaarOnUpiMint,
    background = BazaarLavenderBg,
    onBackground = BazaarPlumInk,
    surface = BazaarCardWhite,
    onSurface = BazaarPlumInk,
    surfaceVariant = BazaarSurfaceVariant,
    onSurfaceVariant = BazaarMutedPlum,
    surfaceContainerLow = BazaarCardWhite,
    surfaceContainer = BazaarSurfaceVariant,
    surfaceContainerHigh = BazaarSurfaceHigh,
    outline = BazaarLavenderOutline,
    outlineVariant = BazaarOutlineVariant,
    error = BazaarError,
    errorContainer = BazaarErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = BazaarDarkPurple,
    onPrimary = BazaarDarkOnPurple,
    primaryContainer = BazaarDarkPurpleContainer,
    onPrimaryContainer = BazaarDarkOnPurpleContainer,
    secondary = BazaarDarkMagenta,
    onSecondary = BazaarDarkPinkContainer,
    secondaryContainer = BazaarDarkPinkContainer,
    onSecondaryContainer = BazaarDarkOnPinkContainer,
    tertiary = BazaarDarkGreen,
    onTertiary = BazaarDarkGreenContainer,
    tertiaryContainer = BazaarDarkGreenContainer,
    onTertiaryContainer = BazaarDarkOnGreenContainer,
    background = BazaarDarkBg,
    onBackground = BazaarDarkText,
    surface = BazaarDarkSurface,
    onSurface = BazaarDarkText,
    surfaceVariant = BazaarDarkSurfaceVariant,
    onSurfaceVariant = BazaarDarkMuted,
    surfaceContainerLow = BazaarDarkSurface,
    surfaceContainer = BazaarDarkSurfaceVariant,
    surfaceContainerHigh = BazaarDarkSurfaceHigh,
    outline = BazaarDarkOutline,
    outlineVariant = BazaarDarkSurfaceHigh
)

private val BazaarShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BazaarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BazaarTypography,
        shapes = BazaarShapes,
        content = content
    )
}

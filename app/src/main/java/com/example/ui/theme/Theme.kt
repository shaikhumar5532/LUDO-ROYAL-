package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LudoRoyaleDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = RoyalNavyVoid,
    primaryContainer = GoldDeep,
    onPrimaryContainer = GoldBright,
    secondary = NeonPurple,
    onSecondary = TextPrimary,
    secondaryContainer = RoyalNavyElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = NeonCyan,
    onTertiary = RoyalNavyVoid,
    background = RoyalNavyVoid,
    onBackground = TextPrimary,
    surface = RoyalNavyDeep,
    onSurface = TextPrimary,
    surfaceVariant = RoyalNavySurface,
    onSurfaceVariant = TextSecondary,
    outline = NeonBlue.copy(alpha = 0.45f),
    error = CrimsonAlert,
    onError = TextPrimary
)

val LudoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LudoRoyaleTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LudoRoyaleDarkColorScheme,
        typography = LudoTypography,
        shapes = LudoShapes,
        content = content
    )
}

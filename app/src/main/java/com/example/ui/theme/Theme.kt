package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ApexDarkScheme = darkColorScheme(
    primary = RacingOrange,
    onPrimary = TextPrimary,
    primaryContainer = RacingOrangeDark,
    onPrimaryContainer = TextPrimary,
    secondary = NitroCyan,
    onSecondary = MidnightBg,
    tertiary = TrophyGold,
    onTertiary = MidnightBg,
    background = MidnightBg,
    onBackground = TextPrimary,
    surface = CockpitSurface,
    onSurface = TextPrimary,
    surfaceVariant = CockpitSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    error = BrakeRed,
    onError = TextPrimary,
    outline = CockpitBorder
)

private val ApexShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun Apex3DTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ApexDarkScheme,
        typography = ApexTypography,
        shapes = ApexShapes,
        content = content
    )
}

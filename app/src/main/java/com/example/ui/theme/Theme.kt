package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SKColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = DeepSpaceBlack,
    primaryContainer = PlasmaBlue,
    onPrimaryContainer = SoftWhite,
    secondary = NeonViolet,
    onSecondary = SoftWhite,
    secondaryContainer = ElevatedNavy,
    onSecondaryContainer = SoftWhite,
    tertiary = PremiumGold,
    onTertiary = DeepSpaceBlack,
    background = DeepSpaceBlack,
    onBackground = SoftWhite,
    surface = MidnightNavy,
    onSurface = SoftWhite,
    surfaceVariant = ElevatedNavy,
    onSurfaceVariant = MutedSlate,
    outline = SubtleBorder,
    error = ErrorRed,
    onError = SoftWhite
)

private val SKShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SKTournamentsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SKColorScheme,
        typography = SKTypography,
        shapes = SKShapes,
        content = content
    )
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AlapAiDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = TextPrimary,
    primaryContainer = IndigoPulse,
    onPrimaryContainer = TextPrimary,
    secondary = NeonCyan,
    onSecondary = MidnightNavy,
    secondaryContainer = NavyElevated,
    onSecondaryContainer = NeonCyan,
    tertiary = SoftMagenta,
    onTertiary = MidnightNavy,
    background = MidnightNavy,
    onBackground = TextPrimary,
    surface = DeepNavy,
    onSurface = TextPrimary,
    surfaceVariant = NavySurface,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    outlineVariant = GlassBorderStrong,
    error = CoralRed,
    onError = TextPrimary
)

val AlapAiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AlapAiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AlapAiDarkColorScheme,
        typography = Typography,
        shapes = AlapAiShapes,
        content = content
    )
}

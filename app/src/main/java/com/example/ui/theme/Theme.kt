package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AppleLightColorScheme = lightColorScheme(
    primary = AppleSystemBlue,
    onPrimary = Color.White,
    primaryContainer = AppleSystemBlueSoft,
    onPrimaryContainer = Color(0xFF004999),
    secondary = AppleSystemTeal,
    onSecondary = Color.White,
    secondaryContainer = AppleSystemTealSoft,
    onSecondaryContainer = Color(0xFF155246),
    tertiary = AqiModerateColor,
    onTertiary = Color.White,
    background = AppleSystemGroupedBg,
    onBackground = AppleLabelPrimary,
    surface = ApplePureWhite,
    onSurface = AppleLabelPrimary,
    surfaceVariant = AppleSubtleFill,
    onSurfaceVariant = AppleLabelSecondary,
    surfaceContainerLowest = ApplePureWhite,
    surfaceContainerLow = ApplePureWhite,
    surfaceContainer = ApplePureWhite,
    surfaceContainerHigh = AppleSecondaryFill,
    surfaceContainerHighest = AppleSubtleFill,
    outline = AppleGrabHandle,
    outlineVariant = AppleHairlineDivider,
    error = AqiUnhealthyColor,
    onError = Color.White
)

private val AirPulseDarkColorScheme = darkColorScheme(
    primary = DarkAccentBlue,
    onPrimary = Color(0xFF0D1117),
    primaryContainer = DarkAccentBlueSoft,
    onPrimaryContainer = Color(0xFFD6E6FF),
    secondary = Color(0xFF8E8E93),
    onSecondary = Color(0xFF161618),
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = DarkLabelPrimary,
    tertiary = AqiModerateColor,
    onTertiary = Color(0xFF161618),
    background = DarkCanvasBg,
    onBackground = DarkLabelPrimary,
    surface = DarkSurface,
    onSurface = DarkLabelPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkLabelSecondary,
    surfaceContainerLowest = DarkCanvasBg,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceElevated,
    surfaceContainerHighest = DarkSurfaceSubtle,
    outline = DarkGrabHandle,
    outlineVariant = DarkHairline,
    error = Color(0xFFE05D59),
    onError = Color(0xFF161618)
)

val AirPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AirPulseTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) AirPulseDarkColorScheme else AppleLightColorScheme,
        typography = AirPulseTypography,
        shapes = AirPulseShapes,
        content = content
    )
}

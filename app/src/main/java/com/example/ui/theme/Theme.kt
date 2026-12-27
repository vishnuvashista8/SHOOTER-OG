package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CameraShooterColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = ObsidianBlack,
    primaryContainer = BlueTeamSurface,
    onPrimaryContainer = ElectricBlue,
    secondary = CrimsonOrange,
    onSecondary = TextPrimary,
    secondaryContainer = RedTeamSurface,
    onSecondaryContainer = CrimsonOrange,
    tertiary = PlasmaGreen,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = VoidSurface,
    onSurface = TextPrimary,
    surfaceVariant = PanelDark,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = VoidSurface,
    surfaceContainer = PanelDark,
    surfaceContainerHigh = PanelElevated,
    outline = OutlineSubtle,
    outlineVariant = GlassBorder,
    error = ErrorRed,
    onError = TextPrimary
)

val CameraShooterShapes = Shapes(
    small = CutCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp, topEnd = 4.dp, bottomStart = 4.dp)
)

@Composable
fun CameraShooterTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CameraShooterColorScheme,
        typography = CameraShooterTypography,
        shapes = CameraShooterShapes,
        content = content
    )
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StillworkDarkColorScheme = darkColorScheme(
    primary = MutedSageTeal,
    onPrimary = OnSageTeal,
    primaryContainer = SageTealContainer,
    onPrimaryContainer = OnSageTealContainer,
    secondary = WarmSand,
    onSecondary = OnWarmSand,
    secondaryContainer = WarmSandContainer,
    onSecondaryContainer = OnWarmSandContainer,
    tertiary = MutedSageTeal,
    onTertiary = OnSageTeal,
    background = ObsidianBg,
    onBackground = SoftChalk,
    surface = SlateSurface,
    onSurface = SoftChalk,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = CoolAsh,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = CharcoalElevated,
    surfaceContainerHigh = CharcoalHigher,
    outline = HairlineSlate,
    outlineVariant = HairlineSlate,
    error = SoftTerracotta,
    onError = OnTerracotta,
    errorContainer = TerracottaContainer,
    onErrorContainer = OnTerracottaContainer
)

val StillworkShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun StillworkTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StillworkDarkColorScheme,
        typography = StillworkTypography,
        shapes = StillworkShapes,
        content = content
    )
}

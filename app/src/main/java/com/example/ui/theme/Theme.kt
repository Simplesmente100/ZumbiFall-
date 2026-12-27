package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AfterfallDarkScheme = darkColorScheme(
    primary = RustedAmber,
    onPrimary = ObsidianBg,
    primaryContainer = AmberDim,
    onPrimaryContainer = BoneWhite,
    secondary = OliveMoss,
    onSecondary = BoneWhite,
    secondaryContainer = AshSurfaceVariant,
    onSecondaryContainer = BoneWhite,
    tertiary = WaterTeal,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = BoneWhite,
    surface = CharcoalSurface,
    onSurface = BoneWhite,
    surfaceVariant = AshSurfaceVariant,
    onSurfaceVariant = AshMuted,
    outline = TrenchBorder,
    error = HealthCrimson,
    onError = BoneWhite,
)

private val AfterfallShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(12.dp),
)

@Composable
fun AfterfallTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AfterfallDarkScheme,
        typography = Typography,
        shapes = AfterfallShapes,
        content = content,
    )
}

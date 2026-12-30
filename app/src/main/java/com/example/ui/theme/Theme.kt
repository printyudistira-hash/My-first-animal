package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ToddlerLightColorScheme = lightColorScheme(
    primary = SunnyPrimary,
    onPrimary = Color.White,
    primaryContainer = SunnyContainer,
    onPrimaryContainer = InkPrimary,
    secondary = MeadowSecondary,
    onSecondary = Color.White,
    secondaryContainer = MeadowContainer,
    onSecondaryContainer = InkPrimary,
    tertiary = SkyTertiary,
    onTertiary = Color.White,
    tertiaryContainer = SkyContainer,
    onTertiaryContainer = InkPrimary,
    background = CreamBackground,
    onBackground = InkPrimary,
    surface = SoftSurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    error = StatusIncompleteFg,
    onError = Color.White,
    errorContainer = StatusIncompleteBg,
    onErrorContainer = StatusIncompleteFg,
    outline = Color(0xFFE7DCC8)
)

val ToddlerShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(38.dp)
)

@Composable
fun MyFirstAnimalsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ToddlerLightColorScheme,
        typography = AppTypography,
        shapes = ToddlerShapes,
        content = content
    )
}

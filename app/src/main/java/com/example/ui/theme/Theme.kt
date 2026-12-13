package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val StagePassDarkColorScheme = darkColorScheme(
    primary = CoralPrimary,
    onPrimary = Color.White,
    primaryContainer = CoralContainer,
    onPrimaryContainer = CoralOnContainer,
    secondary = AmberSecondary,
    onSecondary = AmberOnSecondary,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberOnContainer,
    tertiary = TealTertiary,
    onTertiary = Color(0xFF002117),
    tertiaryContainer = TealContainer,
    onTertiaryContainer = TealOnContainer,
    background = ObsidianBg,
    onBackground = DarkOnSurface,
    surface = ObsidianSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = DarkOnSurfaceMuted,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = DarkOutline,
    error = ErrorCrimson,
    onError = Color.White
)

private val StagePassLightColorScheme = lightColorScheme(
    primary = CoralPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5DF),
    onPrimaryContainer = Color(0xFF5C1504),
    secondary = Color(0xFFC47A00),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEBC8),
    onSecondaryContainer = Color(0xFF3E2400),
    tertiary = Color(0xFF007F65),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCFF7EC),
    onTertiaryContainer = Color(0xFF00281F),
    background = LightBg,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    surfaceContainerLow = LightSurface,
    surfaceContainer = Color(0xFFF5F2EC),
    surfaceContainerHigh = LightSurfaceVariant,
    outline = LightOutline,
    error = Color(0xFFD62849),
    onError = Color.White
)

val StagePassShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun StagePassTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StagePassDarkColorScheme else StagePassLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StagePassTypography,
        shapes = StagePassShapes,
        content = content
    )
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CodeLensDarkColorScheme = darkColorScheme(
    primary = LensCyan,
    onPrimary = OnCyanDark,
    primaryContainer = LensCyanContainer,
    onPrimaryContainer = LensCyan,
    secondary = LensSky,
    onSecondary = OnCyanDark,
    secondaryContainer = LensSkyContainer,
    onSecondaryContainer = LensSky,
    tertiary = SignalEmerald,
    onTertiary = OnCyanDark,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder,
    error = SignalCoral,
    onError = ObsidianBg,
    errorContainer = SignalCoralContainer,
    onErrorContainer = SignalCoral
)

private val CodeLensLightColorScheme = lightColorScheme(
    primary = LightCyanPrimary,
    onPrimary = LightSurface,
    primaryContainer = LightCyanContainer,
    onPrimaryContainer = LightCyanPrimary,
    secondary = LightSkySecondary,
    onSecondary = LightSurface,
    secondaryContainer = LightSkyContainer,
    onSecondaryContainer = LightSkySecondary,
    tertiary = SignalEmerald,
    onTertiary = LightSurface,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceHigh,
    surfaceContainerHigh = LightSurfaceHighest,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = SignalCoral,
    onError = LightSurface,
    errorContainer = LightCoralContainer,
    onErrorContainer = LightCoralOnContainer
)

val CodeLensShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun CodeLensTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CodeLensDarkColorScheme else CodeLensLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CodeLensTypography,
        shapes = CodeLensShapes,
        content = content
    )
}

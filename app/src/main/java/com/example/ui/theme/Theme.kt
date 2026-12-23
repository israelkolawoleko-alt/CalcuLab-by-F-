// Copyright (c) Fʟɪɴᴛㅤ⊘. All rights reserved.
package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = SignalOrangeDark,
    onPrimary = OnSignalOrangeDark,
    primaryContainer = SignalOrangeContainerDark,
    onPrimaryContainer = OnSignalOrangeContainerDark,
    secondary = SlateTealDark,
    onSecondary = OnSlateTealDark,
    secondaryContainer = SlateTealContainerDark,
    onSecondaryContainer = OnSlateTealContainerDark,
    tertiary = MineralAmberDark,
    tertiaryContainer = MineralAmberContainerDark,
    onTertiaryContainer = OnMineralAmberContainerDark,
    background = CanvasDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = SurfaceContainerHighDark,
    onSurfaceVariant = InkVariantDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
)

private val LightColorScheme = lightColorScheme(
    primary = SignalOrangeLight,
    onPrimary = OnSignalOrangeLight,
    primaryContainer = SignalOrangeContainerLight,
    onPrimaryContainer = OnSignalOrangeContainerLight,
    secondary = SlateTealLight,
    onSecondary = OnSlateTealLight,
    secondaryContainer = SlateTealContainerLight,
    onSecondaryContainer = OnSlateTealContainerLight,
    tertiary = MineralAmberLight,
    tertiaryContainer = MineralAmberContainerLight,
    onTertiaryContainer = OnMineralAmberContainerLight,
    background = CanvasLight,
    onBackground = InkLight,
    surface = SurfaceLight,
    onSurface = InkLight,
    surfaceVariant = SurfaceContainerHighLight,
    onSurfaceVariant = InkVariantLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CalcuLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}

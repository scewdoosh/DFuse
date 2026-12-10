package com.dfuse.app.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = MonoWhite,
    onPrimary = MonoBlack,
    primaryContainer = MonoSurfaceElevatedDark,
    onPrimaryContainer = MonoWhite,
    secondary = MonoMutedLight,
    onSecondary = MonoBlack,
    secondaryContainer = MonoSurfaceContainerDark,
    onSecondaryContainer = MonoWhite,
    background = MonoBlack,
    onBackground = MonoWhite,
    surface = MonoSurfaceDark,
    onSurface = MonoWhite,
    surfaceVariant = MonoSurfaceElevatedDark,
    onSurfaceVariant = MonoMutedLight,
    surfaceContainerLow = MonoSurfaceContainerDark,
    surfaceContainer = MonoSurfaceElevatedDark,
    outline = MonoOutlineStrongDark,
    outlineVariant = MonoOutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = MonoInk,
    onPrimary = MonoSurfaceLight,
    primaryContainer = MonoSurfaceContainerLight,
    onPrimaryContainer = MonoInk,
    secondary = MonoMutedDark,
    onSecondary = MonoSurfaceLight,
    secondaryContainer = MonoSurfaceContainerLight,
    onSecondaryContainer = MonoInk,
    background = MonoPaper,
    onBackground = MonoInk,
    surface = MonoSurfaceLight,
    onSurface = MonoInk,
    surfaceVariant = MonoSurfaceContainerLight,
    onSurfaceVariant = MonoMutedDark,
    surfaceContainerLow = MonoSurfaceLight,
    surfaceContainer = MonoSurfaceContainerLight,
    outline = MonoMutedDark,
    outlineVariant = MonoOutlineLight
)

private val DFuseShapes = Shapes(
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(2.dp),
    large = RoundedCornerShape(4.dp)
)

@Composable
fun DFuseTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DFuseTypography,
        shapes = DFuseShapes,
        content = content
    )
}

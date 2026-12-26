package com.mebudget.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = LattePrimary,
    onPrimary = LatteOnPrimary,
    primaryContainer = LattePrimaryContainer,
    onPrimaryContainer = LatteOnPrimaryContainer,
    secondary = EspressoSecondary,
    onSecondary = EspressoOnSecondary,
    secondaryContainer = LatteSecondaryContainer,
    onSecondaryContainer = LatteOnSecondaryContainer,
    error = LatteError,
    onError = LatteOnError,
    errorContainer = LatteErrorContainer,
    onErrorContainer = LatteOnErrorContainer,
    background = LatteBackground,
    onBackground = LatteOnBackground,
    surface = LatteSurface,
    onSurface = LatteOnSurface,
    surfaceVariant = LatteSurfaceContainerLow,
    onSurfaceVariant = LatteOnSurfaceVariant,
    surfaceContainerLowest = LatteSurface,
    surfaceContainerLow = LatteSurfaceContainerLow,
    surfaceContainer = LatteSurfaceContainer,
    surfaceContainerHigh = LatteSurfaceContainerHigh,
    outline = LatteOutline,
    outlineVariant = LatteOutlineVariant
)

private val DarkColors = darkColorScheme(
    primary = DarkEspressoPrimary,
    onPrimary = DarkEspressoOnPrimary,
    primaryContainer = DarkEspressoPrimaryContainer,
    onPrimaryContainer = DarkEspressoOnPrimaryContainer,
    secondary = DarkEspressoSecondary,
    onSecondary = DarkEspressoOnSecondary,
    secondaryContainer = DarkEspressoSurfaceContainer,
    onSecondaryContainer = DarkEspressoOnSurface,
    error = DarkEspressoError,
    onError = DarkEspressoOnError,
    background = DarkEspressoBackground,
    onBackground = DarkEspressoOnSurface,
    surface = DarkEspressoSurface,
    onSurface = DarkEspressoOnSurface,
    surfaceVariant = DarkEspressoSurfaceContainerLow,
    onSurfaceVariant = DarkEspressoOnSurfaceVariant,
    surfaceContainerLowest = DarkEspressoBackground,
    surfaceContainerLow = DarkEspressoSurfaceContainerLow,
    surfaceContainer = DarkEspressoSurfaceContainer,
    surfaceContainerHigh = DarkEspressoSurfaceContainerHigh,
    outline = DarkEspressoOutline,
    outlineVariant = DarkEspressoOutlineVariant
)

@Composable
fun MeBudgetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MeBudgetTypography,
        shapes = MeBudgetShapes,
        content = content
    )
}

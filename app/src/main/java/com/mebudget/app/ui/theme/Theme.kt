package com.mebudget.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = MeBudgetPrimary,
    onPrimary = MeBudgetOnPrimary,
    secondary = MeBudgetSecondary,
    background = MeBudgetBackgroundLight
)

private val DarkColors = darkColorScheme(
    primary = MeBudgetSecondary,
    secondary = MeBudgetPrimary,
    background = MeBudgetBackgroundDark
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
        content = content
    )
}

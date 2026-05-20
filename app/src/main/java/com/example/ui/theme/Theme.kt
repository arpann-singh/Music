package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RetroColorScheme = darkColorScheme(
    primary = RetroPrimary,
    secondary = RetroSecondary,
    tertiary = RetroTertiary,
    background = RetroBackground,
    surface = RetroSurface,
    onPrimary = RetroBackground,
    onSecondary = RetroBackground,
    onTertiary = RetroTextPrimary,
    onBackground = RetroTextPrimary,
    onSurface = RetroTextPrimary
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RetroColorScheme,
        typography = Typography,
        content = content
    )
}

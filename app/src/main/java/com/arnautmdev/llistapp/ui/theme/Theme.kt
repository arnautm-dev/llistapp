package com.arnautmdev.llistapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = CreamSurface,
    primaryContainer = CreamSurfaceVariant,
    onPrimaryContainer = DarkText,
    secondary = TealSecondary,
    onSecondary = CreamSurface,
    background = CreamBackground,
    onBackground = DarkText,
    surface = CreamSurface,
    onSurface = DarkText,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = BorderOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaPrimaryDark,
    onPrimary = DarkBackground,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = LightText,
    secondary = TealSecondaryDark,
    onSecondary = DarkBackground,
    background = DarkBackground,
    onBackground = LightText,
    surface = DarkSurface,
    onSurface = LightText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = LightMutedText,
    outline = BorderOutlineDark
)

enum class AppThemeMode {
    LIGHT, DARK, SYSTEM
}

@Composable
fun LlistAppTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
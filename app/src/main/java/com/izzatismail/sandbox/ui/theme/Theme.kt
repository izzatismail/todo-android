package com.izzatismail.sandbox.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

internal val LightColors = lightColorScheme(
    primary = LightAccent,
    onPrimary = LightOnAccent,
    secondary = LightAccent,
    tertiary = LightAccent,
    background = LightBackground,
    onBackground = LightText,
    surface = LightBackground,
    onSurface = LightText,
    onSurfaceVariant = LightMuted,
    surfaceTint = LightAccent,
    outline = LightBorder
)

internal val DarkColors = darkColorScheme(
    primary = DarkAccent,
    onPrimary = DarkOnAccent,
    secondary = DarkAccent,
    tertiary = DarkAccent,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkBackground,
    onSurface = DarkText,
    onSurfaceVariant = DarkMuted,
    surfaceTint = DarkAccent,
    outline = DarkBorder
)

/** Fixed palette following the system setting; wallpaper colours are deliberately not used. */
@Composable
fun SandboxTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}

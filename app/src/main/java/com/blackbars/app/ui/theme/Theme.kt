package com.blackbars.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BlackBarsDarkScheme = darkColorScheme(
    primary = AccentWhite,
    onPrimary = AccentTextOnWhite,
    secondary = SurfaceVariantDark,
    onSecondary = TextPrimary,
    background = BackgroundDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondary,
    outline = OutlineDark,
    error = StatusErrorRed,
    onError = AccentWhite
)

@Composable
fun BlackBarsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BlackBarsDarkScheme,
        typography = BlackBarsTypography,
        content = content
    )
}

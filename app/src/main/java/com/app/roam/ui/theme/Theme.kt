package com.app.roam.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val RoamDarkColorScheme = darkColorScheme(
    primary = AccentTeal,
    onPrimary = ObsidianBase,
    primaryContainer = AmbientTeal,
    onPrimaryContainer = TextPrimary,
    secondary = AccentAmber,
    onSecondary = ObsidianBase,
    secondaryContainer = AmbientAmber,
    onSecondaryContainer = TextPrimary,
    tertiary = AccentSky,
    onTertiary = ObsidianBase,
    background = ObsidianBase,
    onBackground = TextPrimary,
    surface = ObsidianElevated,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurface,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderTop,
    outlineVariant = GlassBorderBottom,
    error = AccentDanger,
    onError = ObsidianBase
)

@Composable
fun RoamTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RoamDarkColorScheme,
        typography = RoamTypography,
        content = content
    )
}

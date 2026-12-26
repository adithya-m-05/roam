package com.app.roam.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.app.roam.data.settings.RoamSettings
import com.app.roam.data.settings.ThemeMode

@Immutable
data class RoamPalette(
    val isDark: Boolean,
    val canvas: Color,
    val elevated: Color,
    val surface: Color,
    val overlay: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassFillDark: Color,
    val dockFill: Color,
    val borderTint: Color,
    val divider: Color,
    val ambientCool: Color,
    val ambientSecondary: Color,
    val ambientWarm: Color,
    val primaryButtonBg: Color,
    val primaryButtonContent: Color,
    val accentSage: Color,
    val accentSand: Color,
    val danger: Color
)

val DarkRoamPalette = RoamPalette(
    isDark = true,
    canvas = Color(0xFF0A0B0D),
    elevated = Color(0xFF121418),
    surface = Color(0xFF181B20),
    overlay = Color(0xFF0C0D10),
    textPrimary = Color(0xFFF3EFE8),
    textSecondary = Color(0xA3F3EFE8),
    textTertiary = Color(0x61F3EFE8),
    glassFill = Color(0x12FFFFFF),
    glassFillStrong = Color(0x1FFFFFFF),
    glassFillDark = Color(0xCC0D0E12),
    dockFill = Color(0xEB0E1014),
    borderTint = Color.White,
    divider = Color(0x14FFFFFF),
    ambientCool = Color(0xFF152422),
    ambientSecondary = Color(0xFF151C26),
    ambientWarm = Color(0xFF261D14),
    primaryButtonBg = Color(0xFFF3EFE8),
    primaryButtonContent = Color(0xFF0A0B0D),
    accentSage = Color(0xFF83B5A8),
    accentSand = Color(0xFFD8A86E),
    danger = Color(0xFFD96E68)
)

// Warm archival paper-ivory light mode (editorial, never harsh blinding white)
val LightRoamPalette = RoamPalette(
    isDark = false,
    canvas = Color(0xFFF3EFE7),
    elevated = Color(0xFFEAE4D8),
    surface = Color(0xFFE2DBCD),
    overlay = Color(0xFFF8F5EF),
    textPrimary = Color(0xFF16171A),
    textSecondary = Color(0xA816171A),
    textTertiary = Color(0x6B16171A),
    glassFill = Color(0x8FFFFFFF),
    glassFillStrong = Color(0xC7FFFFFF),
    glassFillDark = Color(0xDCF8F5EF),
    dockFill = Color(0xEBF7F4EE),
    borderTint = Color(0xFF16171A),
    divider = Color(0x1A16171A),
    ambientCool = Color(0xFFD7E3DF),
    ambientSecondary = Color(0xFFDCE1EA),
    ambientWarm = Color(0xFFECDEC8),
    primaryButtonBg = Color(0xFF16171A),
    primaryButtonContent = Color(0xFFF3EFE7),
    accentSage = Color(0xFF47786B),
    accentSand = Color(0xFFB07839),
    danger = Color(0xFFC04B46)
)

val LocalRoamPalette = compositionLocalOf { DarkRoamPalette }
val LocalHapticsEnabled = compositionLocalOf { true }
val LocalRoamSettings = compositionLocalOf { RoamSettings() }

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

private val RoamLightColorScheme = lightColorScheme(
    primary = LightRoamPalette.accentSage,
    onPrimary = LightRoamPalette.canvas,
    primaryContainer = LightRoamPalette.ambientCool,
    onPrimaryContainer = LightRoamPalette.textPrimary,
    secondary = LightRoamPalette.accentSand,
    onSecondary = LightRoamPalette.canvas,
    secondaryContainer = LightRoamPalette.ambientWarm,
    onSecondaryContainer = LightRoamPalette.textPrimary,
    background = LightRoamPalette.canvas,
    onBackground = LightRoamPalette.textPrimary,
    surface = LightRoamPalette.elevated,
    onSurface = LightRoamPalette.textPrimary,
    surfaceVariant = LightRoamPalette.surface,
    onSurfaceVariant = LightRoamPalette.textSecondary,
    outline = Color(0x2E16171A),
    outlineVariant = Color(0x1416171A),
    error = LightRoamPalette.danger,
    onError = Color.White
)

@Composable
fun rememberIsDarkTheme(themeMode: ThemeMode): Boolean {
    return when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
}

@Composable
fun RoamTheme(
    settings: RoamSettings = RoamSettings(),
    content: @Composable () -> Unit
) {
    val isDark = rememberIsDarkTheme(settings.themeMode)
    val palette = if (isDark) DarkRoamPalette else LightRoamPalette
    val colorScheme = if (isDark) RoamDarkColorScheme else RoamLightColorScheme

    CompositionLocalProvider(
        LocalRoamPalette provides palette,
        LocalHapticsEnabled provides settings.hapticsEnabled,
        LocalRoamSettings provides settings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RoamTypography,
            content = content
        )
    }
}

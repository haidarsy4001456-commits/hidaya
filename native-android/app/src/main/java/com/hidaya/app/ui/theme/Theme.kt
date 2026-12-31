package com.hidaya.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.hidaya.app.data.prefs.AppThemeMode

private val DarkEmeraldColors = darkColorScheme(
    primary = GoldHighlight,
    onPrimary = DarkEmeraldBackground,
    secondary = GoldAccent,
    onSecondary = DarkEmeraldForeground,
    background = DarkEmeraldBackground,
    onBackground = DarkEmeraldForeground,
    surface = DarkEmeraldSurface,
    onSurface = DarkEmeraldForeground,
    surfaceVariant = DarkEmeraldSurfaceMuted,
    onSurfaceVariant = DarkEmeraldMuted,
    outline = DarkEmeraldBorder
)

private val IvoryLightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = IvoryBackground,
    secondary = GoldAccent,
    onSecondary = InkForeground,
    background = IvoryBackground,
    onBackground = InkForeground,
    surface = IvorySurface,
    onSurface = InkForeground,
    surfaceVariant = IvorySurfaceMuted,
    onSurfaceVariant = MutedSlate,
    outline = IvoryBorder
)

/**
 * Applies a restrained system fontScale cap for bounded UI chrome (bottom bar, badges,
 * fixed-height home grid cards, and counter dial numerals) without disabling accessibility
 * scaling inside reading screens (Athkar, Duas, Ayah, Settings).
 */
@Composable
fun CompactFontScale(
    minScale: Float = 0.85f,
    maxScale: Float = 1.05f,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val compactDensity = Density(
        density = density.density,
        fontScale = density.fontScale.coerceIn(minScale, maxScale)
    )
    CompositionLocalProvider(LocalDensity provides compactDensity, content = content)
}

@Composable
fun HidayaTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK_EMERALD,
    content: @Composable () -> Unit
) {
    val colors = if (themeMode == AppThemeMode.DARK_EMERALD) {
        DarkEmeraldColors
    } else {
        IvoryLightColors
    }
    val density = LocalDensity.current
    // Allow comfortable accessibility scaling in reading screens while preventing extreme layout breakage
    val balancedDensity = Density(
        density = density.density,
        fontScale = density.fontScale.coerceIn(0.85f, 1.25f)
    )
    CompositionLocalProvider(LocalDensity provides balancedDensity) {
        MaterialTheme(
            colorScheme = colors,
            typography = HidayaTypography,
            content = content
        )
    }
}

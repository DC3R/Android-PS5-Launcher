package com.dc3r.ps5launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val Ps5ColorScheme = darkColorScheme(
    primary = Ps5ElectricBlue,
    onPrimary = Ps5FocusWhite,
    primaryContainer = Ps5GlassCard,
    onPrimaryContainer = Ps5TextPrimary,
    secondary = Ps5GlowCyan,
    onSecondary = Ps5VoidBlack,
    tertiary = Ps5AmberFlare,
    background = Ps5VoidBlack,
    onBackground = Ps5TextPrimary,
    surface = Ps5DeepNavy,
    onSurface = Ps5TextPrimary,
    surfaceVariant = Ps5GlassSurface,
    onSurfaceVariant = Ps5TextSecondary,
    outline = Ps5GlassStroke
)

@Composable
fun PS5LauncherTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = Ps5ColorScheme,
        typography = Typography,
        content = content
    )
}

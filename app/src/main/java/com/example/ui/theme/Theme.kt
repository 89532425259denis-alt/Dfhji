package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CosmicDarkColorScheme = darkColorScheme(
    primary = PrimaryIndigo,
    secondary = SecondaryEmerald,
    tertiary = AccentFuchsia,
    background = DevoBackground,
    surface = DevoSurface,
    surfaceVariant = DevoSurfaceVariant,
    onPrimary = TextPrimary,
    onSecondary = DevoBackground,
    onTertiary = DevoBackground,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
    outline = BorderOutline,
    error = ErrorColor
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force dark theme for a gorgeous cosmic vibe
    dynamicColor: Boolean = false, // Disable dynamic colors to keep our hand-crafted glowing design active
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CosmicDarkColorScheme,
        typography = Typography,
        content = content
    )
}

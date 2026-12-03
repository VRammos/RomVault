package com.romvault.client.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = CyanPrimary,
    secondary = CyanSecondary,
    background = BackgroundObsidian,
    surface = SurfaceDark,
    onPrimary = BackgroundObsidian,
    onSecondary = BackgroundObsidian,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    surfaceVariant = CardBackgroundGlass,
    onSurfaceVariant = TextSecondary,
    outline = CardBorderGlass
)

@Composable
fun RomVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}

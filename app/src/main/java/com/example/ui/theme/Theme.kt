package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalGamePalette = staticCompositionLocalOf { GamePalettes.CosmicNeon }

@Composable
fun ColorSortMasterTheme(
    palette: GameThemePalette = GamePalettes.CosmicNeon,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = palette.accentPrimary,
        onPrimary = Color(0xFF0A061A),
        secondary = palette.accentSecondary,
        onSecondary = Color.White,
        tertiary = GoldBright,
        background = palette.bgTop,
        onBackground = TextPrimary,
        surface = palette.cardBg,
        onSurface = TextPrimary,
        surfaceVariant = palette.bgMid,
        onSurfaceVariant = TextSecondary,
        outline = palette.cardBorder
    )

    CompositionLocalProvider(LocalGamePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

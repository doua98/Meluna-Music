package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Dynamic ambient palette derived from the currently playing track's album artwork.
 */
data class AmbientPalette(
    val primary: Color = AuroraViolet,
    val secondary: Color = AuroraCyan,
    val tertiary: Color = AuroraRose,
    val deepGlow: Color = Color(0xFF1A1538),
)

val LocalAmbientPalette = staticCompositionLocalOf { AmbientPalette() }

val GravityShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun GravityMusicTheme(
    ambientPalette: AmbientPalette = AmbientPalette(),
    content: @Composable () -> Unit,
) {
    val colorScheme = darkColorScheme(
        primary = ambientPalette.primary,
        onPrimary = ObsidianVoid,
        primaryContainer = ambientPalette.primary.copy(alpha = 0.22f),
        onPrimaryContainer = PearlPrimary,
        secondary = ambientPalette.secondary,
        onSecondary = ObsidianVoid,
        secondaryContainer = ambientPalette.secondary.copy(alpha = 0.18f),
        onSecondaryContainer = PearlPrimary,
        tertiary = ambientPalette.tertiary,
        onTertiary = ObsidianVoid,
        background = ObsidianVoid,
        onBackground = PearlPrimary,
        surface = MidnightSurface,
        onSurface = PearlPrimary,
        surfaceVariant = ElevatedGlass,
        onSurfaceVariant = SlateSecondary,
        surfaceContainerLowest = ObsidianVoid,
        surfaceContainerLow = MidnightSurface,
        surfaceContainer = ElevatedGlass,
        surfaceContainerHigh = ElevatedGlassBright,
        surfaceContainerHighest = Color(0xFF28314A),
        outline = HairlineGlass,
        outlineVariant = HairlineSubtle,
        error = ErrorCoral,
        onError = ObsidianVoid,
    )

    CompositionLocalProvider(LocalAmbientPalette provides ambientPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GravityTypography,
            shapes = GravityShapes,
            content = content,
        )
    }
}

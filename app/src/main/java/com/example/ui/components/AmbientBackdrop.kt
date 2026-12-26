package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LocalAmbientPalette
import com.example.ui.theme.ObsidianVoid
import kotlin.math.cos
import kotlin.math.sin

/**
 * Calm, living multi-orb aurora backdrop that crossfades dynamically
 * to match the dominant tones extracted from the current album art.
 */
@Composable
fun AmbientBackdrop(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    animateMotion: Boolean = true,
) {
    val palette = LocalAmbientPalette.current
    val primary by animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(durationMillis = 1_100),
        label = "ambientPrimary",
    )
    val secondary by animateColorAsState(
        targetValue = palette.secondary,
        animationSpec = tween(durationMillis = 1_200),
        label = "ambientSecondary",
    )
    val tertiary by animateColorAsState(
        targetValue = palette.tertiary,
        animationSpec = tween(durationMillis = 1_300),
        label = "ambientTertiary",
    )
    val deepGlow by animateColorAsState(
        targetValue = palette.deepGlow,
        animationSpec = tween(durationMillis = 1_100),
        label = "ambientDeep",
    )

    val phase = if (animateMotion) {
        val transition = rememberInfiniteTransition(label = "auroraDrift")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2.0).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "auroraPhase",
        )
        p
    } else {
        0.7f
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = ObsidianVoid)

        val w = size.width
        val h = size.height
        val baseRadius = maxOf(w, h)

        val orb1Center = Offset(
            x = w * (0.22f + 0.14f * cos(phase)),
            y = h * (0.14f + 0.08f * sin(phase)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = (0.34f * intensity).coerceAtMost(0.55f)),
                    deepGlow.copy(alpha = (0.18f * intensity).coerceAtMost(0.32f)),
                    Color.Transparent,
                ),
                center = orb1Center,
                radius = baseRadius * 0.72f,
            ),
            radius = baseRadius * 0.72f,
            center = orb1Center,
        )

        val orb2Center = Offset(
            x = w * (0.82f + 0.10f * sin(phase * 0.8f + 1.4f)),
            y = h * (0.36f + 0.12f * cos(phase * 0.7f)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondary.copy(alpha = (0.24f * intensity).coerceAtMost(0.45f)),
                    Color.Transparent,
                ),
                center = orb2Center,
                radius = baseRadius * 0.65f,
            ),
            radius = baseRadius * 0.65f,
            center = orb2Center,
        )

        val orb3Center = Offset(
            x = w * (0.45f + 0.18f * sin(phase * 0.6f + 3.2f)),
            y = h * (0.82f + 0.08f * cos(phase * 0.9f)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    tertiary.copy(alpha = (0.20f * intensity).coerceAtMost(0.36f)),
                    Color.Transparent,
                ),
                center = orb3Center,
                radius = baseRadius * 0.68f,
            ),
            radius = baseRadius * 0.68f,
            center = orb3Center,
        )

        // Subtle dark vignette at the bottom so text and glass stay crisp
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.65f to ObsidianVoid.copy(alpha = 0.25f),
                1.0f to ObsidianVoid.copy(alpha = 0.78f),
            )
        )
    }
}

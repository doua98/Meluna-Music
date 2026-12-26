package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.data.model.OrbitStyle
import com.example.data.model.Track
import com.example.ui.theme.LocalAmbientPalette
import com.example.ui.theme.PearlPrimary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dual-mode interactive visualizer:
 * 1) Gravity Rings — tilted elliptical orbital rings, glowing moons, particles & touch ripples
 * 2) Harmonic Spectrum — radial circular waveform bars dancing harmoniously around the album core
 */
@Composable
fun GravityOrbitVisualizer(
    track: Track,
    isPlaying: Boolean,
    progressFraction: Float,
    orbitStyle: OrbitStyle = OrbitStyle.RINGS,
    speedMultiplier: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAmbientPalette.current
    val cycleMs = ((if (isPlaying) 14_000 else 38_000) / speedMultiplier.coerceIn(0.6f, 1.5f)).toInt()
    val transition = rememberInfiniteTransition(label = "orbit")
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orbitAngle",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 1_500 else 3_600),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orbitPulse",
    )

    var rippleOrigin by remember { mutableStateOf<Offset?>(null) }
    var rippleSeed by remember { mutableFloatStateOf(0f) }

    val rippleProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rippleProgress",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    rippleOrigin = offset
                    rippleSeed = rippleProgress
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = minOf(size.width, size.height) * 0.46f

            // Ambient core halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = if (isPlaying) 0.44f else 0.22f),
                        palette.secondary.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = maxR * 1.15f * pulse,
                ),
                radius = maxR * 1.15f * pulse,
                center = center,
            )

            if (orbitStyle == OrbitStyle.RINGS) {
                // Expanding playback pulse rings
                for (i in 0 until 2) {
                    val t = (rippleProgress + i * 0.5f) % 1f
                    val r = maxR * (0.44f + t * 0.56f)
                    drawCircle(
                        color = palette.primary.copy(alpha = (1f - t) * if (isPlaying) 0.28f else 0.10f),
                        radius = r,
                        center = center,
                        style = Stroke(width = (2.2f - t * 1.2f).dp.toPx()),
                    )
                }

                // Three tilted orbital rings with glowing moons
                val tilts = listOf(-24f, 28f, 76f)
                val radiiX = listOf(0.96f, 0.84f, 0.72f)
                val radiiY = listOf(0.36f, 0.44f, 0.28f)
                val ringColors = listOf(palette.primary, palette.secondary, palette.tertiary)

                tilts.forEachIndexed { idx, tilt ->
                    val rx = maxR * radiiX[idx]
                    val ry = maxR * radiiY[idx]
                    rotate(degrees = tilt, pivot = center) {
                        drawOval(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    ringColors[idx].copy(alpha = 0.12f),
                                    ringColors[idx].copy(alpha = 0.78f),
                                    PearlPrimary.copy(alpha = 0.55f),
                                    ringColors[idx].copy(alpha = 0.12f),
                                ),
                                center = center,
                            ),
                            topLeft = Offset(center.x - rx, center.y - ry),
                            size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
                            style = Stroke(width = 1.6.dp.toPx()),
                        )

                        val angleRad = Math.toRadians(
                            (orbitAngle * (if (idx % 2 == 0) 1f else -1.15f) + idx * 120f).toDouble()
                        )
                        val moonPos = Offset(
                            x = center.x + (rx * cos(angleRad)).toFloat(),
                            y = center.y + (ry * sin(angleRad)).toFloat(),
                        )
                        drawCircle(
                            color = ringColors[idx].copy(alpha = 0.35f),
                            radius = 12.dp.toPx(),
                            center = moonPos,
                        )
                        drawCircle(
                            color = PearlPrimary,
                            radius = 4.2.dp.toPx(),
                            center = moonPos,
                        )
                    }
                }
            } else {
                // Circular Harmonic Spectrum Bars
                val barCount = 48
                val baseR = maxR * 0.56f
                val maxBarLen = maxR * 0.38f
                val radPhase = Math.toRadians(orbitAngle.toDouble())
                val trackSeed = abs(track.id.hashCode() % 17) * 0.41

                for (i in 0 until barCount) {
                    val theta = (i.toDouble() / barCount) * 2.0 * PI - (PI / 2.0)
                    val wave1 = sin(theta * 3.0 + radPhase * 2.0 + trackSeed)
                    val wave2 = cos(theta * 7.0 - radPhase * 3.0)
                    val wave3 = sin(theta * 11.0 + radPhase * 4.0)
                    val energy = if (isPlaying) {
                        (0.28f + 0.36f * (wave1.toFloat() * 0.5f + 0.5f) +
                            0.22f * (wave2.toFloat() * 0.5f + 0.5f) +
                            0.14f * (wave3.toFloat() * 0.5f + 0.5f))
                    } else {
                        0.18f + 0.14f * (wave1.toFloat() * 0.5f + 0.5f)
                    }
                    val len = maxBarLen * energy.coerceIn(0.12f, 1f)

                    val start = Offset(
                        x = center.x + (baseR * cos(theta)).toFloat(),
                        y = center.y + (baseR * sin(theta)).toFloat(),
                    )
                    val end = Offset(
                        x = center.x + ((baseR + len) * cos(theta)).toFloat(),
                        y = center.y + ((baseR + len) * sin(theta)).toFloat(),
                    )

                    val barColor = when {
                        i % 3 == 0 -> palette.primary
                        i % 3 == 1 -> palette.secondary
                        else -> palette.tertiary
                    }
                    drawLine(
                        color = barColor.copy(alpha = 0.55f + 0.42f * energy),
                        start = start,
                        end = end,
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Progress arc hugging the album core
            val progressR = maxR * 0.49f
            drawCircle(
                color = Color.White.copy(alpha = 0.12f),
                radius = progressR,
                center = center,
                style = Stroke(width = 3.dp.toPx()),
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(palette.primary, palette.secondary, palette.tertiary, palette.primary),
                    center = center,
                ),
                startAngle = -90f,
                sweepAngle = 360f * progressFraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(center.x - progressR, center.y - progressR),
                size = androidx.compose.ui.geometry.Size(progressR * 2f, progressR * 2f),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
            )

            // Interactive tap ripple
            rippleOrigin?.let { origin ->
                val localT = (rippleProgress - rippleSeed + 1f) % 1f
                if (localT < 0.9f) {
                    drawCircle(
                        color = PearlPrimary.copy(alpha = (1f - localT) * 0.38f),
                        radius = (24f + localT * 140f).dp.toPx(),
                        center = origin,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }

            // Orbiting starlight particles
            for (p in 0 until 14) {
                val speed = 0.35f + (p % 4) * 0.18f
                val rad = Math.toRadians((orbitAngle * speed + p * 26.7f).toDouble())
                val dist = maxR * (0.58f + (p % 5) * 0.09f)
                val starPos = Offset(
                    x = center.x + (dist * cos(rad)).toFloat(),
                    y = center.y + (dist * sin(rad)).toFloat(),
                )
                val alpha = 0.25f + (sin(rad * 2.0).toFloat() + 1f) * 0.28f
                drawCircle(
                    color = PearlPrimary.copy(alpha = alpha.coerceIn(0.15f, 0.85f)),
                    radius = (1.5f + (p % 3) * 0.9f).dp.toPx(),
                    center = starPos,
                )
            }
        }

        // Floating circular album artwork core
        AlbumArtwork(
            track = track,
            size = 136.dp,
            cornerRadius = 68.dp,
            modifier = Modifier.clip(CircleShape),
        )
    }
}

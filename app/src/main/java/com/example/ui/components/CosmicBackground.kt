package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.LocalGamePalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class StarNode(
    val xFrac: Float,
    val yFrac: Float,
    val radius: Float,
    val phase: Float,
    val speed: Float,
    val isAccent: Boolean,
    val isBokeh: Boolean
)

@Composable
fun CosmicBackground(
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalGamePalette.current
    val stars = remember {
        val rng = Random(2026)
        List(72) { idx ->
            StarNode(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                radius = when {
                    idx % 12 == 0 -> 14f + rng.nextFloat() * 14f
                    idx % 7 == 0 -> 3.6f
                    else -> 1.1f + rng.nextFloat() * 1.9f
                },
                phase = rng.nextFloat() * 6.28f,
                speed = 0.55f + rng.nextFloat() * 1.35f,
                isAccent = idx % 4 == 0,
                isBokeh = idx % 12 == 0
            )
        }
    }

    val phase = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "cosmic_bg")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cosmic_phase"
        )
        animated
    }

    val rayPaths = remember { List(3) { Path() } }
    val wavePaths = remember { List(3) { Path() } }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Rich multi-stop cosmic atmosphere gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to palette.bgTop,
                        0.42f to palette.bgMid,
                        0.78f to palette.bgBottom,
                        1.0f to palette.bgTop
                    )
                )
            )

            // Volumetric diagonal cosmic light shafts (subtle god-rays)
            for (ray in 0..2) {
                val rayShift = sin(phase * 0.5f + ray * 1.9f) * w * 0.08f
                val topX = w * (0.15f + ray * 0.32f) + rayShift
                val rayPath = rayPaths[ray].apply {
                    reset()
                    moveTo(topX - w * 0.06f, 0f)
                    lineTo(topX + w * 0.08f, 0f)
                    lineTo(topX + w * 0.34f, h)
                    lineTo(topX + w * 0.08f, h)
                    close()
                }
                val rayColor = if (ray % 2 == 0) palette.nebulaGlow1 else palette.nebulaGlow2
                drawPath(
                    path = rayPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            rayColor.copy(alpha = 0.09f),
                            rayColor.copy(alpha = 0.03f),
                            Color.Transparent
                        )
                    )
                )
            }

            // Layered Nebula Glow Clouds
            val driftX1 = cos(phase) * w * 0.06f
            val driftY1 = sin(phase * 0.7f) * h * 0.04f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.nebulaGlow1.copy(alpha = 0.38f),
                        palette.nebulaGlow1.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.24f + driftX1, h * 0.20f + driftY1),
                    radius = w * 0.80f
                ),
                radius = w * 0.80f,
                center = Offset(w * 0.24f + driftX1, h * 0.20f + driftY1)
            )

            val driftX2 = sin(phase * 0.8f) * w * 0.07f
            val driftY2 = cos(phase * 0.6f) * h * 0.05f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.nebulaGlow2.copy(alpha = 0.28f),
                        palette.nebulaGlow2.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.82f + driftX2, h * 0.66f + driftY2),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.82f + driftX2, h * 0.66f + driftY2)
            )

            // Warm center cosmic horizon glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accentSecondary.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.48f),
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = Offset(w * 0.5f, h * 0.48f)
            )

            // Gentle moving cosmic energy wave ribbons
            for (wave in 0..2) {
                val path = wavePaths[wave].apply { reset() }
                val baseY = h * (0.28f + wave * 0.24f)
                val amp = h * (0.025f + wave * 0.008f)
                path.moveTo(0f, baseY)
                var x = 0f
                while (x <= w + 40f) {
                    val y = baseY + sin((x / w) * 4.2f + phase + wave * 1.9f) * amp
                    path.lineTo(x, y)
                    x += 22f
                }
                val waveColor = when (wave) {
                    0 -> palette.accentPrimary
                    1 -> palette.accentSecondary
                    else -> palette.nebulaGlow1
                }
                drawPath(
                    path = path,
                    color = waveColor.copy(alpha = 0.09f),
                    style = Stroke(width = (3.5f - wave * 0.7f))
                )
            }

            // Twinkling stars, four-point flares, and soft bokeh motes
            stars.forEach { star ->
                val twinkle = 0.35f + 0.65f * ((sin(phase * star.speed + star.phase) + 1f) * 0.5f)
                val cx = star.xFrac * w
                val cy = ((star.yFrac + (phase / (2f * PI.toFloat())) * 0.03f * star.speed) % 1f) * h
                val starColor = if (star.isAccent) palette.accentPrimary else Color.White

                if (star.isBokeh) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                starColor.copy(alpha = 0.12f * twinkle),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = star.radius
                        ),
                        radius = star.radius,
                        center = Offset(cx, cy)
                    )
                } else if (star.radius > 3f) {
                    val r = star.radius * (1.25f + twinkle * 0.75f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(starColor.copy(alpha = twinkle * 0.36f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = r * 2.8f
                        ),
                        radius = r * 2.8f,
                        center = Offset(cx, cy)
                    )
                    drawLine(
                        color = starColor.copy(alpha = twinkle * 0.95f),
                        start = Offset(cx - r * 1.8f, cy),
                        end = Offset(cx + r * 1.8f, cy),
                        strokeWidth = 1.8f
                    )
                    drawLine(
                        color = starColor.copy(alpha = twinkle * 0.95f),
                        start = Offset(cx, cy - r * 1.8f),
                        end = Offset(cx, cy + r * 1.8f),
                        strokeWidth = 1.8f
                    )
                } else {
                    drawCircle(
                        color = starColor.copy(alpha = twinkle * 0.8f),
                        radius = star.radius,
                        center = Offset(cx, cy)
                    )
                }
            }

            // Subtle dark vignette at extreme top/bottom edges for HUD contrast
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.28f),
                        Color.Transparent,
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.34f)
                    )
                )
            )
        }
        content()
    }
}

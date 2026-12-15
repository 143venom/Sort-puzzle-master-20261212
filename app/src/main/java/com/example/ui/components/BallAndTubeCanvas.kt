package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.PuzzleRules
import com.example.model.BallItem
import com.example.model.BallSkin
import com.example.model.TubeSkin
import com.example.model.TubeState
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldBright
import com.example.ui.theme.NeonMagenta
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun DrawScope.drawGlossy3DBall(
    center: Offset,
    radius: Float,
    ball: BallItem,
    skin: BallSkin,
    colorBlindMode: Boolean,
    textMeasurer: TextMeasurer,
    scaleX: Float = 1f,
    scaleY: Float = 1f
) {
    if (radius <= 1f) return

    scale(scaleX = scaleX, scaleY = scaleY, pivot = center) {
        // Contact ambient occlusion shadow below sphere
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.52f), Color.Transparent),
                center = Offset(center.x, center.y + radius * 0.86f),
                radius = radius * 0.95f
            ),
            topLeft = Offset(center.x - radius * 0.88f, center.y + radius * 0.56f),
            size = Size(radius * 1.76f, radius * 0.62f)
        )

        if (ball.isMystery) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF9155E5), Color(0xFF3E187C), Color(0xFF14052E)),
                    center = Offset(center.x - radius * 0.3f, center.y - radius * 0.32f),
                    radius = radius * 1.48f
                ),
                radius = radius,
                center = center
            )
            drawCircle(
                color = GoldBright.copy(alpha = 0.72f),
                radius = radius * 0.94f,
                center = center,
                style = Stroke(width = radius * 0.09f)
            )
            rotate(-24f, pivot = center) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.78f), Color.Transparent),
                        center = Offset(center.x - radius * 0.16f, center.y - radius * 0.45f),
                        radius = radius * 0.58f
                    ),
                    topLeft = Offset(center.x - radius * 0.48f, center.y - radius * 0.72f),
                    size = Size(radius * 0.84f, radius * 0.42f)
                )
            }
            val qStyle = TextStyle(
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (radius * 0.9f).coerceAtLeast(10f).sp,
                color = GoldBright
            )
            val measured = textMeasurer.measure("?", qStyle)
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(center.x - measured.size.width / 2f, center.y - measured.size.height / 2f)
            )
            return@scale
        }

        val c = ball.color

        // Neon / Fire / Rainbow / Magma / Plasma / Singularity outer bloom aura
        if (skin == BallSkin.NEON || skin == BallSkin.FIRE || skin == BallSkin.RAINBOW ||
            skin == BallSkin.MAGMA || skin == BallSkin.BLACK_HOLE || skin == BallSkin.CYBER_CORE ||
            skin == BallSkin.PLANET
        ) {
            val auraColor = when (skin) {
                BallSkin.FIRE, BallSkin.MAGMA -> Color(0xFFFF6E1A)
                BallSkin.RAINBOW -> ElectricCyan
                BallSkin.BLACK_HOLE -> Color(0xFFFF40C8)
                BallSkin.CYBER_CORE -> ElectricCyan
                BallSkin.PLANET -> c.highlight
                else -> c.glow
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(auraColor.copy(alpha = 0.58f), Color.Transparent),
                    center = center,
                    radius = radius * 1.40f
                ),
                radius = radius * 1.40f,
                center = center
            )
        }

        // Core 3D spherical shading with warm/cool depth
        val sphereBrush = when (skin) {
            BallSkin.FIRE -> Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFFFFFAE0),
                    0.26f to c.highlight,
                    0.65f to c.primary,
                    1.0f to Color(0xFF470600)
                ),
                center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                radius = radius * 1.38f
            )
            BallSkin.MAGMA -> Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFFFFE57F),
                    0.22f to c.primary,
                    0.58f to Color(0xFF3E1512),
                    1.0f to Color(0xFF140606)
                ),
                center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
                radius = radius * 1.35f
            )
            BallSkin.BLACK_HOLE -> Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF04020B),
                    0.52f to Color(0xFF12062B),
                    0.78f to c.primary,
                    1.0f to c.highlight
                ),
                center = center,
                radius = radius * 1.06f
            )
            BallSkin.PEARL -> Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.White,
                    0.38f to Color(0xFFFFF4FA),
                    0.72f to c.highlight,
                    1.0f to c.primary
                ),
                center = Offset(center.x - radius * 0.30f, center.y - radius * 0.32f),
                radius = radius * 1.40f
            )
            BallSkin.ICE -> Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.White,
                    0.35f to Color(0xFFD9FBFF),
                    0.72f to c.primary,
                    1.0f to c.shadow
                ),
                center = Offset(center.x - radius * 0.30f, center.y - radius * 0.30f),
                radius = radius * 1.42f
            )
            else -> Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.9f),
                    0.20f to c.highlight,
                    0.66f to c.primary,
                    1.0f to c.shadow
                ),
                center = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f),
                radius = radius * 1.40f
            )
        }

        drawCircle(brush = sphereBrush, radius = radius, center = center)

        // Internal caustic glow at bottom-right from internal light refraction
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c.highlight.copy(alpha = 0.42f), Color.Transparent),
                center = Offset(center.x + radius * 0.34f, center.y + radius * 0.38f),
                radius = radius * 0.72f
            ),
            radius = radius,
            center = center
        )

        val spherePath = Path().apply {
            addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
        }

        clipPath(spherePath) {
            when (skin) {
                BallSkin.CANDY -> {
                    for (i in -2..2) {
                        val offset = i * radius * 0.56f
                        drawLine(
                            color = Color.White.copy(alpha = 0.44f),
                            start = Offset(center.x - radius + offset, center.y - radius),
                            end = Offset(center.x + radius + offset, center.y + radius),
                            strokeWidth = radius * 0.22f
                        )
                    }
                }
                BallSkin.GALAXY -> {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.38f),
                                ElectricCyan.copy(alpha = 0.34f),
                                NeonMagenta.copy(alpha = 0.25f),
                                Color.Transparent
                            ),
                            center = center
                        ),
                        radius = radius * 0.90f,
                        center = center
                    )
                    listOf(
                        Offset(-0.36f, -0.14f),
                        Offset(0.34f, -0.26f),
                        Offset(0.20f, 0.40f),
                        Offset(-0.22f, 0.35f),
                        Offset(0.04f, -0.45f)
                    ).forEach { o ->
                        drawCircle(
                            color = Color.White.copy(alpha = 0.92f),
                            radius = radius * 0.06f,
                            center = Offset(center.x + o.x * radius, center.y + o.y * radius)
                        )
                    }
                }
                BallSkin.CRYSTAL -> {
                    val facet = Path().apply {
                        moveTo(center.x, center.y - radius * 0.88f)
                        lineTo(center.x + radius * 0.74f, center.y - radius * 0.08f)
                        lineTo(center.x, center.y + radius * 0.88f)
                        lineTo(center.x - radius * 0.74f, center.y - radius * 0.08f)
                        close()
                    }
                    drawPath(facet, color = Color.White.copy(alpha = 0.26f))
                    drawPath(facet, color = Color.White.copy(alpha = 0.62f), style = Stroke(width = radius * 0.055f))
                }
                BallSkin.RAINBOW -> {
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0x66FF3E9D),
                                Color(0x55FFD84D),
                                Color(0x5500F0FF),
                                Color(0x669C27FF)
                            ),
                            start = Offset(center.x - radius, center.y - radius),
                            end = Offset(center.x + radius, center.y + radius)
                        ),
                        radius = radius,
                        center = center
                    )
                }
                BallSkin.NEON -> {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.78f),
                        radius = radius * 0.84f,
                        center = center,
                        style = Stroke(width = radius * 0.085f)
                    )
                }
                BallSkin.ICE -> {
                    for (angle in 0 until 6) {
                        val rad = (angle * 60.0) * PI / 180.0
                        drawLine(
                            color = Color.White.copy(alpha = 0.52f),
                            start = center,
                            end = Offset(
                                center.x + (cos(rad) * radius * 0.80f).toFloat(),
                                center.y + (sin(rad) * radius * 0.80f).toFloat()
                            ),
                            strokeWidth = radius * 0.06f
                        )
                    }
                }
                BallSkin.PEARL -> {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.35f),
                                Color(0x44FF9EDB),
                                Color(0x4480F5FF),
                                Color(0x44FFF29C),
                                Color.White.copy(alpha = 0.35f)
                            ),
                            center = center
                        ),
                        radius = radius * 0.92f,
                        center = center
                    )
                }
                BallSkin.EMOJI -> {
                    val eyeY = center.y - radius * 0.12f
                    val eyeDx = radius * 0.30f
                    drawCircle(color = Color(0xFF1A0836), radius = radius * 0.13f, center = Offset(center.x - eyeDx, eyeY))
                    drawCircle(color = Color(0xFF1A0836), radius = radius * 0.13f, center = Offset(center.x + eyeDx, eyeY))
                    drawCircle(color = Color.White, radius = radius * 0.048f, center = Offset(center.x - eyeDx - radius * 0.04f, eyeY - radius * 0.04f))
                    drawCircle(color = Color.White, radius = radius * 0.048f, center = Offset(center.x + eyeDx - radius * 0.04f, eyeY - radius * 0.04f))
                    drawOval(
                        color = Color(0x66FF4D88),
                        topLeft = Offset(center.x - radius * 0.56f, center.y + radius * 0.02f),
                        size = Size(radius * 0.24f, radius * 0.14f)
                    )
                    drawOval(
                        color = Color(0x66FF4D88),
                        topLeft = Offset(center.x + radius * 0.32f, center.y + radius * 0.02f),
                        size = Size(radius * 0.24f, radius * 0.14f)
                    )
                    drawArc(
                        color = Color(0xFF1A0836),
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius * 0.24f, center.y - radius * 0.02f),
                        size = Size(radius * 0.48f, radius * 0.36f),
                        style = Stroke(width = radius * 0.09f, cap = StrokeCap.Round)
                    )
                }
                BallSkin.MAGMA -> {
                    val veinColor = Color(0xFFFFD84D)
                    val veins = listOf(
                        Offset(-0.65f, -0.35f) to Offset(-0.10f, 0.05f),
                        Offset(-0.10f, 0.05f) to Offset(0.55f, -0.45f),
                        Offset(-0.10f, 0.05f) to Offset(0.18f, 0.70f),
                        Offset(-0.55f, 0.42f) to Offset(0.18f, 0.25f)
                    )
                    veins.forEach { (a, b) ->
                        val p1 = Offset(center.x + a.x * radius, center.y + a.y * radius)
                        val p2 = Offset(center.x + b.x * radius, center.y + b.y * radius)
                        drawLine(color = Color(0xFFFF6B1A), start = p1, end = p2, strokeWidth = radius * 0.14f, cap = StrokeCap.Round)
                        drawLine(color = veinColor, start = p1, end = p2, strokeWidth = radius * 0.055f, cap = StrokeCap.Round)
                    }
                }
                BallSkin.DISCO -> {
                    val step = radius * 0.46f
                    var row = -2
                    while (row <= 2) {
                        var col = -2
                        while (col <= 2) {
                            if ((row + col) % 2 == 0) {
                                drawRect(
                                    color = Color.White.copy(alpha = 0.38f),
                                    topLeft = Offset(center.x + col * step - step * 0.45f, center.y + row * step - step * 0.45f),
                                    size = Size(step * 0.86f, step * 0.86f)
                                )
                            } else {
                                drawRect(
                                    color = Color.Black.copy(alpha = 0.22f),
                                    topLeft = Offset(center.x + col * step - step * 0.45f, center.y + row * step - step * 0.45f),
                                    size = Size(step * 0.86f, step * 0.86f)
                                )
                            }
                            col++
                        }
                        row++
                    }
                }
                BallSkin.PLANET -> {
                    rotate(-22f, pivot = center) {
                        drawOval(
                            color = Color.White.copy(alpha = 0.72f),
                            topLeft = Offset(center.x - radius * 0.96f, center.y - radius * 0.26f),
                            size = Size(radius * 1.92f, radius * 0.52f),
                            style = Stroke(width = radius * 0.14f)
                        )
                        drawOval(
                            color = GoldBright.copy(alpha = 0.85f),
                            topLeft = Offset(center.x - radius * 0.88f, center.y - radius * 0.20f),
                            size = Size(radius * 1.76f, radius * 0.40f),
                            style = Stroke(width = radius * 0.06f)
                        )
                    }
                }
                BallSkin.CYBER_CORE -> {
                    drawCircle(
                        color = ElectricCyan.copy(alpha = 0.82f),
                        radius = radius * 0.62f,
                        center = center,
                        style = Stroke(width = radius * 0.065f)
                    )
                    listOf(0f, 90f, 180f, 270f).forEach { deg ->
                        val rad = deg * PI / 180.0
                        drawLine(
                            color = Color.White.copy(alpha = 0.85f),
                            start = Offset(center.x + (cos(rad) * radius * 0.44f).toFloat(), center.y + (sin(rad) * radius * 0.44f).toFloat()),
                            end = Offset(center.x + (cos(rad) * radius * 0.88f).toFloat(), center.y + (sin(rad) * radius * 0.88f).toFloat()),
                            strokeWidth = radius * 0.07f,
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(color = Color.White, radius = radius * 0.16f, center = center)
                }
                BallSkin.DRAGON_EYE -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(GoldBright, c.primary, Color(0xFF1A040A)),
                            center = center,
                            radius = radius * 0.78f
                        ),
                        radius = radius * 0.72f,
                        center = center
                    )
                    drawOval(
                        color = Color(0xFF0A020C),
                        topLeft = Offset(center.x - radius * 0.16f, center.y - radius * 0.58f),
                        size = Size(radius * 0.32f, radius * 1.16f)
                    )
                    drawCircle(
                        color = GoldBright.copy(alpha = 0.85f),
                        radius = radius * 0.72f,
                        center = center,
                        style = Stroke(width = radius * 0.07f)
                    )
                }
                BallSkin.BLACK_HOLE -> {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                c.highlight,
                                GoldBright,
                                NeonMagenta,
                                c.highlight
                            ),
                            center = center
                        ),
                        radius = radius * 0.78f,
                        center = center,
                        style = Stroke(width = radius * 0.15f)
                    )
                    drawCircle(color = Color(0xFF05010E), radius = radius * 0.56f, center = center)
                }
                else -> Unit
            }
        }

        // Bounced lower-right glass rim reflection
        drawArc(
            color = c.highlight.copy(alpha = 0.65f),
            startAngle = 22f,
            sweepAngle = 118f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.84f, center.y - radius * 0.84f),
            size = Size(radius * 1.68f, radius * 1.68f),
            style = Stroke(width = radius * 0.095f, cap = StrokeCap.Round)
        )

        // Subtle crisp outer rim definition
        drawCircle(
            color = Color.White.copy(alpha = 0.28f),
            radius = radius - 0.8f,
            center = center,
            style = Stroke(width = 1.1f)
        )

        // Primary tilted glossy specular crescent
        rotate(-28f, pivot = Offset(center.x - radius * 0.25f, center.y - radius * 0.35f)) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.0f)),
                    center = Offset(center.x - radius * 0.26f, center.y - radius * 0.38f),
                    radius = radius * 0.54f
                ),
                topLeft = Offset(center.x - radius * 0.56f, center.y - radius * 0.64f),
                size = Size(radius * 0.84f, radius * 0.44f)
            )
        }

        // Pinpoint sharp glass glint
        drawCircle(
            color = Color.White.copy(alpha = 0.92f),
            radius = radius * 0.115f,
            center = Offset(center.x - radius * 0.42f, center.y - radius * 0.42f)
        )

        // Frozen crystal overlay
        if (ball.isFrozen) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x55E0FCFF), Color(0x9990E8FF)),
                    center = center,
                    radius = radius * 1.04f
                ),
                radius = radius * 1.03f,
                center = center
            )
            drawCircle(
                color = Color(0xFFE8FDFF),
                radius = radius * 1.01f,
                center = center,
                style = Stroke(width = radius * 0.13f)
            )
        }

        // Color-blind accessibility glyph
        if (colorBlindMode) {
            val symStyle = TextStyle(
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (radius * 0.72f).coerceAtLeast(9f).sp,
                color = Color.White
            )
            val measured = textMeasurer.measure(c.symbol, symStyle)
            drawCircle(
                color = Color.Black.copy(alpha = 0.42f),
                radius = radius * 0.44f,
                center = center
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(center.x - measured.size.width / 2f, center.y - measured.size.height / 2f)
            )
        }
    }
}

@Composable
fun GlassTubeView(
    tube: TubeState,
    tubeIndex: Int,
    ballSkin: BallSkin,
    tubeSkin: TubeSkin,
    isSelected: Boolean,
    isHintSource: Boolean,
    isHintTarget: Boolean,
    invalidShakeTrigger: Int,
    dropBounceTrigger: Int = 0,
    hiddenBallIds: Set<Long> = emptySet(),
    isPouringSource: Boolean = false,
    pourDirectionSign: Float = 0f,
    colorBlindMode: Boolean,
    tubeWidth: Dp,
    tubeHeight: Dp,
    reducedMotion: Boolean = false,
    onPositioned: ((LayoutCoordinates) -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val shakeOffset = remember { Animatable(0f) }
    val bounceSquash = remember { Animatable(0f) }
    val dropRing = remember { Animatable(0f) }
    val completeSweep = remember { Animatable(-0.2f) }

    val liftedRun = remember(tube) { PuzzleRules.contiguousTopRun(tube) }
    val liftedIds = remember(liftedRun) { liftedRun.map { it.id }.toSet() }

    LaunchedEffect(invalidShakeTrigger) {
        if (invalidShakeTrigger > 0) {
            listOf(-11f, 11f, -8f, 8f, -4f, 4f, 0f).forEach { d ->
                shakeOffset.animateTo(d, animationSpec = tween(36))
            }
        }
    }

    LaunchedEffect(dropBounceTrigger) {
        if (dropBounceTrigger > 0) {
            bounceSquash.snapTo(1f)
            bounceSquash.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.40f, stiffness = 440f)
            )
        }
    }

    LaunchedEffect(dropBounceTrigger) {
        if (dropBounceTrigger > 0 && !reducedMotion) {
            dropRing.snapTo(0.05f)
            dropRing.animateTo(1f, animationSpec = tween(360, easing = FastOutSlowInEasing))
            dropRing.snapTo(0f)
        }
    }

    LaunchedEffect(tube.isCompleted) {
        if (tube.isCompleted) {
            completeSweep.snapTo(-0.15f)
            completeSweep.animateTo(1.25f, animationSpec = tween(680, easing = FastOutSlowInEasing))
        } else {
            completeSweep.snapTo(-0.2f)
        }
    }

    val liftFraction by animateFloatAsState(
        targetValue = if (isSelected && !tube.isEmpty) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 400f),
        label = "ball_lift"
    )

    val pourTilt by animateFloatAsState(
        targetValue = if (isPouringSource && !reducedMotion) pourDirectionSign * 7.5f else 0f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 360f),
        label = "pour_tilt"
    )

    val selectionElevation by animateDpAsState(
        targetValue = if (isSelected) (-7).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 360f),
        label = "tube_lift"
    )

    val isHighlighted = isSelected || isHintSource || isHintTarget
    val pulse: Float
    val hoverBob: Float
    if (isHighlighted && !reducedMotion) {
        val pulseTransition = rememberInfiniteTransition(label = "tube_pulse")
        val p by pulseTransition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(920, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
        val hb by pulseTransition.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hover_bob"
        )
        pulse = p
        hoverBob = hb
    } else {
        pulse = 0.85f
        hoverBob = 0f
    }

    val rimColor = when {
        isHintSource || isHintTarget -> GoldBright
        isSelected -> ElectricCyan
        tube.isCompleted -> EmeraldNeon
        tubeSkin == TubeSkin.NEON_RIM -> ElectricCyan.copy(alpha = 0.88f)
        tubeSkin == TubeSkin.ROSE_QUARTZ -> Color(0xFFFF88C2).copy(alpha = 0.92f)
        tubeSkin == TubeSkin.BAMBOO_ZEN -> Color(0xFF42F58D).copy(alpha = 0.90f)
        tubeSkin == TubeSkin.SAKURA_VIAL -> Color(0xFFFFB2DC).copy(alpha = 0.92f)
        tubeSkin == TubeSkin.PLASMA_COIL -> Color(0xFF00E5FF).copy(alpha = 0.94f)
        tubeSkin == TubeSkin.GOLDEN_FLASK -> GoldBright.copy(alpha = 0.92f)
        tubeSkin == TubeSkin.CYBER_LAB -> NeonMagenta.copy(alpha = 0.88f)
        tubeSkin == TubeSkin.AURORA_PRISM -> Color(0xFF36F9B8).copy(alpha = 0.88f)
        tubeSkin == TubeSkin.FROSTED_ICE -> Color(0xFFBDF5FF).copy(alpha = 0.92f)
        tubeSkin == TubeSkin.ROYAL_AMETHYST -> Color(0xFFD57BFF).copy(alpha = 0.92f)
        tubeSkin == TubeSkin.HOLO_PRISM -> Color(0xFFFFF08A).copy(alpha = 0.94f)
        else -> Color.White.copy(alpha = 0.72f)
    }

    val cdText = buildString {
        append("Tube ${tubeIndex + 1}")
        if (tube.isLocked) append(", locked")
        else if (tube.isCompleted) append(", completed ${tube.topBall?.color?.displayName ?: ""}")
        else if (tube.isEmpty) append(", empty")
        else append(", ${tube.balls.size} balls, top ${tube.topBall?.color?.displayName ?: ""}")
    }

    Box(
        modifier = modifier
            .width(tubeWidth)
            .height(tubeHeight + 32.dp)
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .offset(y = selectionElevation)
            .graphicsLayer {
                rotationZ = pourTilt
                transformOrigin = TransformOrigin(0.5f, 0.85f)
                val recoil = bounceSquash.value
                scaleX = 1f + recoil * 0.045f
                scaleY = 1f - recoil * 0.04f
            }
            .onGloballyPositioned { coords -> onPositioned?.invoke(coords) }
            .testTag("tube_$tubeIndex")
            .semantics { contentDescription = cdText }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topPad = 30.dp.toPx()
            val bodyLeft = size.width * 0.12f
            val bodyRight = size.width * 0.88f
            val bodyWidth = bodyRight - bodyLeft
            val bodyBottom = size.height - 9.dp.toPx()
            val bottomRadius = bodyWidth * 0.5f

            // Grounded elliptical shadow + colored spotlight under base
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height - 4.dp.toPx()),
                    radius = bodyWidth * 0.65f
                ),
                topLeft = Offset(bodyLeft - 4.dp.toPx(), size.height - 9.dp.toPx()),
                size = Size(bodyWidth + 8.dp.toPx(), 10.dp.toPx())
            )

            if (isSelected || isHintSource || isHintTarget || tube.isCompleted) {
                val glowColor = when {
                    isHintSource || isHintTarget -> GoldBright
                    isSelected -> ElectricCyan
                    else -> EmeraldNeon
                }
                // Floor spotlight ellipse
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor.copy(alpha = 0.55f * pulse), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height - 3.dp.toPx()),
                        radius = bodyWidth * 0.78f
                    ),
                    topLeft = Offset(bodyLeft - 10.dp.toPx(), size.height - 11.dp.toPx()),
                    size = Size(bodyWidth + 20.dp.toPx(), 14.dp.toPx())
                )
                // Vertical aura halo behind tube
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            glowColor.copy(alpha = 0.08f),
                            glowColor.copy(alpha = 0.36f * pulse),
                            glowColor.copy(alpha = 0.20f)
                        )
                    ),
                    topLeft = Offset(bodyLeft - 7.dp.toPx(), topPad - 6.dp.toPx()),
                    size = Size(bodyWidth + 14.dp.toPx(), (bodyBottom - topPad) + 12.dp.toPx()),
                    cornerRadius = CornerRadius(bottomRadius + 8.dp.toPx(), bottomRadius + 8.dp.toPx())
                )
            }

            // Back half of 3D elliptical open mouth rim (drawn behind lifted ball)
            val mouthRect = Rect(
                left = bodyLeft - 4.dp.toPx(),
                top = topPad - 5.5.dp.toPx(),
                right = bodyRight + 4.dp.toPx(),
                bottom = topPad + 5.5.dp.toPx()
            )
            drawArc(
                color = rimColor.copy(alpha = 0.55f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = mouthRect.topLeft,
                size = mouthRect.size,
                style = Stroke(width = 2.dp.toPx())
            )

            // Glass tube silhouette path
            val tubePath = Path().apply {
                moveTo(bodyLeft, topPad)
                lineTo(bodyLeft, bodyBottom - bottomRadius)
                arcTo(
                    rect = Rect(bodyLeft, bodyBottom - bottomRadius * 2f, bodyRight, bodyBottom),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = -180f,
                    forceMoveTo = false
                )
                lineTo(bodyRight, topPad)
                close()
            }

            // Translucent glass body interior gradient tuned per TubeSkin
            val tintBody = when (tubeSkin) {
                TubeSkin.ROSE_QUARTZ -> Color(0xFF54143B)
                TubeSkin.BAMBOO_ZEN -> Color(0xFF073B23)
                TubeSkin.SAKURA_VIAL -> Color(0xFF47123B)
                TubeSkin.ROYAL_AMETHYST -> Color(0xFF2B0A52)
                TubeSkin.GOLDEN_FLASK -> Color(0xFF3D2404)
                TubeSkin.FROSTED_ICE -> Color(0xFF153E5C)
                else -> Color(0xFF1A0B46)
            }
            drawPath(
                path = tubePath,
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = if (tubeSkin == TubeSkin.FROSTED_ICE) 0.30f else 0.20f),
                        0.22f to tintBody.copy(alpha = 0.34f),
                        0.68f to Color(0xFF0A0320).copy(alpha = 0.42f),
                        0.90f to Color.White.copy(alpha = 0.14f),
                        1.0f to Color.White.copy(alpha = 0.24f)
                    ),
                    startX = bodyLeft,
                    endX = bodyRight
                )
            )

            // Draw balls inside tube (lifting all contiguous matching top balls together when selected)
            val innerHeight = (bodyBottom - topPad) - 10.dp.toPx()
            val slotHeight = innerHeight / tube.capacity
            val ballRadius = minOf(bodyWidth * 0.425f, slotHeight * 0.46f)
            val topMatchColor = tube.topBall?.color

            tube.balls.forEachIndexed { idx, ball ->
                if (ball.id in hiddenBallIds) return@forEachIndexed
                val isLiftedBall = ball.id in liftedIds
                val rankFromTop = tube.balls.lastIndex - idx
                val baseCenterY = bodyBottom - bottomRadius * 0.15f - slotHeight * (idx + 0.5f)
                val topAnchorY = topPad - ballRadius * 0.88f + (if (isSelected) hoverBob else 0f)
                val targetLiftedY = topAnchorY + rankFromTop * (ballRadius * 1.48f)
                val centerY = if (isLiftedBall) {
                    baseCenterY + (targetLiftedY - baseCenterY) * liftFraction
                } else {
                    baseCenterY
                }
                val isBounceAffected = topMatchColor != null && ball.color == topMatchColor && rankFromTop < 2
                val squash = if (isBounceAffected && !isSelected) bounceSquash.value else 0f
                drawGlossy3DBall(
                    center = Offset(size.width * 0.5f, centerY),
                    radius = ballRadius,
                    ball = ball,
                    skin = ballSkin,
                    colorBlindMode = colorBlindMode,
                    textMeasurer = textMeasurer,
                    scaleX = 1f + squash * 0.18f,
                    scaleY = 1f - squash * 0.16f
                )
            }

            // Landing shockwave ring around tube mouth
            val ringProgress = dropRing.value
            if (ringProgress > 0f && ringProgress < 1f) {
                val ringColor = tube.topBall?.color?.highlight ?: ElectricCyan
                val expand = ringProgress * 20.dp.toPx()
                drawOval(
                    color = ringColor.copy(alpha = (1f - ringProgress) * 0.85f),
                    topLeft = Offset(mouthRect.left - expand, mouthRect.top - expand * 0.35f),
                    size = Size(mouthRect.width + expand * 2f, mouthRect.height + expand * 0.7f),
                    style = Stroke(width = (3.5f * (1f - ringProgress)).dp.toPx())
                )
            }

            // Completion upward glass light sweep inside tube
            val sweepPos = completeSweep.value
            if (tube.isCompleted && sweepPos in 0f..1.2f) {
                clipPath(tubePath) {
                    val sy = bodyBottom - (bodyBottom - topPad) * sweepPos
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, EmeraldNeon.copy(alpha = 0.45f), Color.White.copy(alpha = 0.35f), Color.Transparent),
                            startY = sy - 26.dp.toPx(),
                            endY = sy + 26.dp.toPx()
                        ),
                        topLeft = Offset(bodyLeft, sy - 26.dp.toPx()),
                        size = Size(bodyWidth, 52.dp.toPx())
                    )
                }
            }

            // Glass front cylindrical specular reflection streaks
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.65f),
                        Color.White.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.42f)
                    )
                ),
                start = Offset(bodyLeft + bodyWidth * 0.15f, topPad + 7.dp.toPx()),
                end = Offset(bodyLeft + bodyWidth * 0.15f, bodyBottom - bottomRadius * 0.68f),
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(bodyRight - bodyWidth * 0.13f, topPad + 12.dp.toPx()),
                end = Offset(bodyRight - bodyWidth * 0.13f, bodyBottom - bottomRadius * 0.80f),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Bottom curved glass meniscus thickness highlight
            drawArc(
                color = Color.White.copy(alpha = 0.48f),
                startAngle = 22f,
                sweepAngle = 136f,
                useCenter = false,
                topLeft = Offset(bodyLeft + 3.dp.toPx(), bodyBottom - bottomRadius * 2f + 3.dp.toPx()),
                size = Size(bodyWidth - 6.dp.toPx(), bottomRadius * 2f - 6.dp.toPx()),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )

            // Outer glass wall contour
            drawPath(
                path = tubePath,
                color = rimColor,
                style = Stroke(width = if (isSelected || isHintSource || isHintTarget) 2.8.dp.toPx() else 2.0.dp.toPx())
            )

            // Front half of 3D elliptical glass lip rim
            drawArc(
                brush = Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.85f), rimColor, Color.White.copy(alpha = 0.75f))
                ),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = mouthRect.topLeft,
                size = mouthRect.size,
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Special TubeSkin structural ornaments
            when (tubeSkin) {
                TubeSkin.CYBER_LAB -> {
                    for (tick in 1 until tube.capacity) {
                        val ty = bodyBottom - slotHeight * tick
                        drawLine(
                            color = ElectricCyan.copy(alpha = 0.55f),
                            start = Offset(bodyLeft + 2.dp.toPx(), ty),
                            end = Offset(bodyLeft + 9.dp.toPx(), ty),
                            strokeWidth = 1.6.dp.toPx()
                        )
                    }
                }
                TubeSkin.BAMBOO_ZEN -> {
                    for (node in 1 until tube.capacity) {
                        val ny = bodyBottom - slotHeight * node
                        drawLine(
                            color = Color(0xFF7BFFB5).copy(alpha = 0.72f),
                            start = Offset(bodyLeft - 1.5.dp.toPx(), ny),
                            end = Offset(bodyRight + 1.5.dp.toPx(), ny),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                TubeSkin.PLASMA_COIL -> {
                    listOf(topPad + 16.dp.toPx(), bodyBottom - bottomRadius - 6.dp.toPx()).forEach { cy ->
                        drawLine(
                            color = Color(0xFFFFA53B),
                            start = Offset(bodyLeft - 2.dp.toPx(), cy),
                            end = Offset(bodyRight + 2.dp.toPx(), cy),
                            strokeWidth = 3.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = ElectricCyan,
                            start = Offset(bodyLeft - 2.dp.toPx(), cy + 3.dp.toPx()),
                            end = Offset(bodyRight + 2.dp.toPx(), cy + 3.dp.toPx()),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                TubeSkin.ROYAL_AMETHYST -> {
                    val bandY = topPad + 14.dp.toPx()
                    drawLine(
                        color = GoldBright,
                        start = Offset(bodyLeft - 1.dp.toPx(), bandY),
                        end = Offset(bodyRight + 1.dp.toPx(), bandY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = NeonMagenta, radius = 3.2.dp.toPx(), center = Offset(size.width * 0.5f, bandY))
                }
                TubeSkin.SAKURA_VIAL -> {
                    listOf(0.32f, 0.65f).forEach { yFrac ->
                        val py = topPad + (bodyBottom - topPad) * yFrac
                        drawCircle(color = Color(0xFFFFB8DE).copy(alpha = 0.75f), radius = 3.2.dp.toPx(), center = Offset(bodyRight - 7.dp.toPx(), py))
                        drawCircle(color = Color.White.copy(alpha = 0.8f), radius = 1.2.dp.toPx(), center = Offset(bodyRight - 7.dp.toPx(), py))
                    }
                }
                TubeSkin.HOLO_PRISM -> {
                    clipPath(tubePath) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0x28FF3E9D),
                                    Color(0x28FFD84D),
                                    Color(0x2800F0FF),
                                    Color(0x289C27FF)
                                )
                            ),
                            topLeft = Offset(bodyLeft, topPad),
                            size = Size(bodyWidth, bodyBottom - topPad)
                        )
                    }
                }
                else -> Unit
            }
            // Golden/Emerald completion cap seal on mouth when tube is solved
            if (tube.isCompleted) {
                drawOval(
                    brush = Brush.horizontalGradient(
                        listOf(GoldBright.copy(alpha = 0.85f), EmeraldNeon.copy(alpha = 0.9f), GoldBright.copy(alpha = 0.85f))
                    ),
                    topLeft = Offset(mouthRect.left + 2.dp.toPx(), mouthRect.top + 1.dp.toPx()),
                    size = Size(mouthRect.width - 4.dp.toPx(), mouthRect.height - 2.dp.toPx()),
                    style = Stroke(width = 2.6.dp.toPx())
                )
            }
        }

        if (isSelected && liftedRun.size >= 2) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 0.dp, end = 2.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(listOf(ElectricCyan, GoldBright)))
                    .border(1.2.dp, Color.White, RoundedCornerShape(999.dp))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "×${liftedRun.size}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color(0xFF14052E),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
            }
        }

        if (tube.isCompleted) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Tube Completed",
                tint = EmeraldNeon,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 1.dp)
                    .size(22.dp)
            )
        } else if (tube.isLocked) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(top = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Locked Tube",
                    tint = GoldBright,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.ParticleSkin
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldBright
import com.example.ui.theme.HotPink
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonMagenta
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class ParticleBurstEvent(
    val id: Long,
    val origin: Offset,
    val color: Color,
    val count: Int = 18,
    val isConfetti: Boolean = false
)

private enum class ParticleShape {
    ORB,
    RECT,
    STAR4,
    DIAMOND,
    PETAL,
    HEART,
    RING
}

private data class ActiveParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var alpha: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color,
    val rotation: Float,
    val vRot: Float,
    val shape: ParticleShape,
    val gravity: Float
)

@Composable
fun ParticleOverlay(
    burstEvent: ParticleBurstEvent?,
    particleSkin: ParticleSkin,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val particles = remember { mutableStateListOf<ActiveParticle>() }
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(burstEvent?.id) {
        if (burstEvent == null || reducedMotion) return@LaunchedEffect
        val rng = Random(burstEvent.id)
        val palette = when (particleSkin) {
            ParticleSkin.RAINBOW_TRAIL -> listOf(HotPink, GoldBright, EmeraldNeon, ElectricCyan, NeonMagenta)
            ParticleSkin.STARLIGHT -> listOf(GoldBright, Color.White, Color(0xFFFFE57F))
            ParticleSkin.SAKURA_PETALS -> listOf(Color(0xFFFFB2DC), Color(0xFFFF7EB6), Color.White, Color(0xFFFFD8EC))
            ParticleSkin.HEART_BLOOM -> listOf(HotPink, Color(0xFFFF5E99), Color(0xFFFFB2D9), GoldBright)
            ParticleSkin.PLASMA_RINGS -> listOf(ElectricCyan, NeonMagenta, NeonBlue, Color.White)
            ParticleSkin.EMERALD_FLORA -> listOf(EmeraldNeon, Color(0xFF9DF763), GoldBright, Color(0xFFA0FFE9))
            ParticleSkin.SOLAR_FLARE -> listOf(Color(0xFFFF6D1A), GoldBright, Color(0xFFFF2E55), Color(0xFFFFF49C))
            ParticleSkin.DIAMOND_DUST -> listOf(ElectricCyan, Color.White, NeonBlue, Color(0xFFE0B0FF))
            ParticleSkin.SUPERNOVA -> listOf(GoldBright, ElectricCyan, HotPink, EmeraldNeon, Color.White)
            ParticleSkin.COSMIC_SPARK -> listOf(burstEvent.color, GoldBright, ElectricCyan, Color.White)
        }
        repeat(burstEvent.count) { idx ->
            val angle = if (burstEvent.isConfetti) {
                (-PI * 0.9 + rng.nextDouble() * PI * 0.8)
            } else {
                rng.nextDouble() * 2.0 * PI
            }
            val speed = if (burstEvent.isConfetti) 220f + rng.nextFloat() * 520f else 110f + rng.nextFloat() * 260f
            val shape = if (burstEvent.isConfetti) {
                when (particleSkin) {
                    ParticleSkin.SAKURA_PETALS -> ParticleShape.PETAL
                    ParticleSkin.HEART_BLOOM -> ParticleShape.HEART
                    ParticleSkin.STARLIGHT -> ParticleShape.STAR4
                    ParticleSkin.DIAMOND_DUST -> ParticleShape.DIAMOND
                    ParticleSkin.SUPERNOVA -> if (idx % 3 == 0) ParticleShape.STAR4 else if (idx % 3 == 1) ParticleShape.RING else ParticleShape.RECT
                    else -> ParticleShape.RECT
                }
            } else {
                when (particleSkin) {
                    ParticleSkin.STARLIGHT -> ParticleShape.STAR4
                    ParticleSkin.SAKURA_PETALS -> ParticleShape.PETAL
                    ParticleSkin.HEART_BLOOM -> ParticleShape.HEART
                    ParticleSkin.PLASMA_RINGS -> if (idx % 3 == 0) ParticleShape.RING else ParticleShape.ORB
                    ParticleSkin.DIAMOND_DUST -> ParticleShape.DIAMOND
                    ParticleSkin.SUPERNOVA -> if (idx % 2 == 0) ParticleShape.STAR4 else ParticleShape.DIAMOND
                    ParticleSkin.EMERALD_FLORA,
                    ParticleSkin.SOLAR_FLARE,
                    ParticleSkin.RAINBOW_TRAIL,
                    ParticleSkin.COSMIC_SPARK -> ParticleShape.ORB
                }
            }
            val baseGravity = when (particleSkin) {
                ParticleSkin.SAKURA_PETALS -> if (burstEvent.isConfetti) 180f else 110f
                ParticleSkin.EMERALD_FLORA -> if (burstEvent.isConfetti) 200f else 90f
                else -> if (burstEvent.isConfetti) 420f else 240f
            }
            particles.add(
                ActiveParticle(
                    x = burstEvent.origin.x,
                    y = burstEvent.origin.y,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat(),
                    size = if (burstEvent.isConfetti) 7f + rng.nextFloat() * 8f else 4f + rng.nextFloat() * 5.5f,
                    alpha = 1f,
                    life = 0f,
                    maxLife = if (burstEvent.isConfetti) 1.6f + rng.nextFloat() * 0.9f else 0.58f + rng.nextFloat() * 0.36f,
                    color = palette[rng.nextInt(palette.size)],
                    rotation = rng.nextFloat() * 360f,
                    vRot = (rng.nextFloat() - 0.5f) * 360f,
                    shape = shape,
                    gravity = baseGravity
                )
            )
        }
    }

    LaunchedEffect(particles.isNotEmpty()) {
        if (particles.isEmpty()) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (particles.isNotEmpty()) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastNanos = now

            val iterator = particles.listIterator()
            while (iterator.hasNext()) {
                val p = iterator.next()
                val newLife = p.life + dt
                if (newLife >= p.maxLife) {
                    iterator.remove()
                } else {
                    val newVy = p.vy + p.gravity * dt
                    val newX = p.x + p.vx * dt
                    val newY = p.y + newVy * dt
                    val progress = newLife / p.maxLife
                    iterator.set(
                        p.copy(
                            x = newX,
                            y = newY,
                            vy = newVy,
                            life = newLife,
                            alpha = (1f - progress).coerceIn(0f, 1f),
                            rotation = p.rotation + p.vRot * dt
                        )
                    )
                }
            }
            frameTick++
        }
    }

    if (particles.isNotEmpty()) {
        val scratchPath = remember { Path() }
        Canvas(modifier = modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION")
            frameTick
            particles.forEach { p ->
                val col = p.color.copy(alpha = p.alpha)
                val center = Offset(p.x, p.y)
                when (p.shape) {
                    ParticleShape.RECT -> {
                        rotate(p.rotation, pivot = center) {
                            drawRect(
                                color = col,
                                topLeft = Offset(p.x - p.size * 0.5f, p.y - p.size * 0.3f),
                                size = Size(p.size, p.size * 0.6f)
                            )
                        }
                    }
                    ParticleShape.PETAL -> {
                        rotate(p.rotation, pivot = center) {
                            drawOval(
                                color = col,
                                topLeft = Offset(p.x - p.size * 0.7f, p.y - p.size * 0.38f),
                                size = Size(p.size * 1.4f, p.size * 0.76f)
                            )
                        }
                    }
                    ParticleShape.DIAMOND -> {
                        rotate(p.rotation, pivot = center) {
                            scratchPath.apply {
                                reset()
                                moveTo(p.x, p.y - p.size * 1.25f)
                                lineTo(p.x + p.size * 0.85f, p.y)
                                lineTo(p.x, p.y + p.size * 1.25f)
                                lineTo(p.x - p.size * 0.85f, p.y)
                                close()
                            }
                            drawPath(scratchPath, color = col)
                        }
                    }
                    ParticleShape.STAR4 -> {
                        rotate(p.rotation, pivot = center) {
                            val outer = p.size * 1.45f
                            val inner = p.size * 0.42f
                            scratchPath.apply {
                                reset()
                                moveTo(p.x, p.y - outer)
                                lineTo(p.x + inner, p.y - inner)
                                lineTo(p.x + outer, p.y)
                                lineTo(p.x + inner, p.y + inner)
                                lineTo(p.x, p.y + outer)
                                lineTo(p.x - inner, p.y + inner)
                                lineTo(p.x - outer, p.y)
                                lineTo(p.x - inner, p.y - inner)
                                close()
                            }
                            drawPath(scratchPath, color = col)
                        }
                    }
                    ParticleShape.HEART -> {
                        rotate(p.rotation * 0.3f, pivot = center) {
                            val r = p.size * 0.9f
                            drawCircle(color = col, radius = r * 0.52f, center = Offset(p.x - r * 0.42f, p.y - r * 0.2f))
                            drawCircle(color = col, radius = r * 0.52f, center = Offset(p.x + r * 0.42f, p.y - r * 0.2f))
                            scratchPath.apply {
                                reset()
                                moveTo(p.x - r * 0.92f, p.y)
                                lineTo(p.x + r * 0.92f, p.y)
                                lineTo(p.x, p.y + r * 1.15f)
                                close()
                            }
                            drawPath(scratchPath, color = col)
                        }
                    }
                    ParticleShape.RING -> {
                        val expand = 1f + (p.life / p.maxLife) * 2.2f
                        drawCircle(
                            color = col,
                            radius = p.size * expand,
                            center = center,
                            style = Stroke(width = (p.size * 0.32f).coerceAtLeast(1.5f))
                        )
                    }
                    ParticleShape.ORB -> {
                        drawCircle(
                            color = col.copy(alpha = p.alpha * 0.35f),
                            radius = p.size * 1.8f,
                            center = center
                        )
                        drawCircle(
                            color = col,
                            radius = p.size,
                            center = center
                        )
                    }
                }
            }
        }
    }
}

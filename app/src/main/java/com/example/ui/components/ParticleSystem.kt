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
    val isRect: Boolean,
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
            ParticleSkin.DIAMOND_DUST -> listOf(ElectricCyan, Color.White, NeonBlue, Color(0xFFE0B0FF))
            ParticleSkin.COSMIC_SPARK -> listOf(burstEvent.color, GoldBright, ElectricCyan, Color.White)
        }
        repeat(burstEvent.count) {
            val angle = if (burstEvent.isConfetti) {
                (-PI * 0.9 + rng.nextDouble() * PI * 0.8)
            } else {
                rng.nextDouble() * 2.0 * PI
            }
            val speed = if (burstEvent.isConfetti) 220f + rng.nextFloat() * 520f else 110f + rng.nextFloat() * 260f
            particles.add(
                ActiveParticle(
                    x = burstEvent.origin.x,
                    y = burstEvent.origin.y,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat(),
                    size = if (burstEvent.isConfetti) 7f + rng.nextFloat() * 8f else 3.5f + rng.nextFloat() * 5f,
                    alpha = 1f,
                    life = 0f,
                    maxLife = if (burstEvent.isConfetti) 1.6f + rng.nextFloat() * 0.9f else 0.55f + rng.nextFloat() * 0.35f,
                    color = palette[rng.nextInt(palette.size)],
                    rotation = rng.nextFloat() * 360f,
                    vRot = (rng.nextFloat() - 0.5f) * 360f,
                    isRect = burstEvent.isConfetti,
                    gravity = if (burstEvent.isConfetti) 420f else 240f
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
        Canvas(modifier = modifier.fillMaxSize()) {
            // Touch frameTick so Compose redraws smoothly each frame while active
            @Suppress("UNUSED_EXPRESSION")
            frameTick
            particles.forEach { p ->
                val col = p.color.copy(alpha = p.alpha)
                if (p.isRect) {
                    rotate(p.rotation, pivot = Offset(p.x, p.y)) {
                        drawRect(
                            color = col,
                            topLeft = Offset(p.x - p.size * 0.5f, p.y - p.size * 0.3f),
                            size = Size(p.size, p.size * 0.6f)
                        )
                    }
                } else {
                    drawCircle(
                        color = col.copy(alpha = p.alpha * 0.35f),
                        radius = p.size * 1.8f,
                        center = Offset(p.x, p.y)
                    )
                    drawCircle(
                        color = col,
                        radius = p.size,
                        center = Offset(p.x, p.y)
                    )
                }
            }
        }
    }
}

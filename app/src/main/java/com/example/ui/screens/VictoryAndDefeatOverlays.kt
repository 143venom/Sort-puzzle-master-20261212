package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameMode
import com.example.model.ParticleSkin
import com.example.ui.components.ArcadePillButton
import com.example.ui.components.GlassCard
import com.example.ui.components.ParticleBurstEvent
import com.example.ui.components.ParticleOverlay
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldBright
import com.example.ui.theme.HotPink
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PurpleButtonBottom
import com.example.ui.theme.PurpleButtonTop
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.VictorySummary
import kotlinx.coroutines.delay

@Composable
fun VictoryOverlay(
    summary: VictorySummary,
    reducedMotion: Boolean,
    particleSkin: ParticleSkin,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onHome: () -> Unit,
    onClaimDouble: () -> Unit,
    onOpenFlexCard: () -> Unit
) {
    val starScales = remember { List(3) { Animatable(0f) } }
    val chestScale = remember { Animatable(0.4f) }
    var confettiBurst by remember { mutableStateOf<ParticleBurstEvent?>(null) }
    var revealRewards by remember(summary.levelNumber) { mutableStateOf(false) }

    val animCoins by animateIntAsState(
        targetValue = if (revealRewards) summary.coinsEarned else 0,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "victory_coins"
    )
    val animGems by animateIntAsState(
        targetValue = if (revealRewards) summary.gemsEarned else 0,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "victory_gems"
    )
    val animXp by animateIntAsState(
        targetValue = if (revealRewards) summary.xpEarned else 0,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "victory_xp"
    )
    val xpFill by animateFloatAsState(
        targetValue = if (revealRewards) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "victory_xp_bar"
    )

    val rayAngle = if (reducedMotion) 0f else {
        val transition = rememberInfiniteTransition(label = "victory_rays")
        val a by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart),
            label = "ray_rot"
        )
        a
    }

    LaunchedEffect(summary.levelNumber) {
        revealRewards = true
        confettiBurst = ParticleBurstEvent(
            id = System.nanoTime(),
            origin = Offset(540f, 450f),
            color = GoldBright,
            count = 64,
            isConfetti = true
        )
        chestScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        for (i in 0 until summary.starsEarned) {
            delay(160)
            starScales[i].animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 320f))
        }
    }

    val rayPath = remember { Path() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDD0A031D))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        ParticleOverlay(
            burstEvent = confettiBurst,
            particleSkin = particleSkin,
            reducedMotion = reducedMotion
        )

        GlassCard(
            modifier = Modifier
                .widthIn(max = 430.dp)
                .fillMaxWidth(0.94f)
                .padding(vertical = 10.dp),
            borderColor = GoldBright.copy(alpha = 0.85f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Three Animated Gold Stars with Radiant Halos
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    repeat(3) { idx ->
                        val earned = idx < summary.starsEarned
                        val s = if (earned) starScales[idx].value.coerceAtLeast(0.1f) else 0.9f
                        Box(contentAlignment = Alignment.Center) {
                            if (earned) {
                                Canvas(modifier = Modifier.size(if (idx == 1) 70.dp else 54.dp)) {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(GoldBright.copy(alpha = 0.48f), Color.Transparent)
                                        )
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Star ${idx + 1}",
                                tint = if (earned) GoldBright else Color.White.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .size(if (idx == 1) 64.dp else 50.dp)
                                    .scale(s)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Sculpted Purple & Gold Level Complete Ribbon
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF6B1FFF), NeonMagenta, Color(0xFF6B1FFF))))
                        .border(1.8.dp, Color.White.copy(alpha = 0.78f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 26.dp, vertical = 9.dp)
                ) {
                    val ribbonText = when (summary.mode) {
                        GameMode.DAILY_CHALLENGE -> "Daily Trial Complete!"
                        GameMode.WEEKLY_EVENT -> "Weekly Event Complete!"
                        GameMode.BOSS_CHALLENGE -> "Boss Stage ${summary.levelNumber} Clear!"
                        GameMode.CAMPAIGN -> "Level ${summary.levelNumber} Complete!"
                    }
                    Text(
                        text = ribbonText,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = Color.White,
                            fontSize = 20.sp,
                            shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 4f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Your Moves: ${summary.moves}   •   Best: ${summary.bestMoves}",
                    style = MaterialTheme.typography.titleMedium.copy(color = TextSecondary),
                    textAlign = TextAlign.Center
                )

                if (summary.rankedUpTo != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "RANK UP! ${summary.rankedUpTo.title}",
                        style = MaterialTheme.typography.labelLarge.copy(color = EmeraldNeon)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Volumetric Rotating Sunbeams + Detailed 3D Treasure Chest
                Box(
                    modifier = Modifier.size(width = 180.dp, height = 112.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        rayPath.rewind()
                        rayPath.moveTo(center.x, center.y)
                        rayPath.lineTo(center.x - 16f, 0f)
                        rayPath.lineTo(center.x + 16f, 0f)
                        rayPath.close()
                        val rayBrush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, GoldBright.copy(alpha = 0.24f))
                        )
                        rotate(rayAngle, pivot = center) {
                            for (i in 0 until 8) {
                                rotate(i * 45f, pivot = center) {
                                    drawPath(
                                        path = rayPath,
                                        brush = rayBrush
                                    )
                                }
                            }
                        }
                        drawCircle(
                            brush = Brush.radialGradient(listOf(GoldBright.copy(alpha = 0.48f), Color.Transparent)),
                            radius = size.minDimension * 0.56f,
                            center = center
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .size(width = 132.dp, height = 92.dp)
                            .scale(chestScale.value)
                    ) {
                        val w = size.width
                        val h = size.height

                        // Ground shadow under chest
                        drawOval(
                            brush = Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)),
                            topLeft = Offset(w * 0.14f, h * 0.85f),
                            size = Size(w * 0.72f, h * 0.14f)
                        )

                        // Open lid (angled perspective)
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFFFFCA61), Color(0xFFA6520C))),
                            topLeft = Offset(w * 0.18f, h * 0.10f),
                            size = Size(w * 0.64f, h * 0.26f),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                        drawRoundRect(
                            color = GoldBright.copy(alpha = 0.7f),
                            topLeft = Offset(w * 0.18f, h * 0.10f),
                            size = Size(w * 0.64f, h * 0.26f),
                            cornerRadius = CornerRadius(14f, 14f),
                            style = Stroke(width = 2.dp.toPx())
                        )

                        // Warm golden light spill & faceted gems overflowing inside
                        drawOval(
                            brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f), GoldBright.copy(alpha = 0.45f), Color.Transparent)),
                            topLeft = Offset(w * 0.20f, h * 0.28f),
                            size = Size(w * 0.60f, h * 0.24f)
                        )
                        listOf(0.30f, 0.42f, 0.54f, 0.67f, 0.36f, 0.60f).forEachIndexed { idx, xFrac ->
                            val yFrac = if (idx < 4) 0.39f else 0.33f
                            val gColor = when (idx % 3) {
                                0 -> NeonMagenta
                                1 -> ElectricCyan
                                else -> GoldBright
                            }
                            drawCircle(color = gColor, radius = 10f, center = Offset(w * xFrac, h * yFrac))
                            drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 3.5f, center = Offset(w * xFrac - 3f, h * yFrac - 3f))
                        }

                        // Chest base with wooden body & brass rim
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFFE0871E), Color(0xFF6B3107))),
                            topLeft = Offset(w * 0.15f, h * 0.42f),
                            size = Size(w * 0.70f, h * 0.48f),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        // Brass horizontal trim straps
                        drawRect(
                            color = GoldBright,
                            topLeft = Offset(w * 0.24f, h * 0.42f),
                            size = Size(w * 0.08f, h * 0.48f)
                        )
                        drawRect(
                            color = GoldBright,
                            topLeft = Offset(w * 0.68f, h * 0.42f),
                            size = Size(w * 0.08f, h * 0.48f)
                        )
                        drawRoundRect(
                            color = GoldBright,
                            topLeft = Offset(w * 0.15f, h * 0.42f),
                            size = Size(w * 0.70f, h * 0.48f),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = Stroke(width = 2.2.dp.toPx())
                        )
                        // Center lock plate
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFFFFF3A8), GoldBright, GoldAmber)),
                            topLeft = Offset(w * 0.44f, h * 0.52f),
                            size = Size(w * 0.12f, h * 0.20f),
                            cornerRadius = CornerRadius(5f, 5f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Reward Pill Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xBB230C52), Color(0xBB130630))))
                        .border(1.2.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        .padding(vertical = 10.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RewardBadge(Icons.Default.MonetizationOn, "+$animCoins", GoldBright)
                    RewardBadge(Icons.Default.Diamond, "+$animGems", ElectricCyan)
                    RewardBadge(Icons.Default.AutoAwesome, "+$animXp XP", EmeraldNeon)
                }

                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { xpFill },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = GoldBright,
                    trackColor = Color.White.copy(alpha = 0.18f)
                )

                if (!summary.doubleBonusClaimed) {
                    Spacer(modifier = Modifier.height(12.dp))
                    ArcadePillButton(
                        text = "2x Bonus • Watch Ad",
                        onClick = onClaimDouble,
                        icon = Icons.Default.VideoLibrary,
                        height = 46.dp,
                        gradientColors = listOf(EmeraldNeon, EmeraldDark),
                        glowColor = EmeraldNeon,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "victory_double_reward_button"
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                ArcadePillButton(
                    text = if (summary.mode == GameMode.CAMPAIGN || summary.mode == GameMode.BOSS_CHALLENGE) "Next Level" else "Continue",
                    onClick = onNextLevel,
                    icon = Icons.Default.PlayArrow,
                    height = 56.dp,
                    gradientColors = listOf(GoldBright, GoldAmber),
                    glowColor = GoldBright,
                    pulse = !reducedMotion,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "victory_next_button"
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArcadePillButton(
                        text = "Replay",
                        onClick = onReplay,
                        icon = Icons.Default.Refresh,
                        height = 46.dp,
                        compact = true,
                        modifier = Modifier.weight(1f),
                        testTag = "victory_replay_button"
                    )
                    ArcadePillButton(
                        text = "Flex",
                        onClick = onOpenFlexCard,
                        icon = Icons.Default.Share,
                        height = 46.dp,
                        compact = true,
                        gradientColors = listOf(HotPink, Color(0xFF8C148C)),
                        glowColor = HotPink,
                        modifier = Modifier.weight(1f),
                        testTag = "victory_flex_button"
                    )
                    ArcadePillButton(
                        text = "Home",
                        onClick = onHome,
                        icon = Icons.Default.Home,
                        height = 46.dp,
                        compact = true,
                        modifier = Modifier.weight(1f),
                        testTag = "victory_home_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun RewardBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = text, style = MaterialTheme.typography.titleMedium.copy(color = Color.White))
    }
}

@Composable
fun PauseOverlayDialog(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onSettings: () -> Unit,
    onTutorial: () -> Unit,
    onHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC0A031D))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth(0.88f)
                .padding(vertical = 12.dp),
            borderColor = ElectricCyan.copy(alpha = 0.65f)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Game Paused",
                    style = MaterialTheme.typography.headlineMedium.copy(color = Color.White)
                )
                ArcadePillButton(
                    text = "Resume",
                    onClick = onResume,
                    icon = Icons.Default.PlayArrow,
                    gradientColors = listOf(EmeraldNeon, EmeraldDark),
                    glowColor = EmeraldNeon,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_resume_button"
                )
                ArcadePillButton(
                    text = "Restart Level",
                    onClick = onRestart,
                    icon = Icons.Default.Refresh,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_restart_button"
                )
                ArcadePillButton(
                    text = "How to Play",
                    onClick = onTutorial,
                    modifier = Modifier.fillMaxWidth()
                )
                ArcadePillButton(
                    text = "Settings",
                    onClick = onSettings,
                    modifier = Modifier.fillMaxWidth()
                )
                ArcadePillButton(
                    text = "Home",
                    onClick = onHome,
                    icon = Icons.Default.Home,
                    gradientColors = listOf(PurpleButtonTop, PurpleButtonBottom),
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_home_button"
                )
            }
        }
    }
}

@Composable
fun DefeatOverlay(
    levelNumber: Int,
    coins: Int,
    isLoadingRewardedAd: Boolean = false,
    onContinueWithCoins: () -> Unit,
    onContinueWithAd: () -> Unit,
    onRetry: () -> Unit,
    onHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD80A031D))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .widthIn(max = 390.dp)
                .fillMaxWidth(0.9f)
                .padding(vertical = 12.dp),
            borderColor = HotPink.copy(alpha = 0.7f)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Out of Moves!",
                    style = MaterialTheme.typography.headlineMedium.copy(color = HotPink)
                )
                Text(
                    text = "Level $levelNumber reached its move limit. Watch a quick ad or spend Coins for +8 moves!",
                    style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary),
                    textAlign = TextAlign.Center
                )
                ArcadePillButton(
                    text = if (isLoadingRewardedAd) "Loading Ad..." else "Watch Ad (+8 Moves Free)",
                    onClick = onContinueWithAd,
                    enabled = !isLoadingRewardedAd,
                    icon = Icons.Default.VideoLibrary,
                    gradientColors = listOf(EmeraldNeon, EmeraldDark),
                    glowColor = EmeraldNeon,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "defeat_watch_ad_button"
                )
                ArcadePillButton(
                    text = "+8 Moves (80 Coins)",
                    onClick = onContinueWithCoins,
                    enabled = coins >= 80,
                    gradientColors = listOf(GoldBright, GoldAmber),
                    glowColor = GoldBright,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "defeat_continue_button"
                )
                ArcadePillButton(
                    text = "Retry Level",
                    onClick = onRetry,
                    icon = Icons.Default.Refresh,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "defeat_retry_button"
                )
                ArcadePillButton(
                    text = "Back to Home",
                    onClick = onHome,
                    icon = Icons.Default.Home,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

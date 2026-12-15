package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BallSkin
import com.example.model.BoosterType
import com.example.model.GameMode
import com.example.model.ParticleSkin
import com.example.model.PlayerProgress
import com.example.model.TubeSkin
import com.example.ui.components.CurrencyHeaderRow
import com.example.ui.components.GlassTubeView
import com.example.ui.components.ParticleBurstEvent
import com.example.ui.components.ParticleOverlay
import com.example.ui.components.drawGlossy3DBall
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldBright
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PurpleButtonBottom
import com.example.ui.theme.PurpleButtonTop
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.GameplayUiState
import com.example.ui.viewmodel.SessionStatus
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun GameplayScreen(
    state: GameplayUiState,
    progress: PlayerProgress,
    isLoadingRewardedAd: Boolean,
    onTubeTap: (Int) -> Unit,
    onPause: () -> Unit,
    onRestart: () -> Unit,
    onBoosterClick: (BoosterType) -> Unit,
    onConfirmBoosterCoins: () -> Unit,
    onWatchAdForBooster: (BoosterType) -> Unit,
    onDismissBoosterConfirm: () -> Unit,
    onClearToast: () -> Unit,
    onOpenShop: () -> Unit,
    onResume: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTutorial: () -> Unit,
    onNextLevel: () -> Unit,
    onHome: () -> Unit,
    onClaimDoubleReward: () -> Unit,
    onContinueDefeatCoins: () -> Unit,
    onContinueDefeatAd: () -> Unit,
    onOpenFlexCard: () -> Unit
) {
    val ballSkin = BallSkin.entries.firstOrNull { it.id == progress.selectedBallSkin } ?: BallSkin.CLASSIC
    val tubeSkin = TubeSkin.entries.firstOrNull { it.id == progress.selectedTubeSkin } ?: TubeSkin.CRYSTAL_CLEAR
    val particleSkin = ParticleSkin.entries.firstOrNull { it.id == progress.selectedParticleSkin } ?: ParticleSkin.COSMIC_SPARK

    val tubeCenters = remember { mutableStateMapOf<Int, Offset>() }
    var boardOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var currentBurst by remember { mutableStateOf<ParticleBurstEvent?>(null) }
    var computedBallRadiusDp by remember { mutableStateOf(20.dp) }
    var computedTubeHeightDp by remember { mutableStateOf(150.dp) }

    BackHandler(enabled = state.boosterConfirmPrompt != null || state.status == SessionStatus.PLAYING || state.status == SessionStatus.PAUSED) {
        when {
            state.boosterConfirmPrompt != null -> onDismissBoosterConfirm()
            state.status == SessionStatus.PAUSED -> onResume()
            state.status == SessionStatus.PLAYING -> onPause()
        }
    }

    LaunchedEffect(state.dropBurstTick) {
        if (state.dropBurstTick > 0 && state.dropBurstTubeIndex != null) {
            val center = tubeCenters[state.dropBurstTubeIndex]
            if (center != null) {
                val color = state.tubes.getOrNull(state.dropBurstTubeIndex)?.topBall?.color?.primary ?: ElectricCyan
                currentBurst = ParticleBurstEvent(
                    id = System.nanoTime(),
                    origin = center - boardOriginInRoot,
                    color = color,
                    count = 20,
                    isConfetti = false
                )
            }
        }
    }

    LaunchedEffect(state.completedTubeBurstTick) {
        if (state.completedTubeBurstTick > 0 && state.lastCompletedTubeIndex != null) {
            val center = tubeCenters[state.lastCompletedTubeIndex]
            if (center != null) {
                currentBurst = ParticleBurstEvent(
                    id = System.nanoTime(),
                    origin = center - boardOriginInRoot,
                    color = EmeraldNeon,
                    count = 36,
                    isConfetti = true
                )
            }
        }
    }

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(1800)
            onClearToast()
        }
    }

    val flightProgress = remember { Animatable(0f) }
    LaunchedEffect(state.flyingBatch?.id) {
        val batch = state.flyingBatch
        if (batch != null) {
            flightProgress.snapTo(0f)
            flightProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = batch.durationMs.coerceAtLeast(30),
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .onGloballyPositioned { coords -> boardOriginInRoot = coords.positionInRoot() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // TOP SECTION: Tactile 3D Pause, Stars + Level + Moves, Restart
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val pauseBtn: @Composable () -> Unit = {
                    CircleActionIcon(
                        icon = Icons.Default.Pause,
                        contentDescription = "Pause",
                        onClick = onPause,
                        testTag = "gameplay_pause_button"
                    )
                }
                val restartBtn: @Composable () -> Unit = {
                    CircleActionIcon(
                        icon = Icons.Default.Refresh,
                        contentDescription = "Restart",
                        onClick = onRestart,
                        testTag = "gameplay_restart_button"
                    )
                }

                if (progress.settings.leftHandedLayout) restartBtn() else pauseBtn()

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        val projectedStars = when {
                            state.movesCount <= state.levelSpec.parMoves + 3 -> 3
                            state.movesCount <= state.levelSpec.parMoves + 10 -> 2
                            else -> 1
                        }
                        repeat(3) { sIdx ->
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = if (sIdx < projectedStars) GoldBright else Color.White.copy(alpha = 0.25f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Text(
                        text = when (state.levelSpec.mode) {
                            GameMode.DAILY_CHALLENGE -> "Daily Challenge"
                            GameMode.WEEKLY_EVENT -> "Weekly Event"
                            GameMode.BOSS_CHALLENGE -> "Boss Stage ${state.levelSpec.levelNumber}"
                            GameMode.CAMPAIGN -> "Level ${state.levelSpec.levelNumber}"
                        },
                        style = MaterialTheme.typography.headlineMedium.copy(color = Color.White, fontSize = 23.sp)
                    )
                    Text(
                        text = state.levelSpec.tier.title,
                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val moveLabel = if (state.levelSpec.moveLimit != null) {
                            "Moves: ${state.movesCount}/${state.levelSpec.moveLimit}"
                        } else {
                            "Moves: ${state.movesCount}"
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xDD28115B), Color(0xDD140735))))
                                .border(1.2.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = moveLabel,
                                style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontSize = 13.sp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xDD28115B), Color(0xDD140735))))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            val mins = state.elapsedSeconds / 60
                            val secs = state.elapsedSeconds % 60
                            Text(
                                text = String.format("%d:%02d", mins, secs),
                                style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary, fontSize = 12.sp)
                            )
                        }
                    }
                }

                if (progress.settings.leftHandedLayout) pauseBtn() else restartBtn()
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.levelSpec.mechanicsTags.isNotEmpty()) {
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        state.levelSpec.mechanicsTags.take(2).forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(NeonMagenta.copy(alpha = 0.28f))
                                    .border(1.dp, NeonMagenta.copy(alpha = 0.75f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 10.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                CurrencyHeaderRow(
                    coins = progress.coins,
                    gems = progress.gems,
                    keys = progress.keys,
                    onOpenShop = onOpenShop,
                    compact = true
                )
            }

            if (state.chainStreak >= 2) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF451296), NeonMagenta)))
                        .border(1.dp, GoldBright.copy(alpha = 0.78f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "COMBO ×${state.chainStreak}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = GoldBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
            }

            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xEE35147B), Color(0xEE591B9E))))
                        .border(1.2.dp, GoldBright, RoundedCornerShape(999.dp))
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = state.toastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelLarge.copy(color = GoldBright, fontSize = 13.sp)
                    )
                }
            }

            // CENTER SECTION: Adaptive Multi-Row Glass Tube Arena
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                val totalTubes = state.tubes.size.coerceAtLeast(1)
                val rows = when {
                    totalTubes <= 5 -> 1
                    totalTubes >= 13 && maxWidth < 480.dp && maxHeight >= 410.dp -> 3
                    else -> 2
                }
                val rowGroups = remember(totalTubes, rows) {
                    val indices = state.tubes.indices.toList()
                    when (rows) {
                        1 -> listOf(indices)
                        2 -> {
                            val topCount = (totalTubes + 1) / 2
                            listOf(indices.take(topCount), indices.drop(topCount))
                        }
                        else -> {
                            val base = totalTubes / 3
                            val rem = totalTubes % 3
                            val r1 = base + if (rem > 0) 1 else 0
                            val r2 = base + if (rem > 1) 1 else 0
                            listOf(
                                indices.subList(0, r1),
                                indices.subList(r1, r1 + r2),
                                indices.subList(r1 + r2, totalTubes)
                            )
                        }
                    }
                }
                val maxPerRow = (rowGroups.maxOfOrNull { it.size } ?: 1).coerceAtLeast(1)
                val horizGap = when {
                    maxPerRow >= 7 -> 5.dp
                    maxPerRow >= 6 -> 8.dp
                    else -> 13.dp
                }
                val availW = maxWidth - horizGap * (maxPerRow - 1)
                val tubeWidth: Dp = (availW / maxPerRow).coerceIn(34.dp, 76.dp)
                val rowGap = if (rows == 3) 8.dp else 12.dp
                val liftOverhead = 32.dp * rows + rowGap * (rows - 1)
                val availH = ((maxHeight - liftOverhead) / rows).coerceAtLeast(78.dp)
                val tubeHeight: Dp = availH.coerceIn(78.dp, 198.dp)
                computedTubeHeightDp = tubeHeight

                val bodyWidth = tubeWidth * 0.76f
                val innerHeight = (tubeHeight + 32.dp - 39.dp) - 10.dp
                val slotHeight = innerHeight / state.levelSpec.capacity.coerceAtLeast(1)
                computedBallRadiusDp = minOf(bodyWidth * 0.425f, slotHeight * 0.46f).coerceIn(11.dp, 26.dp)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(rowGap, Alignment.CenterVertically)
                ) {
                    rowGroups.forEach { groupIndices ->
                        if (groupIndices.isNotEmpty()) {
                            TubeRow(
                                indices = groupIndices,
                                state = state,
                                ballSkin = ballSkin,
                                tubeSkin = tubeSkin,
                                colorBlindMode = progress.settings.colorBlindMode,
                                reducedMotion = progress.settings.reducedMotion,
                                tubeWidth = tubeWidth,
                                tubeHeight = tubeHeight,
                                spacing = horizGap,
                                onTubePositioned = { idx, coords -> tubeCenters[idx] = coords.boundsInRoot().center },
                                onTubeTap = onTubeTap
                            )
                        }
                    }
                }
            }

            // BOTTOM SECTION: 3D Beveled Boosters Bar
            val hasLocked = state.tubes.any { it.isLocked }
            val hasMystery = state.tubes.any { t -> t.balls.any { it.isMystery } }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BoosterButton(
                    label = "Undo",
                    icon = Icons.AutoMirrored.Filled.Undo,
                    count = progress.boosters[BoosterType.UNDO] ?: 0,
                    coinCost = BoosterType.UNDO.coinPrice,
                    freeRemaining = state.freeUndosRemaining,
                    onClick = { onBoosterClick(BoosterType.UNDO) },
                    modifier = Modifier.weight(1f).testTag("booster_undo")
                )
                BoosterButton(
                    label = "Shuffle",
                    icon = Icons.Default.Shuffle,
                    count = progress.boosters[BoosterType.SHUFFLE] ?: 0,
                    coinCost = BoosterType.SHUFFLE.coinPrice,
                    onClick = { onBoosterClick(BoosterType.SHUFFLE) },
                    modifier = Modifier.weight(1f).testTag("booster_shuffle")
                )
                BoosterButton(
                    label = "Hint",
                    icon = Icons.Default.Lightbulb,
                    count = progress.boosters[BoosterType.HINT] ?: 0,
                    coinCost = BoosterType.HINT.coinPrice,
                    onClick = { onBoosterClick(BoosterType.HINT) },
                    modifier = Modifier.weight(1f).testTag("booster_hint")
                )
                BoosterButton(
                    label = "+Tube",
                    icon = Icons.Default.AddCircleOutline,
                    count = progress.boosters[BoosterType.EXTRA_TUBE] ?: 0,
                    coinCost = BoosterType.EXTRA_TUBE.coinPrice,
                    onClick = { onBoosterClick(BoosterType.EXTRA_TUBE) },
                    modifier = Modifier.weight(1f).testTag("booster_extra_tube")
                )
                if (hasLocked) {
                    BoosterButton(
                        label = "Unlock",
                        icon = Icons.Default.VpnKey,
                        count = progress.boosters[BoosterType.UNLOCK_KEY] ?: 0,
                        coinCost = BoosterType.UNLOCK_KEY.coinPrice,
                        onClick = { onBoosterClick(BoosterType.UNLOCK_KEY) },
                        modifier = Modifier.weight(1f).testTag("booster_unlock_key")
                    )
                } else if (hasMystery) {
                    BoosterButton(
                        label = "Reveal",
                        icon = Icons.Default.Visibility,
                        count = progress.boosters[BoosterType.COLOR_REVEAL] ?: 0,
                        coinCost = BoosterType.COLOR_REVEAL.coinPrice,
                        onClick = { onBoosterClick(BoosterType.COLOR_REVEAL) },
                        modifier = Modifier.weight(1f).testTag("booster_reveal")
                    )
                } else {
                    BoosterButton(
                        label = "2x",
                        icon = Icons.Default.AutoAwesome,
                        count = progress.boosters[BoosterType.DOUBLE_REWARD] ?: 0,
                        coinCost = BoosterType.DOUBLE_REWARD.coinPrice,
                        isActive = state.doubleRewardActive,
                        onClick = { onBoosterClick(BoosterType.DOUBLE_REWARD) },
                        modifier = Modifier.weight(1f).testTag("booster_double")
                    )
                }
            }
        }

        // Curved Hint Guide Arc connecting source -> destination tube
        val hint = state.hintPair
        if (hint != null && state.flyingBatch == null) {
            val fromCenter = tubeCenters[hint.first]
            val toCenter = tubeCenters[hint.second]
            if (fromCenter != null && toCenter != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val rimOffsetPx = ((computedTubeHeightDp + 32.dp) / 2f - 22.dp).toPx()
                    val start = Offset(fromCenter.x - boardOriginInRoot.x, fromCenter.y - boardOriginInRoot.y - rimOffsetPx)
                    val end = Offset(toCenter.x - boardOriginInRoot.x, toCenter.y - boardOriginInRoot.y - rimOffsetPx)
                    val mid = Offset((start.x + end.x) / 2f, minOf(start.y, end.y) - 56.dp.toPx())
                    val arc = Path().apply {
                        moveTo(start.x, start.y)
                        quadraticTo(mid.x, mid.y, end.x, end.y)
                    }
                    drawPath(
                        path = arc,
                        color = GoldBright.copy(alpha = 0.85f),
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                    )
                    drawCircle(color = GoldBright, radius = 6.dp.toPx(), center = end)
                }
            }
        }

        // Cascading multi-ball curved parabolic pour + luminous comet trails & velocity squash/stretch
        val flying = state.flyingBatch
        if (flying != null) {
            val fromCenter = tubeCenters[flying.fromIndex]
            val toCenter = tubeCenters[flying.toIndex]
            if (fromCenter != null && toCenter != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val rimOffsetPx = ((computedTubeHeightDp + 32.dp) / 2f - 20.dp).toPx()
                    val start = Offset(fromCenter.x - boardOriginInRoot.x, fromCenter.y - boardOriginInRoot.y - rimOffsetPx - 12.dp.toPx())
                    val end = Offset(toCenter.x - boardOriginInRoot.x, toCenter.y - boardOriginInRoot.y - rimOffsetPx)
                    val t = flightProgress.value
                    val arcHeight = 82.dp.toPx() + abs(end.x - start.x) * 0.08f

                    fun arcPoint(u: Float): Offset {
                        val px = start.x + (end.x - start.x) * u
                        val py = start.y + (end.y - start.y) * u - sin(u * PI).toFloat() * arcHeight
                        return Offset(px, py)
                    }

                    val ballPx = computedBallRadiusDp.toPx()
                    val orderedTopFirst = flying.balls.asReversed()
                    val count = orderedTopFirst.size
                    val staggerSpan = if (count > 1) 0.36f else 0f
                    val staggerStep = if (count > 1) staggerSpan / (count - 1) else 0f
                    val flightSpan = (1f - staggerSpan).coerceAtLeast(0.45f)

                    orderedTopFirst.forEachIndexed { idx, ball ->
                        val localStart = idx * staggerStep
                        val rawU = ((t - localStart) / flightSpan).coerceIn(0f, 1f)
                        val easedU = rawU * rawU * (3f - 2f * rawU)

                        if (rawU in 0.01f..0.99f && !progress.settings.reducedMotion) {
                            for (step in 3 downTo 1) {
                                val trailU = (easedU - step * 0.07f).coerceAtLeast(0f)
                                val tp = arcPoint(trailU)
                                val alpha = (0.42f - step * 0.10f).coerceAtLeast(0.05f)
                                val rad = (ballPx * (1f - step * 0.18f)).coerceAtLeast(4f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(ball.color.highlight.copy(alpha = alpha), Color.Transparent),
                                        center = tp,
                                        radius = rad * 1.35f
                                    ),
                                    radius = rad * 1.35f,
                                    center = tp
                                )
                            }
                        }

                        val waitOffset = if (rawU <= 0f) Offset(0f, idx * ballPx * 0.45f) else Offset.Zero
                        val dropOffset = if (rawU >= 1f) Offset(0f, (count - 1 - idx) * ballPx * 0.25f) else Offset.Zero
                        val curPos = arcPoint(easedU) + waitOffset + dropOffset
                        val speedFactor = if (rawU in 0.02f..0.98f && !progress.settings.reducedMotion) {
                            sin(easedU * PI).toFloat() * 0.10f
                        } else 0f

                        drawGlossy3DBall(
                            center = curPos,
                            radius = ballPx,
                            ball = ball,
                            skin = ballSkin,
                            colorBlindMode = progress.settings.colorBlindMode,
                            textMeasurer = textMeasurer,
                            scaleX = 1f + speedFactor,
                            scaleY = 1f - speedFactor * 0.85f
                        )
                    }
                }
            }
        }

        ParticleOverlay(
            burstEvent = currentBurst,
            particleSkin = particleSkin,
            reducedMotion = progress.settings.reducedMotion
        )

        if (state.status == SessionStatus.PAUSED) {
            PauseOverlayDialog(
                onResume = onResume,
                onRestart = onRestart,
                onSettings = onOpenSettings,
                onTutorial = onOpenTutorial,
                onHome = onHome
            )
        }

        if (state.status == SessionStatus.VICTORY && state.victorySummary != null) {
            VictoryOverlay(
                summary = state.victorySummary,
                reducedMotion = progress.settings.reducedMotion,
                particleSkin = particleSkin,
                onNextLevel = onNextLevel,
                onReplay = onRestart,
                onHome = onHome,
                onClaimDouble = onClaimDoubleReward,
                onOpenFlexCard = onOpenFlexCard
            )
        }

        if (state.status == SessionStatus.DEFEAT) {
            DefeatOverlay(
                levelNumber = state.levelSpec.levelNumber,
                coins = progress.coins,
                isLoadingRewardedAd = isLoadingRewardedAd,
                onContinueWithCoins = onContinueDefeatCoins,
                onContinueWithAd = onContinueDefeatAd,
                onRetry = onRestart,
                onHome = onHome
            )
        }

        state.boosterConfirmPrompt?.let { booster ->
            val canAffordCoins = progress.coins >= booster.coinPrice
            AlertDialog(
                onDismissRequest = onDismissBoosterConfirm,
                containerColor = Color(0xFF210E4A),
                title = {
                    Text(
                        text = "Activate ${booster.title}",
                        style = MaterialTheme.typography.titleLarge.copy(color = Color.White)
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${booster.description}\n\nYou have 0 ${booster.title} in stock. Watch a short Rewarded Ad for free or use ${booster.coinPrice} Coins.",
                            style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary)
                        )
                        Button(
                            onClick = { onWatchAdForBooster(booster) },
                            enabled = !isLoadingRewardedAd,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldNeon,
                                contentColor = Color(0xFF062916)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("booster_prompt_watch_ad")
                        ) {
                            if (isLoadingRewardedAd) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF062916)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Loading Ad...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Watch Ad (Free)", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = onConfirmBoosterCoins,
                            enabled = canAffordCoins && !isLoadingRewardedAd,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("booster_prompt_spend_coins")
                        ) {
                            Text(
                                text = if (canAffordCoins) "Spend ${booster.coinPrice} Coins" else "Need ${booster.coinPrice} Coins (Have ${progress.coins})",
                                color = if (canAffordCoins) GoldBright else TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = onDismissBoosterConfirm) {
                        Text("Cancel", color = TextSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun TubeRow(
    indices: List<Int>,
    state: GameplayUiState,
    ballSkin: BallSkin,
    tubeSkin: TubeSkin,
    colorBlindMode: Boolean,
    reducedMotion: Boolean,
    tubeWidth: Dp,
    tubeHeight: Dp,
    spacing: Dp,
    onTubePositioned: (Int, LayoutCoordinates) -> Unit,
    onTubeTap: (Int) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom
    ) {
        indices.forEach { idx ->
            val tube = state.tubes[idx]
            val batch = state.flyingBatch
            val hiddenIds = if (batch?.fromIndex == idx) batch.balls.map { it.id }.toSet() else emptySet()
            val isPouringSource = batch?.fromIndex == idx
            val pourSign = if (isPouringSource && batch != null) {
                if (batch.toIndex > batch.fromIndex) 1f else -1f
            } else 0f
            val bounceTick = if (state.dropBurstTubeIndex == idx) state.dropBurstTick else 0
            GlassTubeView(
                tube = tube,
                tubeIndex = idx,
                ballSkin = ballSkin,
                tubeSkin = tubeSkin,
                isSelected = state.selectedTubeIndex == idx,
                isHintSource = state.hintPair?.first == idx,
                isHintTarget = state.hintPair?.second == idx,
                invalidShakeTrigger = if (state.invalidShakeTubeIndex == idx) state.invalidShakeTick else 0,
                dropBounceTrigger = bounceTick,
                hiddenBallIds = hiddenIds,
                isPouringSource = isPouringSource,
                pourDirectionSign = pourSign,
                colorBlindMode = colorBlindMode,
                tubeWidth = tubeWidth,
                tubeHeight = tubeHeight,
                reducedMotion = reducedMotion,
                onPositioned = { coords -> onTubePositioned(idx, coords) },
                onClick = { onTubeTap(idx) }
            )
        }
    }
}

@Composable
private fun CircleActionIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = 0.6f), label = "circle_scale")

    Box(
        modifier = Modifier
            .testTag(testTag)
            .scale(scale)
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .shadow(8.dp, CircleShape, ambientColor = ElectricCyan.copy(alpha = 0.45f))
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(PurpleButtonTop, PurpleButtonBottom)))
            .border(
                1.6.dp,
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.25f))),
                CircleShape
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun BoosterButton(
    label: String,
    icon: ImageVector,
    count: Int,
    coinCost: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    freeRemaining: Int = 0
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = 0.6f), label = "booster_scale")
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .height(66.dp)
    ) {
        // Extruded bottom lip for 3D arcade tactile depth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 4.dp)
                .clip(shape)
                .background(if (isActive) Color(0xFF054B25) else Color(0xFF28095C))
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 3.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        if (isActive) listOf(EmeraldNeon, EmeraldDark)
                        else listOf(PurpleButtonTop, PurpleButtonBottom)
                    )
                )
                .drawWithContent {
                    drawContent()
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.34f), Color.Transparent)),
                        topLeft = Offset(size.width * 0.08f, 2.dp.toPx()),
                        size = Size(size.width * 0.84f, size.height * 0.38f),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
                .border(
                    1.4.dp,
                    if (isActive) GoldBright else Color.White.copy(alpha = 0.55f),
                    shape
                )
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(horizontal = 2.dp, vertical = 5.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 10.5.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Floating Free / Count / Coin+Ad Badge
        val badgeText = when {
            freeRemaining > 0 -> "FREE"
            count > 0 -> count.toString()
            else -> "${coinCost}c"
        }
        val badgeBg = when {
            freeRemaining > 0 -> EmeraldNeon
            count > 0 -> Color(0xFFFF2E55)
            else -> GoldBright
        }
        val badgeFg = when {
            freeRemaining > 0 -> Color(0xFF042614)
            count > 0 -> Color.White
            else -> Color.Black
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(999.dp))
                .background(badgeBg)
                .border(1.2.dp, Color.White, RoundedCornerShape(999.dp))
                .padding(horizontal = 5.dp, vertical = 1.dp)
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = badgeFg,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
        }
    }
}

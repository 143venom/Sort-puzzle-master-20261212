package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AvatarOption
import com.example.model.BallColor
import com.example.model.BallItem
import com.example.model.BallSkin
import com.example.model.FrameOption
import com.example.model.PlayerProgress
import com.example.model.TubeSkin
import com.example.model.TubeState
import com.example.ui.components.ArcadePillButton
import com.example.ui.components.CosmicBrandLogo
import com.example.ui.components.CurrencyHeaderRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTubeView
import com.example.ui.components.drawGlossy3DBall
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldBright
import com.example.ui.theme.HotPink
import com.example.ui.theme.LocalGamePalette
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    reducedMotion: Boolean,
    onContinue: () -> Unit
) {
    val textMeasurer = rememberTextMeasurer()
    LaunchedEffect(Unit) {
        delay(1800)
        onContinue()
    }

    val floatAnim = if (reducedMotion) 0f else {
        val transition = rememberInfiniteTransition(label = "splash_orbs")
        val v by transition.animateFloat(
            initialValue = -14f,
            targetValue = 14f,
            animationSpec = infiniteRepeatable(tween(2100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "orb_dy"
        )
        v
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val orbs = listOf(
                Triple(Offset(size.width * 0.16f, size.height * 0.18f + floatAnim), 40f, BallColor.RUBY),
                Triple(Offset(size.width * 0.86f, size.height * 0.24f - floatAnim), 36f, BallColor.SAPPHIRE),
                Triple(Offset(size.width * 0.14f, size.height * 0.62f - floatAnim), 44f, BallColor.EMERALD),
                Triple(Offset(size.width * 0.85f, size.height * 0.56f + floatAnim), 48f, BallColor.GOLD),
                Triple(Offset(size.width * 0.50f, size.height * 0.86f + floatAnim * 0.6f), 28f, BallColor.MAGENTA)
            )
            orbs.forEach { (pos, r, color) ->
                drawGlossy3DBall(
                    center = pos,
                    radius = r,
                    ball = BallItem(0L, color),
                    skin = BallSkin.NEON,
                    colorBlindMode = false,
                    textMeasurer = textMeasurer
                )
            }
        }

        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CosmicBrandLogo(reducedMotion = reducedMotion)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Sort  •  Solve  •  Relax",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = TextSecondary,
                    shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 2f), 4f)
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(34.dp))
            ArcadePillButton(
                text = "Tap to Enter",
                onClick = onContinue,
                icon = Icons.Default.PlayArrow,
                gradientColors = listOf(GoldBright, GoldAmber),
                glowColor = GoldBright,
                pulse = !reducedMotion,
                modifier = Modifier.fillMaxWidth(0.78f),
                testTag = "splash_enter_button"
            )
        }
    }
}

@Composable
fun HomeScreen(
    progress: PlayerProgress,
    dailyRewardReady: Boolean,
    unclaimedQuestCount: Int = 0,
    onPlayClick: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenColorLab: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenBossArena: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val palette = LocalGamePalette.current
    val scroll = rememberScrollState()
    val avatar = AvatarOption.entries.firstOrNull { it.id == progress.selectedAvatar } ?: AvatarOption.COSMIC_KID
    val frame = FrameOption.entries.firstOrNull { it.id == progress.selectedFrame } ?: FrameOption.DEFAULT
    val ballSkin = BallSkin.entries.firstOrNull { it.id == progress.selectedBallSkin } ?: BallSkin.CLASSIC
    val tubeSkin = TubeSkin.entries.firstOrNull { it.id == progress.selectedTubeSkin } ?: TubeSkin.CRYSTAL_CLEAR

    val frameBrush = when (frame) {
        FrameOption.NEON_CYAN -> Brush.linearGradient(listOf(ElectricCyan, Color(0xFF0066FF)))
        FrameOption.ROYAL_GOLD -> Brush.linearGradient(listOf(GoldBright, GoldAmber))
        FrameOption.PRISM_AURA -> Brush.linearGradient(listOf(HotPink, GoldBright, ElectricCyan))
        FrameOption.DEFAULT -> Brush.linearGradient(listOf(NeonMagenta, Color(0xFF6A1BFF)))
    }

    val showcaseTubes = listOf(
        TubeState(
            id = 0,
            capacity = 4,
            balls = listOf(
                BallItem(1, BallColor.AMETHYST),
                BallItem(2, BallColor.GOLD),
                BallItem(3, BallColor.EMERALD),
                BallItem(4, BallColor.CYAN)
            )
        ),
        TubeState(
            id = 1,
            capacity = 4,
            balls = listOf(
                BallItem(5, BallColor.RUBY),
                BallItem(6, BallColor.RUBY),
                BallItem(7, BallColor.RUBY),
                BallItem(8, BallColor.RUBY)
            )
        ),
        TubeState(
            id = 2,
            capacity = 4,
            balls = listOf(
                BallItem(9, BallColor.SAPPHIRE),
                BallItem(10, BallColor.MAGENTA),
                BallItem(11, BallColor.GOLD)
            )
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Player HUD Row: Player Rank Pill + Settings
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .testTag("home_avatar_button")
                    .shadow(8.dp, RoundedCornerShape(999.dp), ambientColor = ElectricCyan.copy(alpha = 0.4f))
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xDD2A1163), Color(0xDD150738))))
                    .border(1.5.dp, ElectricCyan.copy(alpha = 0.72f), RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenProfile)
                    .padding(end = 14.dp, start = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(frameBrush)
                        .padding(2.5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1D0A48)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = avatar.emoji, fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "${progress.playerName} • Lv. ${progress.playerLevel}",
                        style = MaterialTheme.typography.labelLarge.copy(color = GoldBright, fontSize = 13.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = progress.rankTitle.title,
                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary, fontSize = 11.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .testTag("home_settings_button")
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xDD37167B), Color(0xDD1C0948))))
                    .border(1.2.dp, Color.White.copy(alpha = 0.45f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        CurrencyHeaderRow(
            coins = progress.coins,
            gems = progress.gems,
            keys = progress.keys,
            onOpenShop = onOpenShop,
            compact = false
        )

        Spacer(modifier = Modifier.height(10.dp))

        CosmicBrandLogo(reducedMotion = progress.settings.reducedMotion)

        Spacer(modifier = Modifier.height(12.dp))

        // Live 3D Showcase on Glowing Cosmic Island Pedestal
        GlassCard(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            borderColor = palette.accentPrimary.copy(alpha = 0.65f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                // Cosmic glowing pedestal disk behind/beneath tubes
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(164.dp)
                ) {
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.accentPrimary.copy(alpha = 0.28f), palette.accentSecondary.copy(alpha = 0.12f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.78f),
                            radius = size.width * 0.44f
                        ),
                        topLeft = Offset(size.width * 0.08f, size.height * 0.65f),
                        size = Size(size.width * 0.84f, size.height * 0.28f)
                    )
                    drawOval(
                        brush = Brush.verticalGradient(listOf(Color(0xFF4F22A8), Color(0xFF1F0A4F))),
                        topLeft = Offset(size.width * 0.14f, size.height * 0.76f),
                        size = Size(size.width * 0.72f, size.height * 0.16f)
                    )
                    drawOval(
                        color = ElectricCyan.copy(alpha = 0.55f),
                        topLeft = Offset(size.width * 0.14f, size.height * 0.76f),
                        size = Size(size.width * 0.72f, size.height * 0.16f),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        showcaseTubes.forEachIndexed { idx, tube ->
                            GlassTubeView(
                                tube = tube,
                                tubeIndex = idx,
                                ballSkin = ballSkin,
                                tubeSkin = tubeSkin,
                                isSelected = idx == 2,
                                isHintSource = false,
                                isHintTarget = false,
                                invalidShakeTrigger = 0,
                                hiddenBallIds = emptySet(),
                                colorBlindMode = progress.settings.colorBlindMode,
                                reducedMotion = progress.settings.reducedMotion,
                                tubeWidth = 54.dp,
                                tubeHeight = 132.dp,
                                onClick = onPlayClick
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val comboSegment = if (progress.bestComboStreak >= 2) "  •  Best ×${progress.bestComboStreak}" else ""
                    Text(
                        text = "Stage ${progress.currentLevel}  •  ${progress.totalStars} ★  •  ${progress.streakCount}d Streak$comboSegment",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Primary Animated Play Button with Sheen Sweep
        ArcadePillButton(
            text = "PLAY  LEVEL ${progress.currentLevel}",
            onClick = onPlayClick,
            icon = Icons.Default.PlayArrow,
            height = 64.dp,
            gradientColors = listOf(palette.playStart, palette.playEnd),
            glowColor = palette.playStart,
            pulse = !progress.settings.reducedMotion,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            testTag = "home_play_button"
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 3D Beveled Feature Tiles (Daily Challenge, Boss Arena, Shop)
        Row(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val dailyBadge = when {
                unclaimedQuestCount > 0 && dailyRewardReady -> "${unclaimedQuestCount + 1}"
                unclaimedQuestCount > 0 -> unclaimedQuestCount.toString()
                dailyRewardReady -> "!"
                else -> null
            }
            HomeFeatureTile(
                title = "Daily &\nQuests",
                badgeText = dailyBadge,
                icon = Icons.Default.CalendarMonth,
                gradient = listOf(NeonBlue, Color(0xFF1744CC)),
                onClick = onOpenDaily,
                modifier = Modifier.weight(1f).testTag("home_daily_tile")
            )
            HomeFeatureTile(
                title = "Boss\nArena",
                badgeText = "HOT",
                icon = Icons.Default.Whatshot,
                gradient = listOf(HotPink, Color(0xFF9C1394)),
                onClick = onOpenBossArena,
                modifier = Modifier.weight(1f).testTag("home_boss_tile")
            )
            HomeFeatureTile(
                title = "Cosmic\nShop",
                badgeText = null,
                icon = Icons.Default.ShoppingBag,
                gradient = listOf(GoldBright, Color(0xFFD96400)),
                onClick = onOpenShop,
                modifier = Modifier.weight(1f).testTag("home_shop_tile")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SecondaryQuickChip(
                label = "Color Lab",
                icon = Icons.Default.Palette,
                tint = NeonMagenta,
                onClick = onOpenColorLab,
                modifier = Modifier.weight(1f).testTag("home_color_lab_chip")
            )
            SecondaryQuickChip(
                label = "Awards",
                icon = Icons.Default.EmojiEvents,
                tint = GoldBright,
                onClick = onOpenAchievements,
                modifier = Modifier.weight(1f).testTag("home_awards_chip")
            )
            SecondaryQuickChip(
                label = "Rules",
                icon = Icons.AutoMirrored.Filled.HelpOutline,
                tint = ElectricCyan,
                onClick = onOpenTutorial,
                modifier = Modifier.weight(1f).testTag("home_tutorial_chip")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun HomeFeatureTile(
    title: String,
    badgeText: String?,
    icon: ImageVector,
    gradient: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, spring(dampingRatio = 0.6f), label = "tile_scale")
    val shape = RoundedCornerShape(20.dp)
    val lipColor = lerp(gradient.last(), Color.Black, 0.45f)

    Box(
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .height(98.dp)
            .shadow(10.dp, shape, ambientColor = gradient.first().copy(alpha = 0.5f))
    ) {
        // 3D Bottom Lip
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 5.dp)
                .clip(shape)
                .background(lipColor)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 4.dp)
                .clip(shape)
                .background(Brush.verticalGradient(gradient))
                .drawWithContent {
                    drawContent()
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.36f), Color.Transparent)),
                        topLeft = Offset(size.width * 0.06f, 2.dp.toPx()),
                        size = Size(size.width * 0.88f, size.height * 0.36f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                }
                .border(1.6.dp, Color.White.copy(alpha = 0.62f), shape)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White,
                        lineHeight = 13.sp,
                        shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 1.5f), 2f)
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }

        if (badgeText != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFFF244C))
                    .border(1.2.dp, Color.White, RoundedCornerShape(999.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 10.sp)
                )
            }
        }
    }
}

@Composable
private fun SecondaryQuickChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(50.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontSize = 13.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DifficultyTier
import com.example.model.PlayerProgress
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldBright
import com.example.ui.theme.HotPink
import com.example.ui.theme.PurpleButtonBottom
import com.example.ui.theme.PurpleButtonTop
import com.example.ui.theme.TextSecondary

@Composable
fun LevelMapScreen(
    progress: PlayerProgress,
    onBack: () -> Unit,
    onSelectLevel: (Int) -> Unit,
    onOpenBossArena: () -> Unit
) {
    val currentTier = DifficultyTier.forLevel(progress.currentLevel)
    var selectedTier by remember(progress.currentLevel) { mutableStateOf(currentTier) }
    val pageSize = 50
    val totalPages = ((selectedTier.maxLevel - selectedTier.minLevel + 1) + pageSize - 1) / pageSize
    var pageIndex by remember(selectedTier) {
        val offset = (progress.currentLevel - selectedTier.minLevel).coerceAtLeast(0)
        mutableIntStateOf(if (progress.currentLevel in selectedTier.minLevel..selectedTier.maxLevel) offset / pageSize else 0)
    }

    val startLevel = selectedTier.minLevel + pageIndex * pageSize
    val endLevel = (startLevel + pageSize - 1).coerceAtMost(selectedTier.maxLevel)
    val levelsInPage = (startLevel..endLevel).toList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .testTag("level_map_back")
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(PurpleButtonTop, PurpleButtonBottom)))
                    .border(1.2.dp, Color.White.copy(alpha = 0.45f), CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = "Select Level",
                style = MaterialTheme.typography.headlineMedium.copy(color = Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xDD2B125E), Color(0xDD150738))))
                    .border(1.2.dp, GoldBright.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${progress.totalStars}",
                        style = MaterialTheme.typography.labelLarge.copy(color = GoldBright, fontSize = 13.sp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Difficulty Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Easy" to DifficultyTier.NOVICE, "Medium" to DifficultyTier.BEGINNER_NO_MORE, "Hard" to DifficultyTier.SORTING_RESEARCHER, "Expert" to DifficultyTier.PUZZLE_EXPERT)
                .forEach { (label, targetTier) ->
                    val active = selectedTier.shortTab == label
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (active) Brush.verticalGradient(listOf(EmeraldNeon, EmeraldDark))
                                else Brush.verticalGradient(listOf(PurpleButtonTop, PurpleButtonBottom))
                            )
                            .border(1.2.dp, if (active) Color.White else Color.White.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                            .clickable {
                                selectedTier = targetTier
                                pageIndex = 0
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontSize = 13.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DifficultyTier.entries.forEach { tier ->
                val isSelected = tier == selectedTier
                val tierColor = Color(tier.accentHex)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) tierColor.copy(alpha = 0.32f) else Color(0x881A0B3B))
                        .border(1.2.dp, if (isSelected) tierColor else Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .clickable {
                            selectedTier = tier
                            pageIndex = 0
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = tier.title,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isSelected) Color.White else TextSecondary,
                                fontSize = 11.sp
                            )
                        )
                        Text(
                            text = "${tier.minLevel}–${tier.maxLevel}",
                            style = MaterialTheme.typography.labelSmall.copy(color = tierColor, fontSize = 10.sp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = { if (pageIndex > 0) pageIndex-- },
                enabled = pageIndex > 0
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous page",
                    tint = if (pageIndex > 0) Color.White else Color.White.copy(alpha = 0.3f)
                )
            }
            Text(
                text = "Levels $startLevel – $endLevel",
                style = MaterialTheme.typography.titleMedium.copy(color = ElectricCyan)
            )
            IconButton(
                onClick = { if (pageIndex < totalPages - 1) pageIndex++ },
                enabled = pageIndex < totalPages - 1
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next page",
                    tint = if (pageIndex < totalPages - 1) Color.White else Color.White.copy(alpha = 0.3f)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(levelsInPage.size, key = { levelsInPage[it] }) { idx ->
                val lvl = levelsInPage[idx]
                val stars = progress.completedLevelStars[lvl] ?: 0
                val isCompleted = stars > 0
                val isCurrent = lvl == progress.currentLevel
                val isUnlocked = lvl <= progress.currentLevel
                val isBoss = lvl % 25 == 0

                LevelTileCard(
                    level = lvl,
                    stars = stars,
                    isCompleted = isCompleted,
                    isCurrent = isCurrent,
                    isUnlocked = isUnlocked,
                    isBoss = isBoss,
                    reducedMotion = progress.settings.reducedMotion,
                    onClick = { if (isUnlocked) onSelectLevel(lvl) }
                )
            }
        }

        val nextMilestone = ((progress.completedLevelsCount / 50) + 1) * 50
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .clickable(onClick = onOpenBossArena),
            borderColor = GoldBright.copy(alpha = 0.65f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GoldBright, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Complete $nextMilestone levels for next milestone! Tap for Boss Arena.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                        maxLines = 2
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = GoldBright)
            }
        }
    }
}

@Composable
private fun LevelTileCard(
    level: Int,
    stars: Int,
    isCompleted: Boolean,
    isCurrent: Boolean,
    isUnlocked: Boolean,
    isBoss: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit
) {
    val pulseScale = if (isCurrent && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "cur_lvl_pulse")
        val s by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "cur_scale"
        )
        s
    } else 1f

    val shape = RoundedCornerShape(14.dp)
    val bgBrush = when {
        isCurrent -> Brush.verticalGradient(listOf(Color(0xFFFFF08A), GoldBright, GoldAmber))
        isCompleted -> Brush.verticalGradient(listOf(EmeraldNeon, EmeraldDark))
        else -> Brush.verticalGradient(listOf(Color(0xFF321770), Color(0xFF1A0940)))
    }
    val borderColor = when {
        isCurrent -> Color.White
        isBoss && isUnlocked -> HotPink
        isCompleted -> Color(0xFF9EFFCA)
        else -> Color(0x44FFFFFF)
    }

    Box(
        modifier = Modifier
            .aspectRatio(0.92f)
            .scale(pulseScale)
            .testTag("level_tile_$level")
            .shadow(if (isCurrent) 10.dp else 4.dp, shape, ambientColor = if (isCurrent) GoldBright else Color.Black)
            .clip(shape)
            .background(bgBrush)
            .drawWithContent {
                drawContent()
                if (isUnlocked) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.34f), Color.Transparent)),
                        topLeft = Offset(2f, 2f),
                        size = Size(size.width - 4f, size.height * 0.36f),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
            .border(if (isCurrent) 2.4.dp else 1.2.dp, borderColor, shape)
            .clickable(enabled = isUnlocked, onClick = onClick)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (isBoss) {
                Icon(
                    imageVector = Icons.Default.Whatshot,
                    contentDescription = "Boss Level",
                    tint = if (isCurrent) Color(0xFF7A0026) else HotPink,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = level.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = if (isCurrent) Color(0xFF210B4F) else Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (level >= 1000) 13.sp else 16.sp
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            if (!isUnlocked) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Locked",
                    tint = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    repeat(3) { s ->
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = if (s < stars) GoldBright else Color.Black.copy(alpha = 0.25f),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }
    }
}

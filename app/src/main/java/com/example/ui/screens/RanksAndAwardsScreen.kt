package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CatalogData
import com.example.model.PlayerProgress
import com.example.ui.components.ArcadePillButton
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldBright
import com.example.ui.theme.PurpleButtonBottom
import com.example.ui.theme.PurpleButtonTop
import com.example.ui.theme.TextSecondary

@Composable
fun RanksAndAwardsScreen(
    progress: PlayerProgress,
    initialTab: Int = 0,
    hasBottomBar: Boolean = false,
    onBack: () -> Unit,
    onClaimAchievement: (String) -> Unit
) {
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Achievements", "Leaderboard", "Statistics")
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .then(if (!hasBottomBar) Modifier.navigationBarsPadding() else Modifier)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .testTag("ranks_back")
                        .minimumInteractiveComponentSize()
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0xAA29125E))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Ranks & Awards",
                    style = MaterialTheme.typography.titleLarge.copy(color = Color.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${progress.unlockedAchievements.size}/${CatalogData.achievements.size}",
                style = MaterialTheme.typography.labelLarge.copy(color = GoldBright)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tabs.forEachIndexed { idx, title ->
                val active = tab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (active) Brush.horizontalGradient(listOf(ElectricCyan, Color(0xFF0077CC)))
                            else Brush.verticalGradient(listOf(PurpleButtonTop, PurpleButtonBottom))
                        )
                        .clickable { tab = idx }
                        .padding(horizontal = 4.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontSize = 12.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
                0 -> {
                    CatalogData.achievements.forEach { def ->
                        val cur = CatalogData.achievementProgress(def, progress)
                        val completed = cur >= def.target
                        val claimed = def.id in progress.claimedAchievements
                        val frac = (cur.toFloat() / def.target.toFloat()).coerceIn(0f, 1f)

                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = if (completed && !claimed) GoldBright else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(if (completed) GoldBright.copy(alpha = 0.25f) else Color(0x44FFFFFF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (claimed) Icons.Default.CheckCircle else Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = if (completed) GoldBright else TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(def.title, style = MaterialTheme.typography.titleMedium.copy(color = Color.White))
                                    Text(def.description, style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = if (completed) EmeraldNeon else ElectricCyan,
                                        trackColor = Color.White.copy(alpha = 0.16f)
                                    )
                                    Text(
                                        text = "$cur / ${def.target}   •   Reward: +${def.coinReward}c, +${def.gemReward}g",
                                        style = MaterialTheme.typography.labelSmall.copy(color = GoldBright, fontSize = 10.sp)
                                    )
                                }
                                if (completed && !claimed) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    ArcadePillButton(
                                        text = "Claim",
                                        onClick = { onClaimAchievement(def.id) },
                                        height = 38.dp,
                                        compact = true,
                                        gradientColors = listOf(EmeraldNeon, EmeraldDark),
                                        glowColor = EmeraldNeon
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // Explicit local/demo notice per spec
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = ElectricCyan.copy(alpha = 0.65f)) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = ElectricCyan)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Offline Circuit Leaderboard: Compete against AI rival star milestones with your live local rank.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                            )
                        }
                    }

                    val entries = remember(progress.totalStars, progress.currentLevel, progress.playerName, progress.selectedAvatar) {
                        CatalogData.buildLocalDemoLeaderboard(progress)
                    }
                    entries.forEach { entry ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = if (entry.isPlayer) GoldBright else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${entry.rank}",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        color = if (entry.rank <= 3) GoldBright else TextSecondary,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.width(38.dp)
                                )
                                Text(text = entry.avatarEmoji, fontSize = 24.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.name,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = if (entry.isPlayer) GoldBright else Color.White
                                        )
                                    )
                                    Text(
                                        text = "${entry.rankTitle}  •  Stage ${entry.level}",
                                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("${entry.stars}", style = MaterialTheme.typography.titleMedium.copy(color = Color.White))
                                }
                            }
                        }
                    }
                }
                else -> {
                    val s = progress.stats
                    val winRate = if (s.gamesPlayed > 0) "${(s.gamesWon * 100 / s.gamesPlayed)}%" else "0%"
                    val statRows = listOf(
                        "Current Campaign Level" to "Level ${progress.currentLevel} / 5,000",
                        "Player Rank" to "${progress.rankTitle.title} (Lv. ${progress.playerLevel})",
                        "Total Stars Earned" to "${progress.totalStars} ★",
                        "Games Played" to "${s.gamesPlayed}",
                        "Levels Won" to "${s.gamesWon} ($winRate Win Rate)",
                        "Total Ball Moves" to "${s.totalMoves}",
                        "Tubes Completed" to "${s.tubesCompleted}",
                        "Perfect 3-Star Clears" to "${s.perfectWins}",
                        "No-Undo Clears" to "${s.noUndoWins}",
                        "Mystery Balls Revealed" to "${s.mysteryRevealed}",
                        "Boss Puzzles Cleared" to "${s.bossWins}",
                        "Fastest Clear" to (s.fastestWinSeconds?.let { "${it}s" } ?: "—")
                    )
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            statRows.forEach { (label, value) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary),
                                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                                    )
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.titleMedium.copy(color = GoldBright),
                                        textAlign = TextAlign.End
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

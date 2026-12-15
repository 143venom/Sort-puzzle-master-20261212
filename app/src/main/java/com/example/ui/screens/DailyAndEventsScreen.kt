package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.AdRemoteConfig
import com.example.engine.CatalogData
import com.example.model.PlayerProgress
import com.example.ui.components.ArcadePillButton
import com.example.ui.components.GlassCard
import com.example.ui.components.NativeAdCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldBright
import com.example.ui.theme.HotPink
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.TextSecondary

@Composable
fun DailyAndEventsScreen(
    progress: PlayerProgress,
    todayDateKey: String,
    weekKey: String,
    dailyRewardReady: Boolean,
    adConfig: AdRemoteConfig,
    sdksInitialized: Boolean,
    onBack: () -> Unit,
    onClaimDailyReward: () -> Unit,
    onClaimDailyQuest: (String) -> Unit,
    onPlayDailyChallenge: () -> Unit,
    onPlayWeeklyEvent: () -> Unit,
    onPlayBossChallenge: (Int) -> Unit
) {
    val scroll = rememberScrollState()
    val dailyDone = todayDateKey in progress.completedDailyChallenges
    val weeklyDone = weekKey in progress.completedWeeklyEvents
    val activeDayInCycle = progress.claimedRewardDayIndex % CatalogData.dailyRewardsCalendar.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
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
                        .testTag("daily_back")
                        .minimumInteractiveComponentSize()
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0xAA29125E))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Challenges & Events",
                    style = MaterialTheme.typography.titleLarge.copy(color = Color.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xAA29125E))
                    .border(1.dp, GoldBright.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("${progress.streakCount}d Streak", style = MaterialTheme.typography.labelLarge.copy(color = GoldBright, fontSize = 12.sp))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 7-Day Daily Login Reward Calendar
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = GoldBright.copy(alpha = 0.55f)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Login Rewards", style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
                        Text("7-Day Cycle", style = MaterialTheme.typography.labelSmall.copy(color = GoldBright))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CatalogData.dailyRewardsCalendar.forEachIndexed { idx, day ->
                            val isPast = idx < activeDayInCycle
                            val isToday = idx == activeDayInCycle
                            val shape = RoundedCornerShape(12.dp)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(shape)
                                    .background(
                                        when {
                                            isToday && dailyRewardReady -> GoldBright.copy(alpha = 0.25f)
                                            isPast -> EmeraldNeon.copy(alpha = 0.2f)
                                            else -> Color(0x88160836)
                                        }
                                    )
                                    .border(
                                        1.2.dp,
                                        when {
                                            isToday -> GoldBright
                                            isPast -> EmeraldNeon
                                            else -> Color.White.copy(alpha = 0.2f)
                                        },
                                        shape
                                    )
                                    .padding(vertical = 8.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("D${day.day}", style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 10.sp), maxLines = 1, softWrap = false)
                                Spacer(modifier = Modifier.height(3.dp))
                                if (isPast) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Claimed", tint = EmeraldNeon, modifier = Modifier.size(16.dp))
                                } else {
                                    Text("${day.coins}c", style = MaterialTheme.typography.labelSmall.copy(color = GoldBright, fontSize = 9.5.sp), textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
                                    Text("+${day.gems}g", style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontSize = 9.sp), maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    ArcadePillButton(
                        text = if (dailyRewardReady) "Claim Today's Reward" else "Claimed Today",
                        onClick = onClaimDailyReward,
                        enabled = dailyRewardReady,
                        height = 46.dp,
                        gradientColors = listOf(GoldBright, GoldAmber),
                        glowColor = GoldBright,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "claim_daily_reward_button"
                    )
                }
            }

            // Daily Quests & Combo Missions
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = EmeraldNeon.copy(alpha = 0.55f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Quests", style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
                        if (progress.bestComboStreak >= 2) {
                            Text(
                                text = "Best Combo: ×${progress.bestComboStreak}",
                                style = MaterialTheme.typography.labelSmall.copy(color = GoldBright)
                            )
                        }
                    }

                    CatalogData.dailyQuests.forEach { quest ->
                        val cur = CatalogData.dailyQuestProgress(quest, progress, todayDateKey)
                        val claimed = progress.questDate == todayDateKey && quest.id in progress.claimedDailyQuests
                        val readyToClaim = cur >= quest.target && !claimed
                        val frac = (cur.toFloat() / quest.target.toFloat()).coerceIn(0f, 1f)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x88160836))
                                .border(
                                    1.dp,
                                    if (readyToClaim) EmeraldNeon.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.14f),
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${quest.title} ($cur/${quest.target})",
                                    style = MaterialTheme.typography.titleSmall.copy(color = Color.White)
                                )
                                Text(
                                    text = "${quest.description}  •  +${quest.coinReward}c +${quest.gemReward}g +${quest.xpReward} XP",
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary, fontSize = 11.5.sp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { frac },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = if (claimed || readyToClaim) EmeraldNeon else ElectricCyan,
                                    trackColor = Color.White.copy(alpha = 0.16f)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            ArcadePillButton(
                                text = when {
                                    claimed -> "Done"
                                    readyToClaim -> "Claim"
                                    else -> "$cur/${quest.target}"
                                },
                                onClick = { if (readyToClaim) onClaimDailyQuest(quest.id) },
                                enabled = readyToClaim,
                                height = 40.dp,
                                compact = true,
                                gradientColors = if (readyToClaim) listOf(EmeraldNeon, EmeraldDark) else listOf(Color(0xFF47376B), Color(0xFF2B1E4A)),
                                glowColor = if (readyToClaim) EmeraldNeon else Color.Transparent,
                                testTag = "claim_quest_${quest.id}"
                            )
                        }
                    }
                }
            }

            // Daily Puzzle Challenge
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = NeonBlue.copy(alpha = 0.7f)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Cosmic Trial", style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
                            Text("Verified puzzle with Mystery Balls & Move Limit • $todayDateKey", style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary))
                        }
                        if (dailyDone) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = EmeraldNeon)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    ArcadePillButton(
                        text = if (dailyDone) "Replay Daily Puzzle" else "Play Daily Puzzle",
                        onClick = onPlayDailyChallenge,
                        icon = Icons.Default.PlayArrow,
                        height = 48.dp,
                        gradientColors = listOf(ElectricCyan, Color(0xFF006BD6)),
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "play_daily_challenge_button"
                    )
                }
            }

            // Weekly Event: Weekend Nebula Blitz
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = HotPink.copy(alpha = 0.7f)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Whatshot, contentDescription = null, tint = HotPink, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Weekly Event: Nebula Blitz", style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
                            Text("Special Boss Layout • Locked Tube + Frozen Balls • Bonus Gems!", style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary))
                        }
                        if (weeklyDone) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = EmeraldNeon)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    ArcadePillButton(
                        text = if (weeklyDone) "Replay Weekly Event" else "Enter Weekly Event",
                        onClick = onPlayWeeklyEvent,
                        icon = Icons.Default.PlayArrow,
                        height = 48.dp,
                        gradientColors = listOf(HotPink, Color(0xFF8C148C)),
                        glowColor = HotPink,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "play_weekly_event_button"
                    )
                }
            }

            // Special Boss Arena (Campaign-gated Boss Stages)
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = GoldBright.copy(alpha = 0.6f)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Special Boss Arena", style = MaterialTheme.typography.titleLarge.copy(color = GoldBright))
                    Text(
                        text = "Complete required campaign stages to unlock each high-stakes Boss Puzzle (${progress.completedLevelsCount} completed).",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CatalogData.bossChallenges.chunked(2).forEach { pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                pair.forEach { boss ->
                                    val unlocked = CatalogData.isBossUnlocked(boss.index, progress)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        ArcadePillButton(
                                            text = boss.title,
                                            icon = if (unlocked) Icons.Default.Whatshot else Icons.Default.Lock,
                                            onClick = { onPlayBossChallenge(boss.index) },
                                            height = 44.dp,
                                            compact = true,
                                            gradientColors = if (unlocked) {
                                                listOf(GoldBright, Color(0xFFD65100))
                                            } else {
                                                listOf(Color(0xFF47376B), Color(0xFF2B1E4A))
                                            },
                                            glowColor = if (unlocked) GoldBright else Color.Transparent,
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "boss_arena_${boss.index}"
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = if (unlocked) {
                                                "Unlocked • Ready!"
                                            } else {
                                                "Req: ${progress.completedLevelsCount}/${boss.requiredCompletedLevels} levels"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (unlocked) EmeraldNeon else TextSecondary,
                                                fontSize = 10.sp
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            NativeAdCard(
                config = adConfig,
                sdksInitialized = sdksInitialized,
                adsRemoved = progress.adsRemoved,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

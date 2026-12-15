package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AvatarOption
import com.example.model.FrameOption
import com.example.model.PlayerProgress
import com.example.model.RankTitle
import com.example.model.ThemePack
import com.example.ui.components.ArcadePillButton
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldBright
import com.example.ui.theme.HotPink
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.VictorySummary

@Composable
fun ProfileScreen(
    progress: PlayerProgress,
    onBack: () -> Unit,
    onUpdateName: (String) -> Unit,
    onSelectOrBuyAvatar: (AvatarOption) -> Unit,
    onSelectOrBuyFrame: (FrameOption) -> Unit,
    onOpenFlexCard: () -> Unit
) {
    val scroll = rememberScrollState()
    var showEditName by remember { mutableStateOf(false) }
    var draftName by remember(progress.playerName) { mutableStateOf(progress.playerName) }
    val avatar = AvatarOption.entries.firstOrNull { it.id == progress.selectedAvatar } ?: AvatarOption.COSMIC_KID
    val frame = FrameOption.entries.firstOrNull { it.id == progress.selectedFrame } ?: FrameOption.DEFAULT

    val frameBrush = when (frame) {
        FrameOption.NEON_CYAN -> Brush.linearGradient(listOf(ElectricCyan, Color(0xFF0066FF)))
        FrameOption.ROYAL_GOLD -> Brush.linearGradient(listOf(GoldBright, GoldAmber))
        FrameOption.PRISM_AURA -> Brush.linearGradient(listOf(HotPink, GoldBright, ElectricCyan))
        FrameOption.DEFAULT -> Brush.linearGradient(listOf(NeonMagenta, Color(0xFF6A1BFF)))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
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
                        .testTag("profile_back")
                        .minimumInteractiveComponentSize()
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0xAA29125E))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Player Identity",
                    style = MaterialTheme.typography.titleLarge.copy(color = Color.White),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            ArcadePillButton(
                text = "Flex Card",
                onClick = onOpenFlexCard,
                icon = Icons.Default.Share,
                height = 40.dp,
                compact = true,
                gradientColors = listOf(HotPink, Color(0xFF9C1394))
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Identity Hero Card
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = ElectricCyan.copy(alpha = 0.6f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .background(frameBrush)
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1F0B4A)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = avatar.emoji, fontSize = 42.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = progress.playerName,
                            style = MaterialTheme.typography.headlineMedium.copy(color = Color.White)
                        )
                        IconButton(onClick = { showEditName = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Name", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = "${progress.rankTitle.title}  •  Level ${progress.playerLevel}",
                        style = MaterialTheme.typography.titleMedium.copy(color = GoldBright)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress.xpProgressInLevel },
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = EmeraldNeon,
                        trackColor = Color.White.copy(alpha = 0.18f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${progress.xp} XP  •  ${progress.totalStars} Stars  •  Stage ${progress.currentLevel}",
                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary)
                    )
                }
            }

            // Avatars
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Custom Avatars", style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AvatarOption.entries.chunked(3).forEach { rowOptions ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowOptions.forEach { opt ->
                                    val owned = opt.id in progress.ownedAvatars
                                    val selected = opt.id == progress.selectedAvatar
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (selected) ElectricCyan.copy(alpha = 0.25f) else Color(0x88160836))
                                            .border(1.2.dp, if (selected) GoldBright else Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                            .clickable { onSelectOrBuyAvatar(opt) }
                                            .padding(vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(opt.emoji, fontSize = 26.sp)
                                        Text(
                                            text = if (selected) "On" else if (owned) "Owned" else "${opt.gemPrice}g",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (selected) EmeraldNeon else GoldBright,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Profile Frames
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Profile Frames", style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FrameOption.entries.chunked(2).forEach { rowFrames ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowFrames.forEach { opt ->
                                    val owned = opt.id in progress.ownedFrames
                                    val selected = opt.id == progress.selectedFrame
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (selected) GoldBright.copy(alpha = 0.2f) else Color(0x88160836))
                                            .border(1.2.dp, if (selected) GoldBright else Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                            .clickable { onSelectOrBuyFrame(opt) }
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = opt.title,
                                            style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontSize = 12.sp),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (selected) "Active" else if (owned) "Owned" else "${opt.gemPrice}g",
                                            style = MaterialTheme.typography.labelSmall.copy(color = if (selected) EmeraldNeon else GoldBright, fontSize = 11.sp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // All 10 Unlockable Rank Titles
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Rank Title Ladder", style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
                    RankTitle.entries.forEach { rank ->
                        val unlocked = progress.xp >= rank.minXp
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (unlocked) EmeraldNeon else Color.White.copy(alpha = 0.22f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = rank.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = if (unlocked) Color.White else TextSecondary
                                    )
                                )
                            }
                            Text("${rank.minXp} XP", style = MaterialTheme.typography.labelSmall.copy(color = GoldBright))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            containerColor = Color(0xFF210E4A),
            title = { Text("Edit Player Name", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    label = { Text("Cosmic Handle") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateName(draftName)
                    showEditName = false
                }) {
                    Text("Save", color = GoldBright)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun FlexCardScreen(
    progress: PlayerProgress,
    latestSummary: VictorySummary?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val avatar = AvatarOption.entries.firstOrNull { it.id == progress.selectedAvatar } ?: AvatarOption.COSMIC_KID
    val theme = ThemePack.entries.firstOrNull { it.id == progress.selectedTheme } ?: ThemePack.COSMIC_NEON
    val hasClear = latestSummary != null || progress.completedLevelStars.isNotEmpty()
    val lvl = latestSummary?.levelNumber
        ?: progress.completedLevelStars.keys.maxOrNull()
        ?: progress.currentLevel
    val moves = latestSummary?.moves ?: progress.bestMovesPerLevel[lvl]
    val stars = latestSummary?.starsEarned ?: progress.completedLevelStars[lvl] ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xAA29125E))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text("Flex Mode Result Card", style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = GoldBright
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color(0xAA3A127A), Color(0xAA160638))))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("COLOR SORT MASTER 2026", style = MaterialTheme.typography.labelLarge.copy(color = ElectricCyan, letterSpacing = 1.5.sp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(avatar.emoji, fontSize = 52.sp)
                    Text(progress.playerName, style = MaterialTheme.typography.headlineMedium.copy(color = Color.White))
                    Text(progress.rankTitle.title, style = MaterialTheme.typography.titleMedium.copy(color = GoldBright))
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) { idx ->
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = if (idx < stars) GoldBright else Color.White.copy(alpha = 0.25f),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (hasClear) "Level $lvl Cleared" else "Ready for Stage $lvl",
                        style = MaterialTheme.typography.displaySmall.copy(color = Color.White),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (hasClear) {
                            "${moves?.let { "Moves: $it  •  " } ?: ""}Theme: ${theme.title}"
                        } else {
                            "Theme: ${theme.title}  •  Clear a level to lock a run"
                        },
                        style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "${progress.streakCount}d Streak  •  ${progress.totalStars} ★ Total",
                        style = MaterialTheme.typography.labelLarge.copy(color = EmeraldNeon)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            ArcadePillButton(
                text = "Share Flex Card",
                onClick = {
                    val shareText = if (hasClear) {
                        "I cleared Level $lvl in Color Sort Master 2026${moves?.let { " in $it moves" } ?: ""} with $stars★! Rank: ${progress.rankTitle.title} (${theme.title} theme)."
                    } else {
                        "I'm playing Color Sort Master 2026 as ${progress.rankTitle.title} (${theme.title} theme)!"
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(intent, "Share Flex Card"))
                    }
                },
                icon = Icons.Default.Share,
                gradientColors = listOf(GoldBright, GoldAmber),
                glowColor = GoldBright,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

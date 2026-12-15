package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.GameSettings
import com.example.ui.components.ArcadePillButton
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldBright
import com.example.ui.theme.HotPink
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: GameSettings,
    adSyncStatus: String,
    waterfallSummary: String,
    rtdbUnitsSummary: String,
    isPrivacyOptionsRequired: Boolean,
    onBack: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenPrivacyOptions: () -> Unit,
    onRefreshAdConfig: () -> Unit,
    onResetProgress: () -> Unit
) {
    val scroll = rememberScrollState()
    var showResetConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .testTag("settings_back")
                    .minimumInteractiveComponentSize()
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xAA29125E))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Settings & Accessibility", style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Audio Settings
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Audio", style = MaterialTheme.typography.titleLarge.copy(color = ElectricCyan))
                    SettingSwitchRow("Background Music", settings.musicEnabled) { checked ->
                        onUpdateSettings { it.copy(musicEnabled = checked) }
                    }
                    Text("Music Volume: ${(settings.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary))
                    Slider(
                        value = settings.musicVolume,
                        onValueChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } },
                        colors = SliderDefaults.colors(thumbColor = GoldBright, activeTrackColor = ElectricCyan)
                    )
                    SettingSwitchRow("Sound Effects", settings.sfxEnabled) { checked ->
                        onUpdateSettings { it.copy(sfxEnabled = checked) }
                    }
                    Text("SFX Volume: ${(settings.sfxVolume * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary))
                    Slider(
                        value = settings.sfxVolume,
                        onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } },
                        colors = SliderDefaults.colors(thumbColor = GoldBright, activeTrackColor = EmeraldNeon)
                    )
                }
            }

            // Accessibility & Controls
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Accessibility & Controls", style = MaterialTheme.typography.titleLarge.copy(color = ElectricCyan))
                    SettingSwitchRow("Color Blind Symbols", settings.colorBlindMode) { checked ->
                        onUpdateSettings { it.copy(colorBlindMode = checked) }
                    }
                    SettingSwitchRow("Reduced Motion", settings.reducedMotion) { checked ->
                        onUpdateSettings { it.copy(reducedMotion = checked) }
                    }
                    SettingSwitchRow("Haptic Feedback", settings.hapticsEnabled) { checked ->
                        onUpdateSettings { it.copy(hapticsEnabled = checked) }
                    }
                    SettingSwitchRow("Left-Handed Top Bar", settings.leftHandedLayout) { checked ->
                        onUpdateSettings { it.copy(leftHandedLayout = checked) }
                    }
                }
            }

            // Privacy, Ad Consent & Remote Mediation Status (Play Console Compliance)
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Privacy & Ad Mediation", style = MaterialTheme.typography.titleLarge.copy(color = ElectricCyan))
                    Text(
                        text = "Networks: $waterfallSummary\nConfig Status: $adSyncStatus\n$rtdbUnitsSummary",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                    )
                    if (isPrivacyOptionsRequired) {
                        ArcadePillButton(
                            text = "Privacy & Ad Consent Options",
                            onClick = onOpenPrivacyOptions,
                            icon = Icons.Default.PrivacyTip,
                            gradientColors = listOf(EmeraldNeon, EmeraldDark),
                            glowColor = EmeraldNeon,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "settings_privacy_options_button"
                        )
                    }
                    ArcadePillButton(
                        text = "Sync Live Ad Units",
                        onClick = onRefreshAdConfig,
                        icon = Icons.Default.Refresh,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "settings_sync_ads_button"
                    )
                }
            }

            // Tutorial, About & Reset
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ArcadePillButton(
                        text = "How to Play & Mechanics Guide",
                        onClick = onOpenTutorial,
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Privacy & Data Notice: Puzzle progress is stored locally on your device. Ad units sync from Firebase Realtime Database, and ads are served via Google AdMob, Meta Audience Network, and Unity Ads according to your consent choices.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                    )
                    ArcadePillButton(
                        text = "Reset All Progress",
                        onClick = { showResetConfirm = true },
                        icon = Icons.Default.DeleteForever,
                        gradientColors = listOf(HotPink, Color(0xFF8C0D38)),
                        glowColor = HotPink,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "settings_reset_button"
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = Color(0xFF210E4A),
            title = { Text("Reset Progress?", color = HotPink) },
            text = {
                Text(
                    "This clears all completed levels, stars, skins, coins, gems, and stats back to Level 1.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onResetProgress()
                }) {
                    Text("Reset Everything", color = HotPink)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = EmeraldNeon)
        )
    }
}

@Composable
fun TutorialScreen(onBack: () -> Unit) {
    val scroll = rememberScrollState()
    val rules = listOf(
        "Basic Sorting" to "Tap a tube to lift the top ball, then tap an empty tube or a tube whose top ball is the same color.",
        "Complete Tubes" to "Fill a glass tube with matching balls of one color to seal it with a glowing emerald crown!",
        "Mystery Balls (?)" to "Hidden balls reveal their true color automatically once you remove the balls above them (or use Color Reveal).",
        "Locked Tubes" to "Locked glass tubes automatically unlock after you complete 1 tube—or tap them with a Key anytime!",
        "Frozen Balls" to "Icy spheres stay locked in place until you complete a tube or make 4 moves to thaw them.",
        "Bonus Tubes & Move Limits" to "Some advanced stages cap total moves or grant an extra Bonus Tube mid-level after 2 completions!",
        "Boss Puzzles" to "Every 25th level and Boss Arena features multi-mechanic challenges and extra Gem rewards."
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .testTag("tutorial_back")
                    .minimumInteractiveComponentSize()
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xAA29125E))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("How to Play", style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            rules.forEach { (title, desc) ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium.copy(color = GoldBright))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(desc, style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        ArcadePillButton(
            text = "Got It!",
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

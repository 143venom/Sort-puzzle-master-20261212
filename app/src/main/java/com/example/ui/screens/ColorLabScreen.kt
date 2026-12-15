package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BallColor
import com.example.model.BallItem
import com.example.model.BallSkin
import com.example.model.ParticleSkin
import com.example.model.PlayerProgress
import com.example.model.Rarity
import com.example.model.ThemePack
import com.example.model.TubeSkin
import com.example.model.TubeState
import com.example.ui.components.ArcadePillButton
import com.example.ui.components.CurrencyHeaderRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTubeView
import com.example.ui.components.drawGlossy3DBall
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GamePalettes
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldBright
import com.example.ui.theme.PurpleButtonBottom
import com.example.ui.theme.PurpleButtonTop
import com.example.ui.theme.TextSecondary

@Composable
fun ColorLabScreen(
    progress: PlayerProgress,
    onBack: () -> Unit,
    onOpenShop: () -> Unit,
    onSelectBallSkin: (BallSkin) -> Unit,
    onSelectTubeSkin: (TubeSkin) -> Unit,
    onSelectTheme: (ThemePack) -> Unit,
    onSelectParticleSkin: (ParticleSkin) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Ball Skins", "Tube Skins", "Themes", "Effects")
    val textMeasurer = rememberTextMeasurer()

    val currentBallSkin = BallSkin.entries.firstOrNull { it.id == progress.selectedBallSkin } ?: BallSkin.CLASSIC
    val currentTubeSkin = TubeSkin.entries.firstOrNull { it.id == progress.selectedTubeSkin } ?: TubeSkin.CRYSTAL_CLEAR
    val currentTheme = ThemePack.entries.firstOrNull { it.id == progress.selectedTheme } ?: ThemePack.COSMIC_NEON
    val currentParticle = ParticleSkin.entries.firstOrNull { it.id == progress.selectedParticleSkin } ?: ParticleSkin.COSMIC_SPARK

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .testTag("color_lab_back")
                    .minimumInteractiveComponentSize()
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xAA29125E))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Icon(Icons.Default.Palette, contentDescription = null, tint = GoldBright, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Color Lab",
                style = MaterialTheme.typography.headlineMedium.copy(color = Color.White, fontSize = 22.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Dedicated Wallet Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x88160738))
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CurrencyHeaderRow(
                coins = progress.coins,
                gems = progress.gems,
                keys = progress.keys,
                onOpenShop = onOpenShop,
                compact = false
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tab Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val active = idx == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (active) Brush.horizontalGradient(listOf(Color(0xFF9C27FF), ElectricCyan))
                            else Brush.verticalGradient(listOf(PurpleButtonTop, PurpleButtonBottom))
                        )
                        .border(1.dp, if (active) Color.White else Color.White.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                        .clickable { selectedTab = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 11.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Grid of Skins / Themes
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 84.dp),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (selectedTab) {
                0 -> items(BallSkin.entries) { skin ->
                    val owned = skin.id in progress.ownedBallSkins
                    val equipped = skin.id == progress.selectedBallSkin
                    SkinGridCard(
                        title = skin.title,
                        rarity = skin.rarity,
                        owned = owned,
                        equipped = equipped,
                        priceLabel = "${skin.coinPrice}c",
                        onClick = { onSelectBallSkin(skin) }
                    ) {
                        Canvas(modifier = Modifier.size(46.dp)) {
                            drawGlossy3DBall(
                                center = center,
                                radius = size.minDimension * 0.42f,
                                ball = BallItem(1L, BallColor.SAPPHIRE),
                                skin = skin,
                                colorBlindMode = false,
                                textMeasurer = textMeasurer
                            )
                        }
                    }
                }
                1 -> items(TubeSkin.entries) { skin ->
                    val owned = skin.id in progress.ownedTubeSkins
                    val equipped = skin.id == progress.selectedTubeSkin
                    SkinGridCard(
                        title = skin.title,
                        rarity = skin.rarity,
                        owned = owned,
                        equipped = equipped,
                        priceLabel = "${skin.coinPrice}c",
                        onClick = { onSelectTubeSkin(skin) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 24.dp, height = 46.dp)
                                .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp, topStart = 4.dp, topEnd = 4.dp))
                                .background(Color(0x55180A3D))
                                .border(
                                    2.dp,
                                    when (skin) {
                                        TubeSkin.GOLDEN_FLASK -> GoldBright
                                        TubeSkin.NEON_RIM -> ElectricCyan
                                        TubeSkin.CYBER_LAB -> Color(0xFFFF38B8)
                                        TubeSkin.AURORA_PRISM -> EmeraldNeon
                                        TubeSkin.FROSTED_ICE -> Color(0xFFB3F3FF)
                                        TubeSkin.CRYSTAL_CLEAR -> Color.White.copy(alpha = 0.7f)
                                    },
                                    RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp, topStart = 4.dp, topEnd = 4.dp)
                                )
                        )
                    }
                }
                2 -> items(ThemePack.entries) { pack ->
                    val owned = pack.id in progress.ownedThemes
                    val equipped = pack.id == progress.selectedTheme
                    val pPalette = GamePalettes.byId(pack.id)
                    SkinGridCard(
                        title = pack.title,
                        rarity = pack.rarity,
                        owned = owned,
                        equipped = equipped,
                        priceLabel = "${pack.gemPrice}g",
                        onClick = { onSelectTheme(pack) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(pPalette.bgMid, pPalette.accentPrimary, pPalette.accentSecondary)))
                                .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                        )
                    }
                }
                else -> items(ParticleSkin.entries) { eff ->
                    val owned = eff.id in progress.ownedParticleSkins
                    val equipped = eff.id == progress.selectedParticleSkin
                    SkinGridCard(
                        title = eff.title,
                        rarity = eff.rarity,
                        owned = owned,
                        equipped = equipped,
                        priceLabel = "${eff.gemPrice}g",
                        onClick = { onSelectParticleSkin(eff) }
                    ) {
                        Canvas(modifier = Modifier.size(44.dp)) {
                            val cols = listOf(GoldBright, ElectricCyan, Color(0xFFFF38B8), EmeraldNeon)
                            repeat(6) { idx ->
                                val angle = idx * 60f * (Math.PI / 180.0)
                                drawCircle(
                                    color = cols[idx % cols.size],
                                    radius = 5f,
                                    center = androidx.compose.ui.geometry.Offset(
                                        center.x + (kotlin.math.cos(angle) * 14f).toFloat(),
                                        center.y + (kotlin.math.sin(angle) * 14f).toFloat()
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom Live Preview Card
        var previewSelected by remember { mutableStateOf(true) }
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = ElectricCyan.copy(alpha = 0.55f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val previewTube = remember {
                    TubeState(
                        id = 0,
                        capacity = 4,
                        balls = listOf(
                            BallItem(1, BallColor.AMETHYST),
                            BallItem(2, BallColor.GOLD),
                            BallItem(3, BallColor.EMERALD),
                            BallItem(4, BallColor.CYAN)
                        )
                    )
                }
                GlassTubeView(
                    tube = previewTube,
                    tubeIndex = 0,
                    ballSkin = currentBallSkin,
                    tubeSkin = currentTubeSkin,
                    isSelected = previewSelected,
                    isHintSource = false,
                    isHintTarget = false,
                    invalidShakeTrigger = 0,
                    hiddenTopBallId = null,
                    colorBlindMode = progress.settings.colorBlindMode,
                    tubeWidth = 52.dp,
                    tubeHeight = 122.dp,
                    reducedMotion = progress.settings.reducedMotion,
                    onClick = { previewSelected = !previewSelected }
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val activeTitle = when (selectedTab) {
                        0 -> "${currentBallSkin.title} Balls"
                        1 -> "${currentTubeSkin.title} Tubes"
                        2 -> "${currentTheme.title} Theme"
                        else -> "${currentParticle.title} FX"
                    }
                    val activeDesc = when (selectedTab) {
                        0 -> currentBallSkin.description
                        1 -> currentTubeSkin.description
                        2 -> currentTheme.description
                        else -> currentParticle.description
                    }
                    val activeRarity = when (selectedTab) {
                        0 -> currentBallSkin.rarity
                        1 -> currentTubeSkin.rarity
                        2 -> currentTheme.rarity
                        else -> currentParticle.rarity
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = activeTitle,
                            style = MaterialTheme.typography.titleLarge.copy(color = Color.White),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        val rColor = Color(activeRarity.badgeColor)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(rColor.copy(alpha = 0.22f))
                                .border(1.dp, rColor.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = activeRarity.label,
                                style = MaterialTheme.typography.labelSmall.copy(color = rColor, fontSize = 10.sp)
                            )
                        }
                    }
                    Text(
                        text = activeDesc,
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.horizontalGradient(listOf(EmeraldNeon.copy(alpha = 0.25f), EmeraldDark.copy(alpha = 0.45f))))
                            .border(1.2.dp, EmeraldNeon, RoundedCornerShape(999.dp))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldNeon, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Currently Equipped",
                            style = MaterialTheme.typography.labelLarge.copy(color = EmeraldNeon, fontSize = 12.sp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkinGridCard(
    title: String,
    rarity: Rarity,
    owned: Boolean,
    equipped: Boolean,
    priceLabel: String,
    onClick: () -> Unit,
    preview: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val rarityColor = Color(rarity.badgeColor)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xDD2F146D), Color(0xDD17073A))
                )
            )
            .border(
                width = if (equipped) 2.2.dp else 1.2.dp,
                brush = Brush.verticalGradient(
                    if (equipped) listOf(GoldBright, GoldAmber)
                    else listOf(Color.White.copy(alpha = 0.42f), rarityColor.copy(alpha = 0.6f))
                ),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.height(50.dp), contentAlignment = Alignment.Center) {
                preview()
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 11.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (equipped) "Active" else if (owned) "Owned" else priceLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = when {
                        equipped -> EmeraldNeon
                        owned -> ElectricCyan
                        else -> GoldBright
                    },
                    fontSize = 10.sp
                )
            )
        }
        if (equipped) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Equipped",
                tint = EmeraldNeon,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(16.dp)
            )
        } else if (!owned) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Locked",
                tint = GoldAmber,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(14.dp)
            )
        }
    }
}

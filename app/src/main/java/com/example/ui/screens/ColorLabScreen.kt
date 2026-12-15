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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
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
import com.example.ui.components.CurrencyHeaderRow
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTubeView
import com.example.ui.components.ParticleBurstEvent
import com.example.ui.components.ParticleOverlay
import com.example.ui.components.drawGlossy3DBall
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GamePalettes
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.GoldBright
import com.example.ui.theme.HotPink
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PurpleButtonBottom
import com.example.ui.theme.PurpleButtonTop
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin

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
    val tabs = listOf("Balls", "Tubes", "Themes", "Effects")
    val textMeasurer = rememberTextMeasurer()

    val currentBallSkin = BallSkin.entries.firstOrNull { it.id == progress.selectedBallSkin } ?: BallSkin.CLASSIC
    val currentTubeSkin = TubeSkin.entries.firstOrNull { it.id == progress.selectedTubeSkin } ?: TubeSkin.CRYSTAL_CLEAR
    val currentTheme = ThemePack.entries.firstOrNull { it.id == progress.selectedTheme } ?: ThemePack.COSMIC_NEON
    val currentParticle = ParticleSkin.entries.firstOrNull { it.id == progress.selectedParticleSkin } ?: ParticleSkin.COSMIC_SPARK

    val ownedTotal = remember(progress) {
        BallSkin.entries.count { it.id in progress.ownedBallSkins } +
            TubeSkin.entries.count { it.id in progress.ownedTubeSkins } +
            ThemePack.entries.count { it.id in progress.ownedThemes } +
            ParticleSkin.entries.count { it.id in progress.ownedParticleSkins }
    }
    val catalogTotal = BallSkin.entries.size + TubeSkin.entries.size + ThemePack.entries.size + ParticleSkin.entries.size

    var rootTopLeft by remember { mutableStateOf(Offset.Zero) }
    var previewTubeCenterInRoot by remember { mutableStateOf<Offset?>(null) }
    var burstSeq by remember { mutableLongStateOf(1L) }
    var previewBurst by remember { mutableStateOf<ParticleBurstEvent?>(null) }

    fun triggerPreviewFx(confetti: Boolean = false) {
        val origin = previewTubeCenterInRoot?.let { it - rootTopLeft } ?: Offset(180f, 920f)
        burstSeq += 1L
        previewBurst = ParticleBurstEvent(
            id = burstSeq,
            origin = origin,
            color = GamePalettes.byId(currentTheme.id).accentPrimary,
            count = if (confetti) 34 else 22,
            isConfetti = confetti
        )
    }

    LaunchedEffect(currentParticle.id) {
        if (previewTubeCenterInRoot != null) {
            triggerPreviewFx(confetti = false)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootTopLeft = coords.positionInRoot()
            }
    ) {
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
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x88241154))
                        .border(1.dp, GoldBright.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$ownedTotal / $catalogTotal",
                        style = MaterialTheme.typography.labelMedium.copy(color = GoldBright, fontSize = 11.sp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Dedicated Wallet Bar + Collection Progress
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x88160738))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                Spacer(modifier = Modifier.height(6.dp))
                val fraction = (ownedTotal.toFloat() / catalogTotal.coerceAtLeast(1)).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Collection",
                        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary, fontSize = 10.sp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction.coerceAtLeast(0.04f))
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(GoldBright, ElectricCyan, EmeraldNeon)))
                        )
                    }
                    Text(
                        text = "${(fraction * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(color = EmeraldNeon, fontSize = 10.sp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tab Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    val active = idx == selectedTab
                    val countBadge = when (idx) {
                        0 -> BallSkin.entries.size
                        1 -> TubeSkin.entries.size
                        2 -> ThemePack.entries.size
                        else -> ParticleSkin.entries.size
                    }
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
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$label ($countBadge)",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 10.5.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Grid of Skins / Themes / Effects
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 86.dp),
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
                            TubeSkinThumbnail(skin = skin)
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
                                    .border(1.5.dp, Color.White.copy(alpha = 0.78f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(pPalette.buttonGoldStart)
                                )
                            }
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
                            onClick = {
                                onSelectParticleSkin(eff)
                                triggerPreviewFx(confetti = false)
                            }
                        ) {
                            ParticleSkinThumbnail(eff = eff)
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
                    Box(
                        modifier = Modifier.onGloballyPositioned { coords ->
                            val topLeft = coords.positionInRoot()
                            previewTubeCenterInRoot = Offset(
                                topLeft.x + coords.size.width * 0.5f,
                                topLeft.y + coords.size.height * 0.35f
                            )
                        }
                    ) {
                        GlassTubeView(
                            tube = previewTube,
                            tubeIndex = 0,
                            ballSkin = currentBallSkin,
                            tubeSkin = currentTubeSkin,
                            isSelected = previewSelected,
                            isHintSource = false,
                            isHintTarget = false,
                            invalidShakeTrigger = 0,
                            hiddenBallIds = emptySet(),
                            colorBlindMode = progress.settings.colorBlindMode,
                            tubeWidth = 52.dp,
                            tubeHeight = 122.dp,
                            reducedMotion = progress.settings.reducedMotion,
                            onClick = {
                                previewSelected = !previewSelected
                                triggerPreviewFx(confetti = false)
                            }
                        )
                    }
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.horizontalGradient(listOf(EmeraldNeon.copy(alpha = 0.25f), EmeraldDark.copy(alpha = 0.45f))))
                                    .border(1.2.dp, EmeraldNeon, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldNeon, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Equipped",
                                    style = MaterialTheme.typography.labelLarge.copy(color = EmeraldNeon, fontSize = 11.sp),
                                    maxLines = 1
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .testTag("color_lab_test_fx")
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.horizontalGradient(listOf(NeonMagenta.copy(alpha = 0.35f), ElectricCyan.copy(alpha = 0.35f))))
                                    .border(1.2.dp, ElectricCyan, RoundedCornerShape(999.dp))
                                    .clickable { triggerPreviewFx(confetti = true) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "Test particle effect", tint = GoldBright, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Test FX",
                                    style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontSize = 11.sp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        ParticleOverlay(
            burstEvent = previewBurst,
            particleSkin = currentParticle,
            reducedMotion = progress.settings.reducedMotion,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun TubeSkinThumbnail(skin: TubeSkin) {
    val shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp, topStart = 4.dp, topEnd = 4.dp)
    val rimBrush = when (skin) {
        TubeSkin.CRYSTAL_CLEAR -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.35f)))
        TubeSkin.NEON_RIM -> Brush.verticalGradient(listOf(ElectricCyan, NeonMagenta))
        TubeSkin.ROSE_QUARTZ -> Brush.verticalGradient(listOf(Color(0xFFFFD1E8), Color(0xFFFF5E99)))
        TubeSkin.FROSTED_ICE -> Brush.verticalGradient(listOf(Color(0xFFE0FCFF), Color(0xFF8BE2FF)))
        TubeSkin.BAMBOO_ZEN -> Brush.verticalGradient(listOf(Color(0xFF9DF763), EmeraldDark))
        TubeSkin.CYBER_LAB -> Brush.verticalGradient(listOf(ElectricCyan, Color(0xFFFF38B8)))
        TubeSkin.SAKURA_VIAL -> Brush.verticalGradient(listOf(Color(0xFFFFD8EC), Color(0xFFFF7EB6)))
        TubeSkin.AURORA_PRISM -> Brush.verticalGradient(listOf(EmeraldNeon, ElectricCyan, NeonMagenta))
        TubeSkin.PLASMA_COIL -> Brush.verticalGradient(listOf(Color(0xFFFFA53B), ElectricCyan))
        TubeSkin.GOLDEN_FLASK -> Brush.verticalGradient(listOf(GoldBright, GoldAmber))
        TubeSkin.ROYAL_AMETHYST -> Brush.verticalGradient(listOf(GoldBright, Color(0xFFD55CFF)))
        TubeSkin.HOLO_PRISM -> Brush.verticalGradient(listOf(HotPink, GoldBright, ElectricCyan, EmeraldNeon))
    }
    val interiorColor = when (skin) {
        TubeSkin.ROSE_QUARTZ, TubeSkin.SAKURA_VIAL -> Color(0x44FF7EB6)
        TubeSkin.BAMBOO_ZEN -> Color(0x4414E06B)
        TubeSkin.FROSTED_ICE -> Color(0x55B3F3FF)
        TubeSkin.ROYAL_AMETHYST -> Color(0x559C27FF)
        TubeSkin.GOLDEN_FLASK -> Color(0x33FFD84D)
        else -> Color(0x55180A3D)
    }

    Box(
        modifier = Modifier
            .size(width = 24.dp, height = 46.dp)
            .clip(shape)
            .background(interiorColor)
            .border(2.dp, rimBrush, shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(size.width * 0.28f, size.height * 0.14f),
                end = Offset(size.width * 0.28f, size.height * 0.82f),
                strokeWidth = 2f
            )
            when (skin) {
                TubeSkin.BAMBOO_ZEN -> {
                    drawLine(Color(0xFF9DF763), Offset(0f, size.height * 0.45f), Offset(size.width, size.height * 0.45f), strokeWidth = 3f)
                    drawLine(Color(0xFF9DF763), Offset(0f, size.height * 0.72f), Offset(size.width, size.height * 0.72f), strokeWidth = 3f)
                }
                TubeSkin.PLASMA_COIL -> {
                    listOf(0.28f, 0.52f, 0.76f).forEach { yFrac ->
                        drawLine(Color(0xFFFFB627), Offset(0f, size.height * yFrac), Offset(size.width, size.height * yFrac), strokeWidth = 2.6f)
                    }
                }
                TubeSkin.ROYAL_AMETHYST -> {
                    drawCircle(GoldBright, radius = 3.5f, center = Offset(size.width * 0.5f, size.height * 0.22f))
                }
                TubeSkin.SAKURA_VIAL -> {
                    drawCircle(Color(0xFFFFB2DC), radius = 3.5f, center = Offset(size.width * 0.55f, size.height * 0.5f))
                    drawCircle(Color.White, radius = 2.2f, center = Offset(size.width * 0.42f, size.height * 0.72f))
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun ParticleSkinThumbnail(eff: ParticleSkin) {
    val cols = when (eff) {
        ParticleSkin.COSMIC_SPARK -> listOf(ElectricCyan, GoldBright, Color.White)
        ParticleSkin.STARLIGHT -> listOf(GoldBright, Color(0xFFFFE57F), Color.White)
        ParticleSkin.SAKURA_PETALS -> listOf(Color(0xFFFFB2DC), Color(0xFFFF7EB6), Color.White)
        ParticleSkin.HEART_BLOOM -> listOf(HotPink, Color(0xFFFF5E99), GoldBright)
        ParticleSkin.RAINBOW_TRAIL -> listOf(HotPink, GoldBright, EmeraldNeon, ElectricCyan, NeonMagenta)
        ParticleSkin.PLASMA_RINGS -> listOf(ElectricCyan, NeonMagenta, NeonBlue)
        ParticleSkin.EMERALD_FLORA -> listOf(EmeraldNeon, Color(0xFF9DF763), GoldBright)
        ParticleSkin.SOLAR_FLARE -> listOf(Color(0xFFFF6D1A), GoldBright, Color(0xFFFF2E55))
        ParticleSkin.DIAMOND_DUST -> listOf(ElectricCyan, Color.White, Color(0xFFE0B0FF))
        ParticleSkin.SUPERNOVA -> listOf(GoldBright, ElectricCyan, HotPink, EmeraldNeon)
    }

    Canvas(modifier = Modifier.size(44.dp)) {
        val starPath = Path()
        if (eff == ParticleSkin.PLASMA_RINGS) {
            drawCircle(cols[0].copy(alpha = 0.7f), radius = 16f, style = Stroke(width = 2.6f))
            drawCircle(cols[1].copy(alpha = 0.85f), radius = 10f, style = Stroke(width = 2.2f))
            drawCircle(Color.White, radius = 4f)
        } else {
            repeat(6) { idx ->
                val angle = idx * 60f * (Math.PI / 180.0)
                val px = center.x + (cos(angle) * 13.5f).toFloat()
                val py = center.y + (sin(angle) * 13.5f).toFloat()
                val color = cols[idx % cols.size]
                when (eff) {
                    ParticleSkin.STARLIGHT, ParticleSkin.SUPERNOVA -> {
                        val rOut = 6.5f
                        val rIn = 2.1f
                        starPath.apply {
                            reset()
                            moveTo(px, py - rOut)
                            lineTo(px + rIn, py - rIn)
                            lineTo(px + rOut, py)
                            lineTo(px + rIn, py + rIn)
                            lineTo(px, py + rOut)
                            lineTo(px - rIn, py + rIn)
                            lineTo(px - rOut, py)
                            lineTo(px - rIn, py - rIn)
                            close()
                        }
                        drawPath(starPath, color = color)
                    }
                    ParticleSkin.SAKURA_PETALS -> {
                        rotate(idx * 45f, pivot = Offset(px, py)) {
                            drawOval(
                                color = color,
                                topLeft = Offset(px - 5.5f, py - 3.2f),
                                size = Size(11f, 6.4f)
                            )
                        }
                    }
                    ParticleSkin.DIAMOND_DUST -> {
                        starPath.apply {
                            reset()
                            moveTo(px, py - 6f)
                            lineTo(px + 4.2f, py)
                            lineTo(px, py + 6f)
                            lineTo(px - 4.2f, py)
                            close()
                        }
                        drawPath(starPath, color = color)
                    }
                    ParticleSkin.HEART_BLOOM -> {
                        drawCircle(color = color, radius = 3.1f, center = Offset(px - 2.3f, py - 1f))
                        drawCircle(color = color, radius = 3.1f, center = Offset(px + 2.3f, py - 1f))
                        starPath.apply {
                            reset()
                            moveTo(px - 5.2f, py)
                            lineTo(px + 5.2f, py)
                            lineTo(px, py + 6.2f)
                            close()
                        }
                        drawPath(starPath, color = color)
                    }
                    else -> {
                        drawCircle(color = color.copy(alpha = 0.35f), radius = 7.2f, center = Offset(px, py))
                        drawCircle(color = color, radius = 4.4f, center = Offset(px, py))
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


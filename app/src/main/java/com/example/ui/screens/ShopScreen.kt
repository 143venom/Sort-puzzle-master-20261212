package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.AdRemoteConfig
import com.example.billing.IapStoreUiState
import com.example.billing.PlayBillingCatalog
import com.example.model.BoosterType
import com.example.model.PlayerProgress
import com.example.ui.components.ArcadePillButton
import com.example.ui.components.CosmicBonusBanner
import com.example.ui.components.CurrencyHeaderRow
import com.example.ui.components.GlassCard
import com.example.ui.components.NativeAdCard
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

@Composable
fun ShopScreen(
    progress: PlayerProgress,
    remainingSupplyDrops: Int,
    adConfig: AdRemoteConfig,
    sdksInitialized: Boolean,
    isLoadingRewardedAd: Boolean,
    iapState: IapStoreUiState,
    onBack: () -> Unit,
    onLaunchIap: (String) -> Unit,
    onRestoreIap: () -> Unit,
    onBuyBoosterPack: (BoosterType, Int, Int) -> Unit,
    onBuyAllBundle: (Int) -> Unit,
    onBuyCrate: (Int, Int, Int) -> Unit,
    onBuyGemsWithCoins: (Int, Int) -> Unit,
    onBuyKeysWithCoins: (Int, Int) -> Unit,
    onWatchRewardedAd: () -> Unit,
    onOpenColorLab: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        // Header Row (uncluttered, zero horizontal overflow)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .testTag("shop_back")
                    .minimumInteractiveComponentSize()
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xAA29125E))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = GoldBright, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Cosmic Shop",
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
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CurrencyHeaderRow(progress.coins, progress.gems, progress.keys, onOpenShop = null, compact = false)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Shop Category Tabs
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Pro Packs", "Boosters", "Crates & Lab").forEachIndexed { idx, title ->
                val active = tab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shop_tab_$idx")
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (active) Brush.horizontalGradient(listOf(GoldBright, GoldAmber))
                            else Brush.verticalGradient(listOf(PurpleButtonTop, PurpleButtonBottom))
                        )
                        .border(
                            width = 1.2.dp,
                            color = if (active) Color.White else Color.White.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable { tab = idx }
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (active) Color(0xFF1F0942) else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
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
                .fillMaxWidth()
                .verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CosmicBonusBanner(
                title = "COSMIC SUPPLY DROP",
                subtitle = if (remainingSupplyDrops > 0) {
                    "+120 Coins & +5 Gems • Watch Ad ($remainingSupplyDrops left today)"
                } else {
                    "All 3 daily drops claimed • Resets tomorrow"
                },
                actionLabel = when {
                    remainingSupplyDrops <= 0 -> "Done"
                    isLoadingRewardedAd -> "..."
                    else -> "Watch"
                },
                onAction = {
                    if (remainingSupplyDrops > 0 && !isLoadingRewardedAd) {
                        onWatchRewardedAd()
                    }
                },
                actionTestTag = "shop_supply_drop_claim",
                actionGradientColors = if (remainingSupplyDrops > 0) listOf(GoldBright, GoldAmber) else listOf(Color(0xFF47376B), Color(0xFF2B1E4A)),
                actionGlowColor = if (remainingSupplyDrops > 0) GoldBright else Color.Transparent
            )

            if (tab == 0) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (iapState.isPlayBillingReady) EmeraldNeon.copy(alpha = 0.55f) else ElectricCyan.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Play Store",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (iapState.isPlayBillingReady) EmeraldNeon else ElectricCyan
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = iapState.statusMessage,
                                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary, fontSize = 12.sp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        ArcadePillButton(
                            text = "Restore",
                            icon = Icons.Default.Refresh,
                            onClick = onRestoreIap,
                            height = 42.dp,
                            compact = true,
                            enabled = !iapState.isQueryingProducts && !iapState.isPurchasing,
                            testTag = "shop_iap_restore"
                        )
                    }
                }

                PlayBillingCatalog.products.forEach { spec ->
                    val isRemoveAds = spec.productId == PlayBillingCatalog.SKU_REMOVE_ADS
                    val isOwned = isRemoveAds && progress.adsRemoved
                    val livePrice = iapState.formattedPrices[spec.productId]
                    val buttonText = when {
                        isOwned -> "Owned"
                        iapState.isPurchasing -> "..."
                        !livePrice.isNullOrBlank() -> livePrice
                        else -> "Buy"
                    }
                    val cardAccent = when {
                        isOwned -> EmeraldNeon
                        isRemoveAds -> GoldBright
                        spec.productId == PlayBillingCatalog.SKU_STARTER_BUNDLE -> HotPink
                        else -> ElectricCyan
                    }
                    val cardIcon = when {
                        isRemoveAds -> Icons.Default.Shield
                        spec.productId == PlayBillingCatalog.SKU_STARTER_BUNDLE -> Icons.Default.Star
                        spec.productId == PlayBillingCatalog.SKU_COINS_VAULT -> Icons.Default.MonetizationOn
                        else -> Icons.Default.Diamond
                    }

                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = cardAccent.copy(alpha = 0.65f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(cardAccent.copy(alpha = 0.2f))
                                        .border(1.2.dp, cardAccent.copy(alpha = 0.72f), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isOwned) Icons.Default.CheckCircle else cardIcon,
                                        contentDescription = spec.title,
                                        tint = cardAccent,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = spec.title,
                                            style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontSize = 15.sp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        val badgeLabel = if (isOwned) "AD-FREE" else spec.badge
                                        if (badgeLabel != null) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(cardAccent.copy(alpha = 0.24f))
                                                    .border(1.dp, cardAccent.copy(alpha = 0.8f), RoundedCornerShape(999.dp))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = badgeLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = cardAccent,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = spec.subtitle,
                                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary, fontSize = 12.5.sp)
                                    )
                                }
                            }
                            ArcadePillButton(
                                text = if (livePrice != null || isOwned) buttonText else "Get via Google Play",
                                onClick = { if (!isOwned) onLaunchIap(spec.productId) },
                                enabled = !isOwned && !iapState.isPurchasing,
                                height = 46.dp,
                                compact = true,
                                gradientColors = when {
                                    isOwned -> listOf(EmeraldNeon, EmeraldDark)
                                    isRemoveAds -> listOf(GoldBright, GoldAmber)
                                    spec.productId == PlayBillingCatalog.SKU_STARTER_BUNDLE -> listOf(HotPink, Color(0xFF8C148C))
                                    else -> listOf(ElectricCyan, Color(0xFF0077CC))
                                },
                                glowColor = cardAccent,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "shop_iap_${spec.productId}"
                            )
                        }
                    }
                }
            } else if (tab == 1) {
                BoosterType.entries.forEach { booster ->
                    val ownedCount = progress.boosters[booster] ?: 0
                    val packCost = booster.coinPrice * 3 - 20
                    val (bIcon, bTint) = boosterVisual(booster)
                    val canBuyOne = progress.coins >= booster.coinPrice
                    val canBuyPack = progress.coins >= packCost

                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(bTint.copy(alpha = 0.22f))
                                        .border(1.2.dp, bTint.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = bIcon,
                                        contentDescription = booster.title,
                                        tint = bTint,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = booster.title,
                                            style = MaterialTheme.typography.titleMedium.copy(color = Color.White),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(ElectricCyan.copy(alpha = 0.16f))
                                                .border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "Owned: $ownedCount",
                                                style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontSize = 11.sp),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = booster.description,
                                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                                        maxLines = 2
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ArcadePillButton(
                                    text = "+1  •  ${booster.coinPrice}c",
                                    onClick = { onBuyBoosterPack(booster, 1, booster.coinPrice) },
                                    height = 44.dp,
                                    compact = true,
                                    gradientColors = if (canBuyOne) listOf(EmeraldNeon, EmeraldDark) else listOf(Color(0xFF47376B), Color(0xFF2B1E4A)),
                                    glowColor = if (canBuyOne) EmeraldNeon else Color.Transparent,
                                    modifier = Modifier.weight(1f),
                                    testTag = "shop_buy_one_${booster.name.lowercase()}"
                                )
                                ArcadePillButton(
                                    text = "+3 Pack  •  ${packCost}c",
                                    onClick = { onBuyBoosterPack(booster, 3, packCost) },
                                    height = 44.dp,
                                    compact = true,
                                    gradientColors = if (canBuyPack) listOf(GoldBright, GoldAmber) else listOf(Color(0xFF47376B), Color(0xFF2B1E4A)),
                                    glowColor = if (canBuyPack) GoldBright else Color.Transparent,
                                    modifier = Modifier.weight(1f),
                                    testTag = "shop_buy_pack_${booster.name.lowercase()}"
                                )
                            }
                        }
                    }
                }
                val bundleCost = 420
                val canAffordBundle = progress.coins >= bundleCost
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = NeonMagenta.copy(alpha = 0.6f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NeonMagenta.copy(alpha = 0.22f))
                                    .border(1.2.dp, NeonMagenta.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = GoldBright, modifier = Modifier.size(24.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "All-Boosters Master Bundle",
                                    style = MaterialTheme.typography.titleMedium.copy(color = Color.White),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "+1 of all 7 boosters (Save 140 Coins)",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                                )
                            }
                        }
                        ArcadePillButton(
                            text = "Buy All 7  •  $bundleCost Coins",
                            onClick = { onBuyAllBundle(bundleCost) },
                            height = 46.dp,
                            compact = true,
                            gradientColors = if (canAffordBundle) listOf(HotPink, Color(0xFF8C148C)) else listOf(Color(0xFF47376B), Color(0xFF2B1E4A)),
                            glowColor = if (canAffordBundle) HotPink else Color.Transparent,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "shop_buy_master_bundle"
                        )
                    }
                }
            } else {
                listOf(
                    Triple("Nebula Vault Crate", 12, 320 to 1),
                    Triple("Galaxy Grand Crate", 25, 750 to 3),
                    Triple("Cosmic Royal Chest", 45, 1600 to 5)
                ).forEach { (title, gemCost, rewards) ->
                    val (coinsGain, keysGain) = rewards
                    val canAfford = progress.gems >= gemCost
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = ElectricCyan.copy(alpha = 0.5f)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(GoldBright.copy(alpha = 0.18f))
                                        .border(1.2.dp, GoldBright.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = GoldBright, modifier = Modifier.size(28.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontSize = 15.sp),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = GoldBright, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("+$coinsGain", style = MaterialTheme.typography.labelSmall.copy(color = GoldBright, fontSize = 11.sp))
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.VpnKey, contentDescription = null, tint = GoldAmber, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("+$keysGain Key${if (keysGain > 1) "s" else ""}", style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary, fontSize = 11.sp))
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            ArcadePillButton(
                                text = "$gemCost Gems",
                                icon = Icons.Default.Diamond,
                                onClick = { onBuyCrate(gemCost, coinsGain, keysGain) },
                                height = 44.dp,
                                compact = true,
                                gradientColors = if (canAfford) listOf(ElectricCyan, Color(0xFF0077CC)) else listOf(Color(0xFF47376B), Color(0xFF2B1E4A)),
                                glowColor = if (canAfford) ElectricCyan else Color.Transparent,
                                testTag = "shop_crate_$gemCost"
                            )
                        }
                    }
                }

                // Coin -> Gem Exchange Packs & Key Pack
                listOf(
                    Triple("Gem Shard Pouch", 300, 10),
                    Triple("Stellar Gem Vault", 1000, 40)
                ).forEach { (title, coinCost, gemsGain) ->
                    val canAfford = progress.coins >= coinCost
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = GoldBright.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ElectricCyan.copy(alpha = 0.18f))
                                        .border(1.2.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Diamond, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(26.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontSize = 15.sp),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "+$gemsGain Gems Exchange",
                                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontSize = 11.sp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            ArcadePillButton(
                                text = "${coinCost}c",
                                icon = Icons.Default.MonetizationOn,
                                onClick = { onBuyGemsWithCoins(coinCost, gemsGain) },
                                height = 44.dp,
                                compact = true,
                                gradientColors = if (canAfford) listOf(GoldBright, GoldAmber) else listOf(Color(0xFF47376B), Color(0xFF2B1E4A)),
                                glowColor = if (canAfford) GoldBright else Color.Transparent,
                                testTag = "shop_buy_gems_$gemsGain"
                            )
                        }
                    }
                }

                val keyPackCost = 150
                val keyPackCount = 2
                val canAffordKeys = progress.coins >= keyPackCost
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = GoldAmber.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GoldAmber.copy(alpha = 0.2f))
                                    .border(1.2.dp, GoldAmber.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.VpnKey, contentDescription = null, tint = GoldBright, modifier = Modifier.size(26.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Master Key Pack",
                                    style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontSize = 15.sp),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "+$keyPackCount Unlock Keys",
                                    style = MaterialTheme.typography.labelSmall.copy(color = GoldBright, fontSize = 11.sp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        ArcadePillButton(
                            text = "${keyPackCost}c",
                            icon = Icons.Default.MonetizationOn,
                            onClick = { onBuyKeysWithCoins(keyPackCost, keyPackCount) },
                            height = 44.dp,
                            compact = true,
                            gradientColors = if (canAffordKeys) listOf(EmeraldNeon, EmeraldDark) else listOf(Color(0xFF47376B), Color(0xFF2B1E4A)),
                            glowColor = if (canAffordKeys) EmeraldNeon else Color.Transparent,
                            testTag = "shop_buy_keys_$keyPackCount"
                        )
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = NeonMagenta.copy(alpha = 0.55f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Ball Skins, Tube Glass & Themes",
                            style = MaterialTheme.typography.titleMedium.copy(color = Color.White),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Customize every sphere, glowing tube rim, particle burst, and galaxy backdrop.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ArcadePillButton(
                            text = "Open Color Lab",
                            icon = Icons.Default.Palette,
                            onClick = onOpenColorLab,
                            height = 48.dp,
                            gradientColors = listOf(HotPink, Color(0xFF8C148C)),
                            glowColor = HotPink,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "shop_open_color_lab"
                        )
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

private fun boosterVisual(type: BoosterType): Pair<ImageVector, Color> = when (type) {
    BoosterType.UNDO -> Icons.AutoMirrored.Filled.Undo to ElectricCyan
    BoosterType.HINT -> Icons.Default.Lightbulb to GoldBright
    BoosterType.SHUFFLE -> Icons.Default.Shuffle to NeonMagenta
    BoosterType.EXTRA_TUBE -> Icons.Default.AddCircleOutline to EmeraldNeon
    BoosterType.UNLOCK_KEY -> Icons.Default.VpnKey to GoldAmber
    BoosterType.COLOR_REVEAL -> Icons.Default.Visibility to HotPink
    BoosterType.DOUBLE_REWARD -> Icons.Default.AutoAwesome to GoldBright
}

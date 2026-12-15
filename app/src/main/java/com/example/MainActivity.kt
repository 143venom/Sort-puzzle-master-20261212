package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.GameMode
import com.example.ui.components.AdBannerBar
import com.example.ui.components.BottomTab
import com.example.ui.components.CosmicBackground
import com.example.ui.components.CosmicBottomNav
import com.example.ui.components.findActivity
import com.example.ui.screens.ColorLabScreen
import com.example.ui.screens.DailyAndEventsScreen
import com.example.ui.screens.FlexCardScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelMapScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RanksAndAwardsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TutorialScreen
import com.example.ui.theme.ColorSortMasterTheme
import com.example.ui.theme.GamePalettes
import com.example.ui.theme.GoldBright
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.GameViewModelFactory
import com.example.ui.viewmodel.SessionStatus
import kotlinx.coroutines.delay

object Routes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val GAMEPLAY = "gameplay"
    const val LEVEL_MAP = "level_map"
    const val COLOR_LAB = "color_lab"
    const val DAILY_EVENTS = "daily_events"
    const val SHOP = "shop"
    const val LEADERBOARD = "leaderboard"
    const val ACHIEVEMENTS = "achievements"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val TUTORIAL = "tutorial"
    const val FLEX_CARD = "flex_card"
}

class MainActivity : ComponentActivity() {
    private lateinit var gameViewModel: GameViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        gameViewModel = ViewModelProvider(
            this,
            GameViewModelFactory(applicationContext)
        )[GameViewModel::class.java]

        // Gather GDPR / Play privacy consent via Google UMP before initializing ad SDKs
        gameViewModel.consentManager.gatherConsent(this) {
            gameViewModel.adMediationManager.initializeSdksIfNeeded()
        }

        setContent {
            ColorSortMasterApp(gameViewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::gameViewModel.isInitialized) {
            gameViewModel.soundEngine.onForegroundChanged(true)
            gameViewModel.playBillingManager.refreshPurchases()
        }
    }

    override fun onPause() {
        super.onPause()
        if (::gameViewModel.isInitialized) {
            gameViewModel.soundEngine.onForegroundChanged(false)
        }
    }
}

@Composable
fun ColorSortMasterApp(vm: GameViewModel) {
    val progress by vm.progress.collectAsStateWithLifecycle()
    val gameplay by vm.gameplay.collectAsStateWithLifecycle()
    val banner by vm.uiBanner.collectAsStateWithLifecycle()
    val adConfig by vm.adMediationManager.configFlow.collectAsStateWithLifecycle()
    val sdksInitialized by vm.adMediationManager.sdksInitialized.collectAsStateWithLifecycle()
    val isLoadingRewardedAd by vm.adMediationManager.isLoadingRewarded.collectAsStateWithLifecycle()
    val adSyncStatus by vm.adMediationManager.syncStatusFlow.collectAsStateWithLifecycle()
    val isPrivacyOptionsRequired by vm.consentManager.isPrivacyOptionsRequired.collectAsStateWithLifecycle()
    val iapState by vm.iapStoreState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.SPLASH
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> vm.soundEngine.onForegroundChanged(true)
                Lifecycle.Event.ON_PAUSE -> vm.soundEngine.onForegroundChanged(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val safeBack: () -> Unit = {
        if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
        }
    }

    val palette = GamePalettes.byId(progress.selectedTheme)
    val showBottomBar = currentRoute in setOf(
        Routes.HOME,
        Routes.LEVEL_MAP,
        Routes.COLOR_LAB,
        Routes.LEADERBOARD,
        Routes.PROFILE
    )
    // Never show banner ads inside active Gameplay, Splash, Tutorial, Settings, Flex Card, or when Ad-Free Pass is owned
    val showAdBanner = !progress.adsRemoved && currentRoute in setOf(
        Routes.HOME,
        Routes.LEVEL_MAP,
        Routes.COLOR_LAB,
        Routes.DAILY_EVENTS,
        Routes.SHOP,
        Routes.LEADERBOARD,
        Routes.ACHIEVEMENTS,
        Routes.PROFILE
    )

    LaunchedEffect(banner) {
        if (banner != null) {
            delay(2400)
            vm.clearBanner()
        }
    }

    ColorSortMasterTheme(palette = palette) {
        CosmicBackground(reducedMotion = progress.settings.reducedMotion) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.SPLASH
                        ) {
                            composable(Routes.SPLASH) {
                                SplashScreen(
                                    reducedMotion = progress.settings.reducedMotion,
                                    onContinue = {
                                        if (navController.currentDestination?.route == Routes.SPLASH) {
                                            navController.navigate(Routes.HOME) {
                                                popUpTo(Routes.SPLASH) { inclusive = true }
                                            }
                                        }
                                    }
                                )
                            }
                            composable(Routes.HOME) {
                                HomeScreen(
                                    progress = progress,
                                    dailyRewardReady = vm.canClaimDailyRewardToday(),
                                    unclaimedQuestCount = vm.unclaimedDailyQuestsCount(),
                                    onPlayClick = {
                                        vm.startCurrentCampaignLevel()
                                        navController.navigate(Routes.GAMEPLAY)
                                    },
                                    onOpenDaily = { navController.navigate(Routes.DAILY_EVENTS) },
                                    onOpenShop = { navController.navigate(Routes.SHOP) },
                                    onOpenColorLab = { navController.navigate(Routes.COLOR_LAB) },
                                    onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                                    onOpenBossArena = { navController.navigate(Routes.DAILY_EVENTS) },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                    onOpenTutorial = { navController.navigate(Routes.TUTORIAL) },
                                    onOpenProfile = { navController.navigate(Routes.PROFILE) }
                                )
                            }
                            composable(Routes.GAMEPLAY) {
                                GameplayScreen(
                                    state = gameplay,
                                    progress = progress,
                                    isLoadingRewardedAd = isLoadingRewardedAd,
                                    onTubeTap = vm::onTubeTapped,
                                    onPause = vm::pauseGame,
                                    onRestart = {
                                        val wasEnded = gameplay.status == SessionStatus.VICTORY ||
                                            gameplay.status == SessionStatus.DEFEAT
                                        if (wasEnded && activity != null) {
                                            vm.adMediationManager.showInterstitialIfReady(
                                                activity = activity,
                                                completedLevel = gameplay.levelSpec.levelNumber,
                                                isBossOrChallenge = gameplay.levelSpec.isBoss,
                                                adsRemoved = progress.adsRemoved
                                            ) {
                                                vm.restartLevel()
                                            }
                                        } else {
                                            vm.restartLevel()
                                        }
                                    },
                                    onBoosterClick = vm::requestBooster,
                                    onConfirmBoosterCoins = vm::confirmBoosterPurchaseAndUse,
                                    onWatchAdForBooster = { booster ->
                                        if (activity != null) {
                                            vm.adMediationManager.showRewardedAd(
                                                activity = activity,
                                                onRewardEarned = { net ->
                                                    vm.activateBoosterFromRewardedAd(booster, net)
                                                },
                                                onUnavailableOrCancelled = { msg ->
                                                    if (!msg.isNullOrBlank()) vm.showGameplayToast(msg)
                                                }
                                            )
                                        } else {
                                            vm.showGameplayToast("Ad unavailable — try using Coins.")
                                        }
                                    },
                                    onDismissBoosterConfirm = vm::dismissBoosterConfirm,
                                    onClearToast = vm::clearGameplayToast,
                                    onOpenShop = { navController.navigate(Routes.SHOP) },
                                    onResume = vm::resumeGame,
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                    onOpenTutorial = { navController.navigate(Routes.TUTORIAL) },
                                    onNextLevel = {
                                        val completedLvl = gameplay.levelSpec.levelNumber
                                        val mode = gameplay.levelSpec.mode
                                        val isBossOrSpecial = gameplay.levelSpec.isBoss || mode != GameMode.CAMPAIGN
                                        val proceed: () -> Unit = {
                                            when (mode) {
                                                GameMode.DAILY_CHALLENGE,
                                                GameMode.WEEKLY_EVENT -> safeBack()
                                                GameMode.BOSS_CHALLENGE -> {
                                                    if (completedLvl <= progress.currentLevel) {
                                                        vm.startCurrentCampaignLevel()
                                                    } else {
                                                        safeBack()
                                                    }
                                                }
                                                GameMode.CAMPAIGN -> {
                                                    val nextLvl = (completedLvl + 1).coerceAtMost(5000)
                                                    vm.startCampaignLevel(nextLvl)
                                                }
                                            }
                                        }
                                        if (activity != null) {
                                            vm.adMediationManager.showInterstitialIfReady(
                                                activity = activity,
                                                completedLevel = completedLvl,
                                                isBossOrChallenge = isBossOrSpecial,
                                                adsRemoved = progress.adsRemoved
                                            ) {
                                                proceed()
                                            }
                                        } else {
                                            proceed()
                                        }
                                    },
                                    onHome = {
                                        navController.navigate(Routes.HOME) {
                                            popUpTo(Routes.HOME) { inclusive = true }
                                        }
                                    },
                                    onClaimDoubleReward = {
                                        if (activity != null) {
                                            vm.adMediationManager.showRewardedAd(
                                                activity = activity,
                                                onRewardEarned = { vm.claimRewardedDoubleBonus() },
                                                onUnavailableOrCancelled = { msg ->
                                                    if (!msg.isNullOrBlank()) vm.showGameplayToast(msg)
                                                }
                                            )
                                        } else {
                                            vm.showGameplayToast("Rewarded ad unavailable right now.")
                                        }
                                    },
                                    onContinueDefeatCoins = vm::continueAfterDefeatWithCoins,
                                    onContinueDefeatAd = {
                                        if (activity != null) {
                                            vm.adMediationManager.showRewardedAd(
                                                activity = activity,
                                                onRewardEarned = { net ->
                                                    vm.continueAfterDefeatFromRewardedAd(net)
                                                },
                                                onUnavailableOrCancelled = { msg ->
                                                    if (!msg.isNullOrBlank()) vm.showGameplayToast(msg)
                                                }
                                            )
                                        } else {
                                            vm.showGameplayToast("Rewarded ad unavailable right now.")
                                        }
                                    },
                                    onOpenFlexCard = { navController.navigate(Routes.FLEX_CARD) }
                                )
                            }
                            composable(Routes.LEVEL_MAP) {
                                LevelMapScreen(
                                    progress = progress,
                                    onBack = safeBack,
                                    onSelectLevel = { lvl ->
                                        vm.startCampaignLevel(lvl)
                                        navController.navigate(Routes.GAMEPLAY)
                                    },
                                    onOpenBossArena = { navController.navigate(Routes.DAILY_EVENTS) }
                                )
                            }
                            composable(Routes.COLOR_LAB) {
                                ColorLabScreen(
                                    progress = progress,
                                    onBack = safeBack,
                                    onOpenShop = { navController.navigate(Routes.SHOP) },
                                    onSelectBallSkin = vm::selectOrBuyBallSkin,
                                    onSelectTubeSkin = vm::selectOrBuyTubeSkin,
                                    onSelectTheme = vm::selectOrBuyTheme,
                                    onSelectParticleSkin = vm::selectOrBuyParticleSkin
                                )
                            }
                            composable(Routes.DAILY_EVENTS) {
                                DailyAndEventsScreen(
                                    progress = progress,
                                    todayDateKey = vm.todayDateKey(),
                                    weekKey = vm.weekKey(),
                                    dailyRewardReady = vm.canClaimDailyRewardToday(),
                                    adConfig = adConfig,
                                    sdksInitialized = sdksInitialized,
                                    onBack = safeBack,
                                    onClaimDailyReward = vm::claimDailyLoginReward,
                                    onClaimDailyQuest = vm::claimDailyQuest,
                                    onPlayDailyChallenge = {
                                        vm.startDailyChallenge()
                                        navController.navigate(Routes.GAMEPLAY)
                                    },
                                    onPlayWeeklyEvent = {
                                        vm.startWeeklyEvent()
                                        navController.navigate(Routes.GAMEPLAY)
                                    },
                                    onPlayBossChallenge = { bossIdx ->
                                        if (vm.startBossChallenge(bossIdx)) {
                                            navController.navigate(Routes.GAMEPLAY)
                                        }
                                    }
                                )
                            }
                            composable(Routes.SHOP) {
                                ShopScreen(
                                    progress = progress,
                                    remainingSupplyDrops = vm.remainingSupplyDropsToday(),
                                    adConfig = adConfig,
                                    sdksInitialized = sdksInitialized,
                                    isLoadingRewardedAd = isLoadingRewardedAd,
                                    iapState = iapState,
                                    onBack = safeBack,
                                    onLaunchIap = { productId -> vm.launchIapPurchase(activity, productId) },
                                    onRestoreIap = vm::restoreIapPurchases,
                                    onBuyBoosterPack = vm::buyBoosterPack,
                                    onBuyAllBundle = vm::buyAllBoostersBundle,
                                    onBuyCrate = vm::buyStarterCrateWithGems,
                                    onBuyGemsWithCoins = vm::buyGemsWithCoins,
                                    onBuyKeysWithCoins = vm::buyKeysWithCoins,
                                    onWatchRewardedAd = {
                                        if (vm.remainingSupplyDropsToday() <= 0) {
                                            vm.notifyBanner("Daily supply drops claimed! Refreshes tomorrow.")
                                        } else if (activity != null) {
                                            vm.adMediationManager.showRewardedAd(
                                                activity = activity,
                                                onRewardEarned = { vm.watchDemoRewardedAdForBonus() },
                                                onUnavailableOrCancelled = { msg ->
                                                    if (!msg.isNullOrBlank()) vm.notifyBanner(msg)
                                                }
                                            )
                                        } else {
                                            vm.notifyBanner("Rewarded ad unavailable right now.")
                                        }
                                    },
                                    onOpenColorLab = { navController.navigate(Routes.COLOR_LAB) }
                                )
                            }
                            composable(Routes.LEADERBOARD) {
                                RanksAndAwardsScreen(
                                    progress = progress,
                                    initialTab = 1,
                                    hasBottomBar = true,
                                    onBack = safeBack,
                                    onClaimAchievement = vm::claimAchievementReward
                                )
                            }
                            composable(Routes.ACHIEVEMENTS) {
                                RanksAndAwardsScreen(
                                    progress = progress,
                                    initialTab = 0,
                                    hasBottomBar = false,
                                    onBack = safeBack,
                                    onClaimAchievement = vm::claimAchievementReward
                                )
                            }
                            composable(Routes.PROFILE) {
                                ProfileScreen(
                                    progress = progress,
                                    onBack = safeBack,
                                    onUpdateName = vm::updatePlayerName,
                                    onSelectOrBuyAvatar = vm::selectOrBuyAvatar,
                                    onSelectOrBuyFrame = vm::selectOrBuyFrame,
                                    onOpenFlexCard = { navController.navigate(Routes.FLEX_CARD) }
                                )
                            }
                            composable(Routes.SETTINGS) {
                                fun maskUnit(id: String): String =
                                    if (id.isBlank()) "Not set in RTDB" else "RTDB •••${id.takeLast(6)}"
                                val rtdbUnitsSummary = buildString {
                                    append("Banner (${adConfig.bannerMode.wireKey}): ")
                                    append(maskUnit(adConfig.admob.bannerId))
                                    append(" | Adaptive: ").append(maskUnit(adConfig.admob.adaptiveBannerId))
                                    append("\nNative: ").append(maskUnit(adConfig.admob.nativeId))
                                    append(" | Interstitial: ").append(maskUnit(adConfig.admob.interstitialId))
                                    append(" | Rewarded: ").append(maskUnit(adConfig.admob.rewardedId))
                                    val capLabel = if (adConfig.interstitialMaxPerSession == 0) "Unlimited" else "${adConfig.interstitialMaxPerSession}/session"
                                    append("\nInterstitial Rules: Every ${adConfig.interstitialEveryNLevels} lvl(s) • Min Lv.${adConfig.interstitialMinLevel} • ${adConfig.interstitialCooldownSeconds}s • Cap: $capLabel")
                                }
                                SettingsScreen(
                                    settings = progress.settings,
                                    adSyncStatus = adSyncStatus,
                                    waterfallSummary = adConfig.waterfallOrder.joinToString(" → ") { it.displayName },
                                    rtdbUnitsSummary = rtdbUnitsSummary,
                                    isPrivacyOptionsRequired = isPrivacyOptionsRequired,
                                    onBack = safeBack,
                                    onUpdateSettings = vm::updateSettings,
                                    onOpenTutorial = { navController.navigate(Routes.TUTORIAL) },
                                    onOpenPrivacyOptions = {
                                        if (activity != null) {
                                            vm.consentManager.showPrivacyOptionsForm(activity)
                                        }
                                    },
                                    onRefreshAdConfig = vm::refreshAdConfig,
                                    onResetProgress = vm::resetAllProgress
                                )
                            }
                            composable(Routes.TUTORIAL) {
                                TutorialScreen(onBack = safeBack)
                            }
                            composable(Routes.FLEX_CARD) {
                                FlexCardScreen(
                                    progress = progress,
                                    latestSummary = gameplay.victorySummary,
                                    onBack = safeBack
                                )
                            }
                        }
                    }

                    if (showAdBanner) {
                        AdBannerBar(
                            config = adConfig,
                            sdksInitialized = sdksInitialized,
                            adsRemoved = progress.adsRemoved,
                            modifier = if (!showBottomBar) Modifier.navigationBarsPadding() else Modifier
                        )
                    }

                    if (showBottomBar) {
                        CosmicBottomNav(
                            currentRoute = currentRoute,
                            onNavigate = { tab: BottomTab ->
                                navController.navigate(tab.route) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }

                // Global floating feedback banner
                AnimatedVisibility(
                    visible = banner != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xEE2B1166))
                            .border(1.5.dp, GoldBright, RoundedCornerShape(999.dp))
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = banner.orEmpty(),
                            style = MaterialTheme.typography.labelLarge.copy(color = GoldBright)
                        )
                    }
                }
            }
        }
    }
}

package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.facebook.ads.Ad as MetaAd
import com.facebook.ads.AdError as MetaAdError
import com.facebook.ads.AudienceNetworkAds
import com.facebook.ads.InterstitialAd as MetaInterstitialAd
import com.facebook.ads.InterstitialAdListener as MetaInterstitialAdListener
import com.facebook.ads.RewardedVideoAd as MetaRewardedVideoAd
import com.facebook.ads.RewardedVideoAdListener as MetaRewardedVideoAdListener
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsLoadOptions
import com.unity3d.ads.UnityAdsShowOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Multi-network ad mediation orchestrator supporting AdMob, Meta Audience Network,
 * and Unity Ads using live ad unit IDs loaded from Firebase Realtime Database.
 */
class AdMediationManager(
    private val appContext: Context,
    private val configRepo: FirebaseAdConfigRepository
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _sdksInitialized = MutableStateFlow(false)
    val sdksInitialized: StateFlow<Boolean> = _sdksInitialized.asStateFlow()

    private val _isLoadingRewarded = MutableStateFlow(false)
    val isLoadingRewarded: StateFlow<Boolean> = _isLoadingRewarded.asStateFlow()

    private var consentGranted = false
    private var admobInitialized = false
    private var unityInitializedGameId: String? = null
    private var unityReady = false

    private var admobInterstitial: InterstitialAd? = null
    private var admobInterstitialUnitId: String? = null
    private var metaInterstitial: MetaInterstitialAd? = null
    private var metaInterstitialUnitId: String? = null
    private var activeMetaInterstitialOnDone: (() -> Unit)? = null
    private var unityInterstitialReady = false
    private var unityInterstitialUnitId: String? = null

    private var admobRewarded: RewardedAd? = null
    private var admobRewardedUnitId: String? = null
    private var metaRewarded: MetaRewardedVideoAd? = null
    private var unityRewardedReady = false
    private var unityRewardedUnitId: String? = null

    private var lastInterstitialShownAtMs = 0L
    private var levelsCompletedSinceInterstitial = 0
    private var interstitialsShownThisSession = 0

    val interstitialsShownCount: Int get() = interstitialsShownThisSession
    val configFlow: StateFlow<AdRemoteConfig> = configRepo.config
    val syncStatusFlow: StateFlow<String> = configRepo.syncStatus

    fun initializeSdksIfNeeded(config: AdRemoteConfig = configRepo.config.value) {
        consentGranted = true
        if (!config.adsEnabled) return

        if (!admobInitialized) {
            runCatching {
                val requestConfig = RequestConfiguration.Builder()
                    .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG)
                    .build()
                MobileAds.setRequestConfiguration(requestConfig)
                MobileAds.initialize(appContext) {
                    admobInitialized = true
                    _sdksInitialized.value = true
                    mainHandler.post { preloadAll(configRepo.config.value) }
                }
            }.onFailure {
                Log.w(TAG, "AdMob init warning: ${it.message}")
            }
        }

        if (!AudienceNetworkAds.isInitialized(appContext)) {
            runCatching { AudienceNetworkAds.initialize(appContext) }
        }

        val unityGameId = config.unity.gameId
        if (unityGameId.isNotBlank() && unityInitializedGameId != unityGameId) {
            unityInitializedGameId = unityGameId
            unityReady = false
            runCatching {
                UnityAds.initialize(
                    appContext,
                    unityGameId,
                    config.unity.testMode,
                    object : IUnityAdsInitializationListener {
                        override fun onInitializationComplete() {
                            unityReady = true
                            mainHandler.post {
                                preloadUnityInterstitial(configRepo.config.value)
                                preloadUnityRewarded(configRepo.config.value)
                            }
                        }

                        override fun onInitializationFailed(
                            error: UnityAds.UnityAdsInitializationError?,
                            message: String?
                        ) {
                            unityReady = false
                            Log.w(TAG, "Unity init failed: $error $message")
                        }
                    }
                )
            }
        }
    }

    fun onConfigUpdated(config: AdRemoteConfig) {
        if (admobInterstitialUnitId != null && admobInterstitialUnitId != config.admob.interstitialId) {
            admobInterstitial = null
            admobInterstitialUnitId = null
        }
        if (admobRewardedUnitId != null && admobRewardedUnitId != config.admob.rewardedId) {
            admobRewarded = null
            admobRewardedUnitId = null
        }
        if (metaInterstitialUnitId != null && metaInterstitialUnitId != config.facebook.interstitialId) {
            runCatching { metaInterstitial?.destroy() }
            metaInterstitial = null
            metaInterstitialUnitId = null
        }
        if (unityInterstitialUnitId != null && unityInterstitialUnitId != config.unity.interstitialId) {
            unityInterstitialReady = false
            unityInterstitialUnitId = null
        }
        if (unityRewardedUnitId != null && unityRewardedUnitId != config.unity.rewardedId) {
            unityRewardedReady = false
            unityRewardedUnitId = null
        }

        if (consentGranted && config.adsEnabled) {
            initializeSdksIfNeeded(config)
            mainHandler.post { preloadAll(config) }
        }
    }

    fun preloadAll(config: AdRemoteConfig = configRepo.config.value) {
        if (!consentGranted || !config.adsEnabled) return
        if (config.interstitialEnabled) {
            preloadAdMobInterstitial(config)
            preloadMetaInterstitial(config)
            preloadUnityInterstitial(config)
        }
        if (config.rewardedEnabled) {
            preloadAdMobRewarded(config)
            preloadMetaRewarded(config)
            preloadUnityRewarded(config)
        }
    }

    fun onLevelCompletedForInterstitialCadence() {
        levelsCompletedSinceInterstitial++
    }

    fun showInterstitialIfReady(
        activity: Activity,
        completedLevel: Int,
        isBossOrChallenge: Boolean,
        adsRemoved: Boolean = false,
        onFinished: () -> Unit
    ) {
        val cfg = configRepo.config.value
        val now = System.currentTimeMillis()
        if (!shouldShowInterstitialNow(
                cfg = cfg,
                completedLevel = completedLevel,
                isBossOrChallenge = isBossOrChallenge,
                nowMs = now,
                lastShownAtMs = lastInterstitialShownAtMs,
                levelsCompletedSinceLast = levelsCompletedSinceInterstitial,
                shownThisSession = interstitialsShownThisSession,
                adsRemoved = adsRemoved
            )
        ) {
            onFinished()
            return
        }

        for (network in cfg.waterfallOrder) {
            when (network) {
                AdNetwork.ADMOB -> {
                    val ad = admobInterstitial
                    if (ad != null) {
                        admobInterstitial = null
                        lastInterstitialShownAtMs = now
                        levelsCompletedSinceInterstitial = 0
                        interstitialsShownThisSession++
                        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                            override fun onAdDismissedFullScreenContent() {
                                preloadAdMobInterstitial(configRepo.config.value)
                                onFinished()
                            }

                            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                                preloadAdMobInterstitial(configRepo.config.value)
                                onFinished()
                            }
                        }
                        ad.show(activity)
                        return
                    }
                }
                AdNetwork.FACEBOOK -> {
                    val ad = metaInterstitial
                    if (ad != null && ad.isAdLoaded && !ad.isAdInvalidated) {
                        metaInterstitial = null
                        lastInterstitialShownAtMs = now
                        levelsCompletedSinceInterstitial = 0
                        interstitialsShownThisSession++
                        activeMetaInterstitialOnDone = onFinished
                        showLoadedMetaInterstitial(ad) {
                            activeMetaInterstitialOnDone = null
                            onFinished()
                        }
                        return
                    }
                }
                AdNetwork.UNITY -> {
                    if (unityReady && unityInterstitialReady && cfg.unity.interstitialId.isNotBlank()) {
                        unityInterstitialReady = false
                        lastInterstitialShownAtMs = now
                        levelsCompletedSinceInterstitial = 0
                        interstitialsShownThisSession++
                        UnityAds.show(
                            activity,
                            cfg.unity.interstitialId,
                            UnityAdsShowOptions(),
                            object : IUnityAdsShowListener {
                                override fun onUnityAdsShowFailure(
                                    placementId: String?,
                                    error: UnityAds.UnityAdsShowError?,
                                    message: String?
                                ) {
                                    preloadUnityInterstitial(configRepo.config.value)
                                    onFinished()
                                }

                                override fun onUnityAdsShowStart(placementId: String?) {}
                                override fun onUnityAdsShowClick(placementId: String?) {}
                                override fun onUnityAdsShowComplete(
                                    placementId: String?,
                                    state: UnityAds.UnityAdsShowCompletionState?
                                ) {
                                    preloadUnityInterstitial(configRepo.config.value)
                                    onFinished()
                                }
                            }
                        )
                        return
                    }
                }
            }
        }

        // Preload for next time and never block the player
        preloadAll(cfg)
        onFinished()
    }

    private fun showLoadedMetaInterstitial(ad: MetaInterstitialAd, onFallbackFinished: () -> Unit) {
        runCatching {
            if (!ad.show()) {
                ad.destroy()
                onFallbackFinished()
            }
        }.onFailure {
            ad.destroy()
            onFallbackFinished()
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: (AdNetwork) -> Unit,
        onUnavailableOrCancelled: (String?) -> Unit
    ) {
        val cfg = configRepo.config.value
        if (!cfg.adsEnabled || !cfg.rewardedEnabled) {
            onUnavailableOrCancelled("Rewarded ads are currently disabled.")
            return
        }

        // 1. Try already-preloaded rewarded ad in configured waterfall order
        for (network in cfg.waterfallOrder) {
            when (network) {
                AdNetwork.ADMOB -> {
                    val ad = admobRewarded
                    if (ad != null) {
                        admobRewarded = null
                        showAdMobRewarded(activity, ad, onRewardEarned, onUnavailableOrCancelled)
                        return
                    }
                }
                AdNetwork.FACEBOOK -> Unit // Handled cleanly via on-demand waterfall with fallback below
                AdNetwork.UNITY -> {
                    if (unityReady && unityRewardedReady && cfg.unity.rewardedId.isNotBlank()) {
                        unityRewardedReady = false
                        showUnityRewarded(activity, cfg.unity.rewardedId, onRewardEarned, onUnavailableOrCancelled)
                        return
                    }
                }
            }
        }

        // 2. No preloaded rewarded ad yet -> execute live on-demand waterfall load across configured networks
        _isLoadingRewarded.value = true
        tryOnDemandRewardedWaterfall(
            activity = activity,
            config = cfg,
            orderIndex = 0,
            onRewardEarned = { net ->
                _isLoadingRewarded.value = false
                onRewardEarned(net)
            },
            onUnavailableOrCancelled = { msg ->
                _isLoadingRewarded.value = false
                onUnavailableOrCancelled(msg)
            }
        )
    }

    private fun tryOnDemandRewardedWaterfall(
        activity: Activity,
        config: AdRemoteConfig,
        orderIndex: Int,
        onRewardEarned: (AdNetwork) -> Unit,
        onUnavailableOrCancelled: (String?) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onUnavailableOrCancelled(null)
            return
        }
        if (orderIndex >= config.waterfallOrder.size) {
            onUnavailableOrCancelled("No rewarded ad available right now. Check connection or use Coins.")
            return
        }

        val network = config.waterfallOrder[orderIndex]
        val nextStep = {
            tryOnDemandRewardedWaterfall(activity, config, orderIndex + 1, onRewardEarned, onUnavailableOrCancelled)
        }

        when (network) {
            AdNetwork.ADMOB -> {
                val unitId = config.admob.rewardedId
                if (!admobInitialized || unitId.isBlank()) {
                    nextStep()
                    return
                }
                val settled = AtomicBoolean(false)
                val timeoutRunnable = Runnable {
                    if (settled.compareAndSet(false, true)) nextStep()
                }
                mainHandler.postDelayed(timeoutRunnable, 6500L)
                RewardedAd.load(
                    activity,
                    unitId,
                    AdRequest.Builder().build(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            mainHandler.removeCallbacks(timeoutRunnable)
                            if (settled.compareAndSet(false, true)) {
                                showAdMobRewarded(activity, ad, onRewardEarned, onUnavailableOrCancelled)
                            }
                        }

                        override fun onAdFailedToLoad(err: LoadAdError) {
                            mainHandler.removeCallbacks(timeoutRunnable)
                            if (settled.compareAndSet(false, true)) nextStep()
                        }
                    }
                )
            }
            AdNetwork.FACEBOOK -> {
                val placementId = config.facebook.rewardedId
                if (placementId.isBlank()) {
                    nextStep()
                    return
                }
                showMetaRewarded(
                    activity = activity,
                    placementId = placementId,
                    onRewardEarned = onRewardEarned,
                    onUnavailableOrCancelled = { nextStep() }
                )
            }
            AdNetwork.UNITY -> {
                val placementId = config.unity.rewardedId
                if (!unityReady || placementId.isBlank()) {
                    nextStep()
                    return
                }
                val settled = AtomicBoolean(false)
                val timeoutRunnable = Runnable {
                    if (settled.compareAndSet(false, true)) nextStep()
                }
                mainHandler.postDelayed(timeoutRunnable, 6500L)
                UnityAds.load(
                    placementId,
                    UnityAdsLoadOptions(),
                    object : IUnityAdsLoadListener {
                        override fun onUnityAdsAdLoaded(id: String?) {
                            mainHandler.removeCallbacks(timeoutRunnable)
                            if (settled.compareAndSet(false, true)) {
                                showUnityRewarded(activity, placementId, onRewardEarned, onUnavailableOrCancelled)
                            }
                        }

                        override fun onUnityAdsFailedToLoad(
                            id: String?,
                            error: UnityAds.UnityAdsLoadError?,
                            message: String?
                        ) {
                            mainHandler.removeCallbacks(timeoutRunnable)
                            if (settled.compareAndSet(false, true)) nextStep()
                        }
                    }
                )
            }
        }
    }

    private fun showAdMobRewarded(
        activity: Activity,
        ad: RewardedAd,
        onRewardEarned: (AdNetwork) -> Unit,
        onUnavailableOrCancelled: (String?) -> Unit
    ) {
        val rewarded = AtomicBoolean(false)
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadAdMobRewarded(configRepo.config.value)
                if (!rewarded.get()) {
                    onUnavailableOrCancelled("Watch the full video ad to claim the reward.")
                }
            }

            override fun onAdFailedToShowFullScreenContent(err: AdError) {
                preloadAdMobRewarded(configRepo.config.value)
                onUnavailableOrCancelled("Ad could not be shown right now. Try Coins or retry.")
            }
        }
        ad.show(activity) {
            if (rewarded.compareAndSet(false, true)) {
                onRewardEarned(AdNetwork.ADMOB)
            }
        }
    }

    private fun showMetaRewarded(
        activity: Activity,
        placementId: String,
        onRewardEarned: (AdNetwork) -> Unit,
        onUnavailableOrCancelled: (String?) -> Unit
    ) {
        val rewarded = AtomicBoolean(false)
        val closed = AtomicBoolean(false)
        val ad = MetaRewardedVideoAd(activity, placementId)
        val listener = object : MetaRewardedVideoAdListener {
            override fun onError(p0: MetaAd?, error: MetaAdError?) {
                ad.destroy()
                if (closed.compareAndSet(false, true)) {
                    onUnavailableOrCancelled(error?.errorMessage ?: "Meta rewarded ad unavailable.")
                }
            }

            override fun onAdLoaded(p0: MetaAd?) {
                if (!ad.show() && closed.compareAndSet(false, true)) {
                    ad.destroy()
                    onUnavailableOrCancelled("Meta rewarded ad could not display.")
                }
            }

            override fun onAdClicked(p0: MetaAd?) {}
            override fun onLoggingImpression(p0: MetaAd?) {}
            override fun onRewardedVideoCompleted() {
                if (rewarded.compareAndSet(false, true)) {
                    onRewardEarned(AdNetwork.FACEBOOK)
                }
            }

            override fun onRewardedVideoClosed() {
                ad.destroy()
                preloadMetaRewarded(configRepo.config.value)
                if (!rewarded.get() && closed.compareAndSet(false, true)) {
                    onUnavailableOrCancelled("Watch the full video ad to claim the reward.")
                }
            }
        }
        ad.loadAd(ad.buildLoadAdConfig().withAdListener(listener).build())
    }

    private fun showUnityRewarded(
        activity: Activity,
        placementId: String,
        onRewardEarned: (AdNetwork) -> Unit,
        onUnavailableOrCancelled: (String?) -> Unit
    ) {
        UnityAds.show(
            activity,
            placementId,
            UnityAdsShowOptions(),
            object : IUnityAdsShowListener {
                override fun onUnityAdsShowFailure(
                    id: String?,
                    error: UnityAds.UnityAdsShowError?,
                    message: String?
                ) {
                    preloadUnityRewarded(configRepo.config.value)
                    onUnavailableOrCancelled("Unity ad failed to show. Try Coins or retry.")
                }

                override fun onUnityAdsShowStart(id: String?) {}
                override fun onUnityAdsShowClick(id: String?) {}
                override fun onUnityAdsShowComplete(
                    id: String?,
                    state: UnityAds.UnityAdsShowCompletionState?
                ) {
                    preloadUnityRewarded(configRepo.config.value)
                    if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                        onRewardEarned(AdNetwork.UNITY)
                    } else {
                        onUnavailableOrCancelled("Watch the full video ad to claim the reward.")
                    }
                }
            }
        )
    }

    private fun preloadAdMobInterstitial(cfg: AdRemoteConfig) {
        val unitId = cfg.admob.interstitialId
        if (!admobInitialized || admobInterstitial != null || unitId.isBlank()) return
        InterstitialAd.load(
            appContext,
            unitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    admobInterstitial = ad
                    admobInterstitialUnitId = unitId
                }

                override fun onAdFailedToLoad(err: LoadAdError) {
                    admobInterstitial = null
                    admobInterstitialUnitId = null
                }
            }
        )
    }

    private fun preloadMetaInterstitial(cfg: AdRemoteConfig) {
        val pid = cfg.facebook.interstitialId
        if (pid.isBlank() || metaInterstitial != null) return
        val ad = MetaInterstitialAd(appContext, pid)
        ad.loadAd(
            ad.buildLoadAdConfig()
                .withAdListener(object : MetaInterstitialAdListener {
                    override fun onInterstitialDisplayed(p0: MetaAd?) {}
                    override fun onInterstitialDismissed(p0: MetaAd?) {
                        ad.destroy()
                        if (metaInterstitial === ad) {
                            metaInterstitial = null
                            metaInterstitialUnitId = null
                        }
                        val cb = activeMetaInterstitialOnDone
                        activeMetaInterstitialOnDone = null
                        cb?.invoke()
                        preloadMetaInterstitial(configRepo.config.value)
                    }

                    override fun onError(p0: MetaAd?, p1: MetaAdError?) {
                        ad.destroy()
                        if (metaInterstitial === ad) {
                            metaInterstitial = null
                            metaInterstitialUnitId = null
                        }
                        val cb = activeMetaInterstitialOnDone
                        activeMetaInterstitialOnDone = null
                        cb?.invoke()
                    }

                    override fun onAdLoaded(p0: MetaAd?) {
                        metaInterstitial = ad
                        metaInterstitialUnitId = pid
                    }

                    override fun onAdClicked(p0: MetaAd?) {}
                    override fun onLoggingImpression(p0: MetaAd?) {}
                })
                .build()
        )
    }

    private fun preloadUnityInterstitial(cfg: AdRemoteConfig) {
        val pid = cfg.unity.interstitialId
        if (!unityReady || pid.isBlank() || unityInterstitialReady) return
        UnityAds.load(
            pid,
            UnityAdsLoadOptions(),
            object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(id: String?) {
                    unityInterstitialReady = true
                    unityInterstitialUnitId = pid
                }

                override fun onUnityAdsFailedToLoad(id: String?, error: UnityAds.UnityAdsLoadError?, msg: String?) {
                    unityInterstitialReady = false
                    unityInterstitialUnitId = null
                }
            }
        )
    }

    private fun preloadAdMobRewarded(cfg: AdRemoteConfig) {
        val unitId = cfg.admob.rewardedId
        if (!admobInitialized || admobRewarded != null || unitId.isBlank()) return
        RewardedAd.load(
            appContext,
            unitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    admobRewarded = ad
                    admobRewardedUnitId = unitId
                }

                override fun onAdFailedToLoad(err: LoadAdError) {
                    admobRewarded = null
                    admobRewardedUnitId = null
                }
            }
        )
    }

    private fun preloadMetaRewarded(cfg: AdRemoteConfig) {
        // Meta RewardedVideoAd binds UI completion listeners per show; preload on demand for clean lifecycle
    }

    private fun preloadUnityRewarded(cfg: AdRemoteConfig) {
        val pid = cfg.unity.rewardedId
        if (!unityReady || pid.isBlank() || unityRewardedReady) return
        UnityAds.load(
            pid,
            UnityAdsLoadOptions(),
            object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(id: String?) {
                    unityRewardedReady = true
                    unityRewardedUnitId = pid
                }

                override fun onUnityAdsFailedToLoad(id: String?, error: UnityAds.UnityAdsLoadError?, msg: String?) {
                    unityRewardedReady = false
                    unityRewardedUnitId = null
                }
            }
        )
    }

    companion object {
        private const val TAG = "AdMediationManager"

        fun shouldShowInterstitialNow(
            cfg: AdRemoteConfig,
            completedLevel: Int,
            isBossOrChallenge: Boolean,
            nowMs: Long,
            lastShownAtMs: Long,
            levelsCompletedSinceLast: Int,
            shownThisSession: Int,
            adsRemoved: Boolean = false
        ): Boolean {
            if (adsRemoved) return false
            if (!cfg.adsEnabled || !cfg.interstitialEnabled) return false
            if (completedLevel < cfg.interstitialMinLevel) return false
            if (cfg.interstitialMaxPerSession > 0 && shownThisSession >= cfg.interstitialMaxPerSession) return false
            val cooldownPassed = (nowMs - lastShownAtMs) >= cfg.interstitialCooldownSeconds * 1000L
            val cadencePassed = isBossOrChallenge || levelsCompletedSinceLast >= cfg.interstitialEveryNLevels
            return cooldownPassed && cadencePassed
        }
    }
}

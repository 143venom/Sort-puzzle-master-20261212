package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ads.AdNetwork
import com.example.ads.AdRemoteConfig
import com.example.ads.BannerStyle
import com.facebook.ads.Ad as MetaAd
import com.facebook.ads.AdError as MetaAdError
import com.facebook.ads.AdListener as MetaAdListener
import com.facebook.ads.AdOptionsView as MetaAdOptionsView
import com.facebook.ads.AdSize as MetaAdSize
import com.facebook.ads.AdView as MetaAdView
import com.facebook.ads.MediaView as MetaMediaView
import com.facebook.ads.NativeAd as MetaNativeAd
import com.facebook.ads.NativeAdLayout as MetaNativeAdLayout
import com.facebook.ads.NativeAdListener as MetaNativeAdListener
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize
import com.example.ui.theme.ElectricCyan

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private enum class BannerVariant {
    ADMOB_FIXED,
    ADMOB_ADAPTIVE_ANCHORED,
    FACEBOOK_BANNER,
    UNITY_BANNER
}

private data class BannerAttempt(
    val variant: BannerVariant,
    val unitId: String
)

/**
 * Policy-safe banner ad bar supporting AdMob (Anchored Adaptive & Fixed Size) ->
 * Meta Audience Network -> Unity Ads waterfall using unit IDs loaded from
 * Firebase Realtime Database (/ad_config). Collapses cleanly to 0dp when unconfigured or unfilled.
 */
@Composable
fun AdBannerBar(
    config: AdRemoteConfig,
    sdksInitialized: Boolean,
    adsRemoved: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (adsRemoved || !config.adsEnabled || !config.bannerEnabled || !sdksInitialized) return
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() } ?: return

    val candidates = remember(config) {
        buildList {
            for (net in config.waterfallOrder) {
                when (net) {
                    AdNetwork.ADMOB -> {
                        val adaptive = config.admob.adaptiveBannerId
                        val fixed = config.admob.bannerId
                        if (config.bannerMode == BannerStyle.FIXED) {
                            if (fixed.isNotBlank()) add(BannerAttempt(BannerVariant.ADMOB_FIXED, fixed))
                            if (adaptive.isNotBlank() && adaptive != fixed) {
                                add(BannerAttempt(BannerVariant.ADMOB_ADAPTIVE_ANCHORED, adaptive))
                            }
                        } else {
                            if (adaptive.isNotBlank()) add(BannerAttempt(BannerVariant.ADMOB_ADAPTIVE_ANCHORED, adaptive))
                            if (fixed.isNotBlank() && fixed != adaptive) {
                                add(BannerAttempt(BannerVariant.ADMOB_FIXED, fixed))
                            }
                        }
                    }
                    AdNetwork.FACEBOOK -> {
                        if (config.facebook.bannerId.isNotBlank()) {
                            add(BannerAttempt(BannerVariant.FACEBOOK_BANNER, config.facebook.bannerId))
                        }
                    }
                    AdNetwork.UNITY -> {
                        if (config.unity.gameId.isNotBlank() && config.unity.bannerId.isNotBlank()) {
                            add(BannerAttempt(BannerVariant.UNITY_BANNER, config.unity.bannerId))
                        }
                    }
                }
            }
        }
    }
    if (candidates.isEmpty()) return

    var attemptIndex by remember(candidates, config) { mutableIntStateOf(0) }
    var bannerLoaded by remember(candidates, config) { mutableStateOf(false) }

    val activeAttempt = candidates.getOrNull(attemptIndex) ?: return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (bannerLoaded) {
                    Modifier
                        .background(Color(0xCC0D0424))
                        .padding(vertical = 2.dp)
                        .heightIn(min = 50.dp)
                } else {
                    Modifier.heightIn(max = 1.dp)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        keyedBannerView(
            activity = activity,
            attempt = activeAttempt,
            onLoaded = { bannerLoaded = true },
            onFailed = {
                bannerLoaded = false
                if (attemptIndex + 1 < candidates.size) {
                    attemptIndex++
                }
            }
        )
    }
}

@Composable
private fun keyedBannerView(
    activity: Activity,
    attempt: BannerAttempt,
    onLoaded: () -> Unit,
    onFailed: () -> Unit
) {
    val container = remember(activity, attempt) { FrameLayout(activity) }

    DisposableEffect(activity, attempt) {
        container.removeAllViews()
        var admobView: AdView? = null
        var metaView: MetaAdView? = null
        var unityView: BannerView? = null

        when (attempt.variant) {
            BannerVariant.ADMOB_FIXED,
            BannerVariant.ADMOB_ADAPTIVE_ANCHORED -> {
                val adSize = if (attempt.variant == BannerVariant.ADMOB_ADAPTIVE_ANCHORED) {
                    val metrics = activity.resources.displayMetrics
                    val adWidthDp = (metrics.widthPixels / metrics.density).toInt().coerceAtLeast(320)
                    AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, adWidthDp)
                } else {
                    AdSize.BANNER
                }
                val view = AdView(activity).apply {
                    adUnitId = attempt.unitId
                    setAdSize(adSize)
                    adListener = object : AdListener() {
                        override fun onAdLoaded() {
                            onLoaded()
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            onFailed()
                        }
                    }
                }
                container.addView(view)
                view.loadAd(AdRequest.Builder().build())
                admobView = view
            }
            BannerVariant.FACEBOOK_BANNER -> {
                val view = MetaAdView(activity, attempt.unitId, MetaAdSize.BANNER_HEIGHT_50)
                val listener = object : MetaAdListener {
                    override fun onAdLoaded(ad: MetaAd?) {
                        onLoaded()
                    }

                    override fun onError(ad: MetaAd?, error: MetaAdError?) {
                        onFailed()
                    }

                    override fun onAdClicked(ad: MetaAd?) {}
                    override fun onLoggingImpression(ad: MetaAd?) {}
                }
                container.addView(view)
                view.loadAd(view.buildLoadAdConfig().withAdListener(listener).build())
                metaView = view
            }
            BannerVariant.UNITY_BANNER -> {
                val view = BannerView(activity, attempt.unitId, UnityBannerSize(320, 50))
                view.listener = object : BannerView.IListener {
                    override fun onBannerLoaded(banner: BannerView) {
                        onLoaded()
                    }

                    override fun onBannerShown(banner: BannerView) {}
                    override fun onBannerClick(banner: BannerView) {}
                    override fun onBannerFailedToLoad(banner: BannerView, error: BannerErrorInfo) {
                        onFailed()
                    }

                    override fun onBannerLeftApplication(banner: BannerView) {}
                }
                container.addView(view)
                view.load()
                unityView = view
            }
        }

        onDispose {
            runCatching { admobView?.destroy() }
            runCatching { metaView?.destroy() }
            runCatching { unityView?.destroy() }
            container.removeAllViews()
        }
    }

    AndroidView(
        factory = { container },
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * Scroll-friendly Inline Adaptive Banner card backed by Firebase RTDB `adaptive_banner_id`.
 */
@Composable
fun InlineAdaptiveBannerCard(
    unitId: String,
    modifier: Modifier = Modifier
) {
    if (unitId.isBlank()) return
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() } ?: return
    var loaded by remember(unitId) { mutableStateOf(false) }
    val container = remember(activity, unitId) { FrameLayout(activity) }

    DisposableEffect(activity, unitId) {
        container.removeAllViews()
        val metrics = activity.resources.displayMetrics
        val adWidthDp = ((metrics.widthPixels / metrics.density) - 28f).toInt().coerceAtLeast(300)
        val inlineSize = AdSize.getCurrentOrientationInlineAdaptiveBannerAdSize(activity, adWidthDp)
        val adView = AdView(activity).apply {
            adUnitId = unitId
            setAdSize(inlineSize)
            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    loaded = true
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loaded = false
                }
            }
        }
        container.addView(adView)
        adView.loadAd(AdRequest.Builder().build())
        onDispose {
            runCatching { adView.destroy() }
            container.removeAllViews()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (loaded) Modifier.padding(vertical = 2.dp) else Modifier.heightIn(max = 1.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (loaded) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = ElectricCyan.copy(alpha = 0.4f)
            ) {
                AndroidView(
                    factory = { container },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .padding(vertical = 4.dp)
                )
            }
        } else {
            AndroidView(factory = { container }, modifier = Modifier.fillMaxWidth())
        }
    }
}

/**
 * Policy-compliant Native Ad card with explicit "Ad" badge, MediaView, AdChoices,
 * waterfall fallback (AdMob -> Meta Audience Network), and optional Inline Adaptive Banner
 * fallback when RTDB specifies `banner_mode: "inline"` or omits `native_id`.
 */
@Composable
fun NativeAdCard(
    config: AdRemoteConfig,
    sdksInitialized: Boolean,
    adsRemoved: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (adsRemoved || !config.adsEnabled || !sdksInitialized) return
    val useInlineFallback = (!config.nativeEnabled || config.admob.nativeId.isBlank()) &&
        config.bannerEnabled && config.admob.adaptiveBannerId.isNotBlank()
    if (!config.nativeEnabled && !useInlineFallback) return

    if (useInlineFallback || (config.bannerMode == BannerStyle.INLINE && config.admob.adaptiveBannerId.isNotBlank())) {
        InlineAdaptiveBannerCard(
            unitId = config.admob.adaptiveBannerId,
            modifier = modifier
        )
        return
    }

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() } ?: return

    val candidates = remember(config) {
        config.waterfallOrder.filter { net ->
            when (net) {
                AdNetwork.ADMOB -> config.admob.nativeId.isNotBlank()
                AdNetwork.FACEBOOK -> config.facebook.nativeId.isNotBlank()
                AdNetwork.UNITY -> false // Unity does not support standard NativeAd templates
            }
        }
    }
    if (candidates.isEmpty()) return

    var attemptIndex by remember(candidates, config) { mutableIntStateOf(0) }
    var loadedAdMob by remember(candidates, config) { mutableStateOf<NativeAd?>(null) }
    var loadedMeta by remember(candidates, config) { mutableStateOf<MetaNativeAd?>(null) }

    val activeNetwork = candidates.getOrNull(attemptIndex) ?: return

    DisposableEffect(activity, activeNetwork, config) {
        var currentAdMob: NativeAd? = null
        var currentMeta: MetaNativeAd? = null
        var disposed = false

        when (activeNetwork) {
            AdNetwork.ADMOB -> {
                val options = NativeAdOptions.Builder()
                    .setRequestMultipleImages(false)
                    .build()
                val loader = AdLoader.Builder(activity, config.admob.nativeId)
                    .forNativeAd { ad ->
                        if (disposed) {
                            ad.destroy()
                            return@forNativeAd
                        }
                        currentAdMob?.destroy()
                        currentAdMob = ad
                        loadedAdMob = ad
                    }
                    .withAdListener(object : AdListener() {
                        override fun onAdFailedToLoad(err: LoadAdError) {
                            if (!disposed && attemptIndex + 1 < candidates.size) {
                                attemptIndex++
                            }
                        }
                    })
                    .withNativeAdOptions(options)
                    .build()
                loader.loadAd(AdRequest.Builder().build())
            }
            AdNetwork.FACEBOOK -> {
                val nativeAd = MetaNativeAd(activity, config.facebook.nativeId)
                currentMeta = nativeAd
                val listener = object : MetaNativeAdListener {
                    override fun onAdLoaded(ad: MetaAd?) {
                        if (disposed || ad !== nativeAd) return
                        loadedMeta = nativeAd
                    }

                    override fun onError(ad: MetaAd?, error: MetaAdError?) {
                        if (!disposed && attemptIndex + 1 < candidates.size) {
                            attemptIndex++
                        }
                    }

                    override fun onAdClicked(ad: MetaAd?) {}
                    override fun onLoggingImpression(ad: MetaAd?) {}
                    override fun onMediaDownloaded(ad: MetaAd?) {}
                }
                nativeAd.loadAd(nativeAd.buildLoadAdConfig().withAdListener(listener).build())
            }
            AdNetwork.UNITY -> Unit
        }

        onDispose {
            disposed = true
            runCatching { currentAdMob?.destroy() }
            runCatching { currentMeta?.destroy() }
            loadedAdMob = null
            loadedMeta = null
        }
    }

    val admob = loadedAdMob
    val meta = loadedMeta
    if (admob == null && meta == null) return

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = ElectricCyan.copy(alpha = 0.4f)
    ) {
        if (admob != null) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp)),
                factory = { ctx ->
                    val adView = LayoutInflater.from(ctx).inflate(R.layout.view_admob_native_ad, null) as NativeAdView
                    bindAdMobNativeView(admob, adView)
                    adView
                },
                update = { adView ->
                    bindAdMobNativeView(admob, adView)
                }
            )
        } else if (meta != null) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp)),
                factory = { ctx ->
                    val root = LayoutInflater.from(ctx).inflate(R.layout.view_meta_native_ad, null) as MetaNativeAdLayout
                    bindMetaNativeView(ctx, meta, root)
                    root
                }
            )
        }
    }
}

private fun bindAdMobNativeView(ad: NativeAd, adView: NativeAdView) {
    val headlineView = adView.findViewById<TextView>(R.id.ad_headline)
    val bodyView = adView.findViewById<TextView>(R.id.ad_body)
    val advertiserView = adView.findViewById<TextView>(R.id.ad_advertiser)
    val iconView = adView.findViewById<ImageView>(R.id.ad_app_icon)
    val mediaView = adView.findViewById<MediaView>(R.id.ad_media)
    val ctaView = adView.findViewById<Button>(R.id.ad_call_to_action)

    adView.headlineView = headlineView
    adView.bodyView = bodyView
    adView.advertiserView = advertiserView
    adView.iconView = iconView
    adView.mediaView = mediaView
    adView.callToActionView = ctaView

    headlineView.text = ad.headline ?: ""
    advertiserView.text = ad.advertiser ?: ad.store ?: "Sponsored"

    if (ad.body != null) {
        bodyView.visibility = View.VISIBLE
        bodyView.text = ad.body
    } else {
        bodyView.visibility = View.GONE
    }

    if (ad.icon != null) {
        iconView.visibility = View.VISIBLE
        iconView.setImageDrawable(ad.icon?.drawable)
    } else {
        iconView.visibility = View.GONE
    }

    if (ad.callToAction != null) {
        ctaView.visibility = View.VISIBLE
        ctaView.text = ad.callToAction
    } else {
        ctaView.visibility = View.GONE
    }

    adView.setNativeAd(ad)
}

private fun bindMetaNativeView(context: Context, ad: MetaNativeAd, root: MetaNativeAdLayout) {
    ad.unregisterView()
    val container = root.findViewById<LinearLayout>(R.id.meta_ad_container)
    val title = root.findViewById<TextView>(R.id.meta_native_ad_title)
    val sponsored = root.findViewById<TextView>(R.id.meta_native_ad_sponsored)
    val body = root.findViewById<TextView>(R.id.meta_native_ad_body)
    val media = root.findViewById<MetaMediaView>(R.id.meta_native_ad_media)
    val icon = root.findViewById<MetaMediaView>(R.id.meta_native_ad_icon)
    val cta = root.findViewById<Button>(R.id.meta_native_ad_call_to_action)
    val choicesContainer = root.findViewById<FrameLayout>(R.id.meta_ad_choices_container)

    title.text = ad.advertiserName ?: ""
    sponsored.text = ad.sponsoredTranslation ?: "Sponsored"
    body.text = ad.adBodyText ?: ""
    cta.text = ad.adCallToAction ?: "Learn More"
    cta.visibility = if (ad.hasCallToAction()) View.VISIBLE else View.GONE

    choicesContainer.removeAllViews()
    choicesContainer.addView(MetaAdOptionsView(context, ad, root))

    val clickableViews = arrayListOf<View>(title, cta, media)
    ad.registerViewForInteraction(container, media, icon, clickableViews)
}

package com.example.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.consumePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class IapProductSpec(
    val productId: String,
    val title: String,
    val subtitle: String,
    val badge: String?,
    val isConsumable: Boolean,
    val referencePriceLabel: String
)

data class IapStoreUiState(
    val isPlayBillingReady: Boolean = false,
    val isQueryingProducts: Boolean = false,
    val isPurchasing: Boolean = false,
    val formattedPrices: Map<String, String> = emptyMap(),
    val statusMessage: String = "Connecting to Google Play Billing..."
)

object PlayBillingCatalog {
    const val SKU_REMOVE_ADS = "remove_ads"
    const val SKU_STARTER_BUNDLE = "starter_bundle"
    const val SKU_GEMS_POUCH = "gems_pouch"
    const val SKU_GEMS_CHEST = "gems_chest"
    const val SKU_GEMS_MEGA = "gems_mega"
    const val SKU_COINS_VAULT = "coins_vault"

    val products: List<IapProductSpec> = listOf(
        IapProductSpec(
            productId = SKU_REMOVE_ADS,
            title = "Ad-Free Cosmic Pass",
            subtitle = "Permanently removes Banner, Native & Interstitial ads + 250 Coins & 15 Gems",
            badge = "BEST VALUE",
            isConsumable = false,
            referencePriceLabel = "Play Store"
        ),
        IapProductSpec(
            productId = SKU_STARTER_BUNDLE,
            title = "Cosmic Starter Bundle",
            subtitle = "1,000 Coins + 45 Gems + 3 Keys + All 7 Boosters",
            badge = "POPULAR",
            isConsumable = true,
            referencePriceLabel = "Play Store"
        ),
        IapProductSpec(
            productId = SKU_GEMS_POUCH,
            title = "25 Gems Pouch",
            subtitle = "Unlock Themes, Particle FX & Avatars",
            badge = null,
            isConsumable = true,
            referencePriceLabel = "Play Store"
        ),
        IapProductSpec(
            productId = SKU_GEMS_CHEST,
            title = "80 Gems + 150 Coins",
            subtitle = "Mid-tier cosmic vault pack",
            badge = "+15% BONUS",
            isConsumable = true,
            referencePriceLabel = "Play Store"
        ),
        IapProductSpec(
            productId = SKU_GEMS_MEGA,
            title = "220 Gems + 500 Coins + 2 Keys",
            subtitle = "Supernova collector treasury",
            badge = "MEGA",
            isConsumable = true,
            referencePriceLabel = "Play Store"
        ),
        IapProductSpec(
            productId = SKU_COINS_VAULT,
            title = "1,500 Coins Cache",
            subtitle = "Stock up on Ball Skins, Tubes & Boosters",
            badge = null,
            isConsumable = true,
            referencePriceLabel = "Play Store"
        )
    )

    fun byId(productId: String): IapProductSpec? = products.firstOrNull { it.productId == productId }
}

/**
 * Production Google Play Billing Library (v9.1.0) client managing one-time
 * consumable packs and non-consumable Remove Ads entitlement.
 */
class PlayBillingManager(
    context: Context,
    private val onGrantEntitlement: suspend (productId: String, purchaseToken: String, quantity: Int, isRestore: Boolean) -> Unit,
    private val onStatusNotice: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _storeState = MutableStateFlow(IapStoreUiState())
    val storeState: StateFlow<IapStoreUiState> = _storeState.asStateFlow()

    private val productDetailsById = mutableMapOf<String, ProductDetails>()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingResponseCode.OK -> {
                _storeState.value = _storeState.value.copy(isPurchasing = false)
                if (!purchases.isNullOrEmpty()) {
                    scope.launch {
                        purchases.forEach { purchase ->
                            processPurchase(purchase, isRestore = false)
                        }
                    }
                }
            }
            BillingResponseCode.USER_CANCELED -> {
                _storeState.value = _storeState.value.copy(isPurchasing = false)
                onStatusNotice("Purchase cancelled.")
            }
            BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _storeState.value = _storeState.value.copy(isPurchasing = false)
                onStatusNotice("Item already owned — restoring purchase...")
                refreshPurchases()
            }
            BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingResponseCode.BILLING_UNAVAILABLE -> {
                _storeState.value = _storeState.value.copy(isPurchasing = false)
                onStatusNotice("Google Play Billing is unavailable on this device/build.")
            }
            else -> {
                _storeState.value = _storeState.value.copy(isPurchasing = false)
                onStatusNotice("Play Store status: ${billingResult.debugMessage.ifBlank { "Error ${billingResult.responseCode}" }}")
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            queryStoreProducts()
            refreshPurchases()
            return
        }
        runCatching {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingResponseCode.OK) {
                        _storeState.value = _storeState.value.copy(
                            isPlayBillingReady = true,
                            statusMessage = "Google Play Store connected"
                        )
                        queryStoreProducts()
                        refreshPurchases()
                    } else {
                        _storeState.value = _storeState.value.copy(
                            isPlayBillingReady = false,
                            statusMessage = "Play Store unavailable (code ${billingResult.responseCode}) — publish & sign with Play Console to load live prices"
                        )
                    }
                }

                override fun onBillingServiceDisconnected() {
                    // Handled automatically on next API call via enableAutoServiceReconnection()
                    _storeState.value = _storeState.value.copy(isPlayBillingReady = false)
                }
            })
        }.onFailure { err ->
            Log.w(TAG, "Billing startConnection warning: ${err.message}")
            _storeState.value = _storeState.value.copy(
                isPlayBillingReady = false,
                statusMessage = "Google Play Services unavailable in this environment"
            )
        }
    }

    fun queryStoreProducts() {
        scope.launch {
            _storeState.value = _storeState.value.copy(isQueryingProducts = true)
            val productList = PlayBillingCatalog.products.map { spec ->
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(spec.productId)
                    .setProductType(ProductType.INAPP)
                    .build()
            }
            val params = QueryProductDetailsParams.newBuilder()
                .setProductList(productList)
                .build()

            val result = withContext(Dispatchers.IO) {
                runCatching { billingClient.queryProductDetails(params) }.getOrNull()
            }

            if (result != null && result.billingResult.responseCode == BillingResponseCode.OK) {
                val priceMap = mutableMapOf<String, String>()
                val details = result.productDetailsList.orEmpty()
                details.forEach { pd ->
                    productDetailsById[pd.productId] = pd
                    val offer = pd.oneTimePurchaseOfferDetailsList?.firstOrNull()
                        ?: pd.oneTimePurchaseOfferDetails
                    if (offer != null && offer.formattedPrice.isNotBlank()) {
                        priceMap[pd.productId] = offer.formattedPrice
                    }
                }
                val msg = if (priceMap.isNotEmpty()) {
                    "Google Play live catalog synced (${priceMap.size} items)"
                } else {
                    "Play Billing ready — configure product IDs in Play Console to enable live checkout"
                }
                _storeState.value = _storeState.value.copy(
                    isPlayBillingReady = true,
                    isQueryingProducts = false,
                    formattedPrices = priceMap,
                    statusMessage = msg
                )
            } else {
                _storeState.value = _storeState.value.copy(
                    isQueryingProducts = false,
                    statusMessage = "Play Billing waiting for Play Console product setup"
                )
            }
        }
    }

    fun refreshPurchases() {
        scope.launch {
            if (!billingClient.isReady) return@launch
            val params = QueryPurchasesParams.newBuilder()
                .setProductType(ProductType.INAPP)
                .build()
            val result = withContext(Dispatchers.IO) {
                runCatching { billingClient.queryPurchasesAsync(params) }.getOrNull()
            } ?: return@launch

            if (result.billingResult.responseCode == BillingResponseCode.OK) {
                result.purchasesList.forEach { purchase ->
                    processPurchase(purchase, isRestore = true)
                }
            }
        }
    }

    fun launchPurchase(activity: Activity, productId: String) {
        if (!billingClient.isReady) {
            startConnection()
            onStatusNotice("Connecting to Google Play Store. Please try again in a moment.")
            return
        }
        val details = productDetailsById[productId]
        if (details == null) {
            queryStoreProducts()
            onStatusNotice("Product \"$productId\" is not active in Google Play Console yet.")
            return
        }

        val offerToken = details.oneTimePurchaseOfferDetailsList?.firstOrNull()?.offerToken
            ?: details.oneTimePurchaseOfferDetails?.offerToken

        val pdParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (!offerToken.isNullOrBlank()) {
            pdParamsBuilder.setOfferToken(offerToken)
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(pdParamsBuilder.build()))
            .build()

        _storeState.value = _storeState.value.copy(isPurchasing = true)
        val launchResult = billingClient.launchBillingFlow(activity, flowParams)
        if (launchResult.responseCode != BillingResponseCode.OK) {
            _storeState.value = _storeState.value.copy(isPurchasing = false)
            onStatusNotice(
                launchResult.debugMessage.ifBlank {
                    "Could not open Google Play checkout (code ${launchResult.responseCode})."
                }
            )
        }
    }

    private suspend fun processPurchase(purchase: Purchase, isRestore: Boolean) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PENDING -> {
                if (!isRestore) {
                    onStatusNotice("Purchase is pending in Google Play. Rewards unlock once payment clears.")
                }
                return
            }
            Purchase.PurchaseState.UNSPECIFIED_STATE -> return
            Purchase.PurchaseState.PURCHASED -> Unit
        }

        val productIds = purchase.products
        if (productIds.isEmpty()) return

        for (productId in productIds) {
            val spec = PlayBillingCatalog.byId(productId) ?: continue
            onGrantEntitlement(productId, purchase.purchaseToken, purchase.quantity.coerceAtLeast(1), isRestore)

            if (spec.isConsumable) {
                val consumeParams = ConsumeParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                withContext(Dispatchers.IO) {
                    runCatching { billingClient.consumePurchase(consumeParams) }
                }
            } else if (!purchase.isAcknowledged) {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                withContext(Dispatchers.IO) {
                    runCatching { billingClient.acknowledgePurchase(ackParams) }
                }
            }
        }
    }

    fun endConnection() {
        runCatching { billingClient.endConnection() }
    }

    companion object {
        private const val TAG = "PlayBillingManager"
    }
}

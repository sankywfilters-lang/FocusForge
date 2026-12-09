package com.example.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.data.preferences.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlayProductOffer(
    val productId: String,
    val title: String,
    val formattedPrice: String,
    val billingPeriodLabel: String,
    val productDetails: ProductDetails,
    val offerToken: String?
)

enum class BillingConnectionStatus {
    CONNECTING,
    CONNECTED,
    UNAVAILABLE
}

data class BillingState(
    val connectionStatus: BillingConnectionStatus = BillingConnectionStatus.CONNECTING,
    val offers: List<PlayProductOffer> = emptyList(),
    val statusMessage: String? = null,
    val isQuerying: Boolean = false
)

class BillingManager(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository
) : PurchasesUpdatedListener {

    companion object {
        const val SKU_MONTHLY = "focusforge_pro_monthly"
        const val SKU_YEARLY = "focusforge_pro_yearly"
        const val SKU_LIFETIME = "focusforge_pro_lifetime"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(BillingState())
    val state: StateFlow<BillingState> = _state.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    init {
        connect()
    }

    fun connect() {
        if (billingClient.isReady) {
            queryProductsAndPurchases()
            return
        }
        _state.value = _state.value.copy(
            connectionStatus = BillingConnectionStatus.CONNECTING,
            isQuerying = true,
            statusMessage = null
        )
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _state.value = _state.value.copy(
                        connectionStatus = BillingConnectionStatus.CONNECTED,
                        statusMessage = null
                    )
                    queryProductsAndPurchases()
                } else {
                    _state.value = _state.value.copy(
                        connectionStatus = BillingConnectionStatus.UNAVAILABLE,
                        isQuerying = false,
                        statusMessage = "Google Play Billing unavailable (${result.debugMessage.ifBlank { "Play Store not configured" }})."
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                _state.value = _state.value.copy(
                    connectionStatus = BillingConnectionStatus.UNAVAILABLE,
                    isQuerying = false
                )
            }
        })
    }

    fun queryProductsAndPurchases() {
        if (!billingClient.isReady) {
            connect()
            return
        }
        _state.value = _state.value.copy(isQuerying = true, statusMessage = null)

        val subsParams = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(SKU_MONTHLY)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build(),
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(SKU_YEARLY)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                )
            )
            .build()

        val inAppParams = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(SKU_LIFETIME)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
            )
            .build()

        val collectedOffers = mutableListOf<PlayProductOffer>()
        billingClient.queryProductDetailsAsync(subsParams) { subsResult, subsDetails ->
            if (subsResult.responseCode == BillingClient.BillingResponseCode.OK) {
                subsDetails.forEach { details ->
                    val offer = details.subscriptionOfferDetails?.firstOrNull()
                    val price = offer?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
                    if (offer != null && price != null) {
                        collectedOffers.add(
                            PlayProductOffer(
                                productId = details.productId,
                                title = details.name,
                                formattedPrice = price,
                                billingPeriodLabel = if (details.productId == SKU_YEARLY) "per year" else "per month",
                                productDetails = details,
                                offerToken = offer.offerToken
                            )
                        )
                    }
                }
            }
            billingClient.queryProductDetailsAsync(inAppParams) { inAppResult, inAppDetails ->
                if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    inAppDetails.forEach { details ->
                        val price = details.oneTimePurchaseOfferDetails?.formattedPrice
                        if (price != null) {
                            collectedOffers.add(
                                PlayProductOffer(
                                    productId = details.productId,
                                    title = details.name,
                                    formattedPrice = price,
                                    billingPeriodLabel = "one-time",
                                    productDetails = details,
                                    offerToken = null
                                )
                            )
                        }
                    }
                }
                val message = if (collectedOffers.isEmpty()) {
                    "Google Play Billing is connected, but no FocusForge Pro products are configured in Play Console for this package."
                } else {
                    null
                }
                _state.value = _state.value.copy(
                    offers = collectedOffers,
                    isQuerying = false,
                    statusMessage = message
                )
            }
        }

        restorePurchases()
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            _state.value = _state.value.copy(
                statusMessage = "Google Play Billing is not connected. Configure Play Console to restore purchases."
            )
            return
        }

        val subsQuery = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val inAppQuery = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(subsQuery) { subsRes, subsList ->
            billingClient.queryPurchasesAsync(inAppQuery) { inAppRes, inAppList ->
                val allPurchases = subsList + inAppList
                handleVerifiedPurchases(allPurchases)
                if (subsRes.responseCode == BillingClient.BillingResponseCode.OK ||
                    inAppRes.responseCode == BillingClient.BillingResponseCode.OK
                ) {
                    val active = allPurchases.any { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                    if (!active && _state.value.offers.isNotEmpty()) {
                        _state.value = _state.value.copy(
                            statusMessage = "No active Google Play Pro purchases found for this account."
                        )
                    }
                }
            }
        }
    }

    fun launchPurchase(activity: Activity, offer: PlayProductOffer) {
        if (!billingClient.isReady) {
            _state.value = _state.value.copy(
                statusMessage = "Google Play Billing is not ready."
            )
            return
        }
        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(offer.productDetails)
        if (offer.offerToken != null) {
            productParamsBuilder.setOfferToken(offer.offerToken)
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.value = _state.value.copy(
                statusMessage = "Unable to launch Google Play checkout: ${result.debugMessage}"
            )
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    handleVerifiedPurchases(purchases)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.value = _state.value.copy(statusMessage = "Purchase canceled.")
            }
            else -> {
                _state.value = _state.value.copy(
                    statusMessage = "Google Play Billing returned code ${result.responseCode}: ${result.debugMessage}"
                )
            }
        }
    }

    private fun handleVerifiedPurchases(purchases: List<Purchase>) {
        var hasEntitledPurchase = false
        for (purchase in purchases) {
            if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                hasEntitledPurchase = true
                if (!purchase.isAcknowledged) {
                    val ackParams = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                    billingClient.acknowledgePurchase(ackParams) { }
                }
            }
        }
        scope.launch {
            preferencesRepository.setPremiumEntitled(hasEntitledPurchase)
        }
    }
}

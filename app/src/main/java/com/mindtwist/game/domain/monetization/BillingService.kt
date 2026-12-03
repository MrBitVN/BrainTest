package com.mindtwist.game.domain.monetization

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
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
import com.mindtwist.game.data.repository.ProgressRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class StoreProduct(
    val productId: String,
    val title: String,
    val description: String,
    val formattedPrice: String,
    val isConsumable: Boolean
)

sealed interface PurchaseOutcome {
    data class Success(val productId: String) : PurchaseOutcome
    data class Error(val message: String) : PurchaseOutcome
}

interface BillingService {
    val products: StateFlow<List<StoreProduct>>
    fun start()
    suspend fun purchase(activity: Activity?, productId: String): PurchaseOutcome
    suspend fun restorePurchases(): PurchaseOutcome
}

class FakeBillingService(
    private val progressRepository: ProgressRepository
) : BillingService {

    private val _products = MutableStateFlow(
        listOf(
            StoreProduct(
                productId = AdConfig.PRODUCT_REMOVE_ADS,
                title = "Remove Ads",
                description = "Enjoy Mind Twist with zero interstitial ads.",
                formattedPrice = "$2.99",
                isConsumable = false
            ),
            StoreProduct(
                productId = AdConfig.PRODUCT_BULBS_10,
                title = "10 Hint Bulbs",
                description = "Unlock 10 hints or skips.",
                formattedPrice = "$0.99",
                isConsumable = true
            ),
            StoreProduct(
                productId = AdConfig.PRODUCT_BULBS_30,
                title = "30 Hint Bulbs",
                description = "Best value pack for tricky levels!",
                formattedPrice = "$1.99",
                isConsumable = true
            )
        )
    )
    override val products: StateFlow<List<StoreProduct>> = _products.asStateFlow()

    override fun start() = Unit

    override suspend fun purchase(activity: Activity?, productId: String): PurchaseOutcome {
        return when (productId) {
            AdConfig.PRODUCT_REMOVE_ADS -> {
                progressRepository.setRemoveAds(true)
                PurchaseOutcome.Success(productId)
            }
            AdConfig.PRODUCT_BULBS_10 -> {
                progressRepository.addBulbs(10)
                PurchaseOutcome.Success(productId)
            }
            AdConfig.PRODUCT_BULBS_30 -> {
                progressRepository.addBulbs(30)
                PurchaseOutcome.Success(productId)
            }
            else -> PurchaseOutcome.Error("Unknown product: $productId")
        }
    }

    override suspend fun restorePurchases(): PurchaseOutcome {
        val current = progressRepository.getProgress()
        return if (current.removeAds) {
            PurchaseOutcome.Success(AdConfig.PRODUCT_REMOVE_ADS)
        } else {
            PurchaseOutcome.Error("No previous non-consumable purchases found.")
        }
    }
}

class PlayBillingService(
    context: Context,
    private val progressRepository: ProgressRepository
) : BillingService, PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val productDetailsMap = mutableMapOf<String, ProductDetails>()

    private val _products = MutableStateFlow(
        listOf(
            StoreProduct(AdConfig.PRODUCT_REMOVE_ADS, "Remove Ads", "No interstitial ads.", "$2.99", false),
            StoreProduct(AdConfig.PRODUCT_BULBS_10, "10 Hint Bulbs", "10 bulbs for hints & skips.", "$0.99", true),
            StoreProduct(AdConfig.PRODUCT_BULBS_30, "30 Hint Bulbs", "30 bulbs best value.", "$1.99", true)
        )
    )
    override val products: StateFlow<List<StoreProduct>> = _products.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .build()

    override fun start() {
        if (billingClient.isReady) return
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryProducts()
                    scope.launch { restorePurchases() }
                }
            }

            override fun onBillingServiceDisconnected() = Unit
        })
    }

    private fun queryProducts() {
        val productList = listOf(
            AdConfig.PRODUCT_REMOVE_ADS,
            AdConfig.PRODUCT_BULBS_10,
            AdConfig.PRODUCT_BULBS_30
        ).map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { result, detailsList ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                detailsList.forEach { productDetailsMap[it.productId] = it }
                if (detailsList.isNotEmpty()) {
                    _products.value = detailsList.map { details ->
                        StoreProduct(
                            productId = details.productId,
                            title = details.name,
                            description = details.description,
                            formattedPrice = details.oneTimePurchaseOfferDetails?.formattedPrice ?: "$0.99",
                            isConsumable = details.productId != AdConfig.PRODUCT_REMOVE_ADS
                        )
                    }
                }
            }
        }
    }

    override suspend fun purchase(activity: Activity?, productId: String): PurchaseOutcome {
        if (activity == null) return PurchaseOutcome.Error("No active screen.")
        val details = productDetailsMap[productId]
            ?: return PurchaseOutcome.Error("Store unavailable offline. Try again later.")

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .build()
                )
            )
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        return if (result.responseCode == BillingClient.BillingResponseCode.OK) {
            PurchaseOutcome.Success(productId)
        } else {
            PurchaseOutcome.Error(result.debugMessage.ifBlank { "Purchase cancelled." })
        }
    }

    override suspend fun restorePurchases(): PurchaseOutcome {
        if (!billingClient.isReady) {
            return PurchaseOutcome.Error("Play Store not connected.")
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        return suspendCancellableCoroutine { cont ->
            billingClient.queryPurchasesAsync(params) { result, purchases ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    var restored = false
                    purchases.forEach { purchase ->
                        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                            handlePurchase(purchase)
                            restored = true
                        }
                    }
                    if (cont.isActive) {
                        cont.resume(
                            if (restored) PurchaseOutcome.Success(AdConfig.PRODUCT_REMOVE_ADS)
                            else PurchaseOutcome.Error("No previous purchases found.")
                        )
                    }
                } else if (cont.isActive) {
                    cont.resume(PurchaseOutcome.Error("Failed to query purchases."))
                }
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            purchases.forEach { handlePurchase(it) }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        val productId = purchase.products.firstOrNull() ?: return

        scope.launch {
            if (productId == AdConfig.PRODUCT_REMOVE_ADS) {
                progressRepository.setRemoveAds(true)
                if (!purchase.isAcknowledged) {
                    val ack = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                    billingClient.acknowledgePurchase(ack) {}
                }
            } else {
                val bulbs = when (productId) {
                    AdConfig.PRODUCT_BULBS_10 -> 10
                    AdConfig.PRODUCT_BULBS_30 -> 30
                    else -> 0
                }
                if (bulbs > 0) {
                    progressRepository.addBulbs(bulbs)
                }
                val consume = ConsumeParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.consumeAsync(consume) { _, _ -> }
            }
        }
    }
}

package com.example.billing

import android.app.Activity
import android.content.Context
import android.util.Log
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
import com.example.domain.model.SubscriptionPlan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val TAG = "BillingManager"

object SubscriptionProducts {
    const val MONTHLY_19 = "muslim_daily_monthly_19"
    const val YEARLY_199 = "muslim_daily_yearly_199"
}

data class PlayBillingState(
    val isPlayStoreReady: Boolean = false,
    val productsById: Map<String, ProductDetails> = emptyMap(),
    val statusMessage: String? = null
)

class SubscriptionBillingManager(
    context: Context,
    private val onPlanConfirmed: (SubscriptionPlan) -> Unit
) : PurchasesUpdatedListener {

    private val _billingState = MutableStateFlow(PlayBillingState())
    val billingState: StateFlow<PlayBillingState> = _billingState.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            querySubscriptionProducts()
            queryActivePurchases()
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _billingState.update { it.copy(isPlayStoreReady = true, statusMessage = null) }
                    querySubscriptionProducts()
                    queryActivePurchases()
                } else {
                    Log.w(TAG, "Play Billing unavailable: ${result.debugMessage}")
                    _billingState.update {
                        it.copy(
                            isPlayStoreReady = false,
                            statusMessage = "Play Store billing preview mode active"
                        )
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                _billingState.update { it.copy(isPlayStoreReady = false) }
            }
        })
    }

    private fun querySubscriptionProducts() {
        val products = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(SubscriptionProducts.MONTHLY_19)
                .setProductType(BillingClient.ProductType.SUBS)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(SubscriptionProducts.YEARLY_199)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val map = queryProductDetailsResult.productDetailsList.associateBy { it.productId }
                _billingState.update { it.copy(productsById = map) }
            }
        }
    }

    fun queryActivePurchases() {
        if (!billingClient.isReady) return
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases)
            }
        }
    }

    /**
     * Launches Google Play Billing flow if the Play Console product is published and available.
     * Returns true if Play Billing sheet was launched, false if fallback preview trial should be offered.
     */
    fun launchPlayBilling(activity: Activity, plan: SubscriptionPlan): Boolean {
        val productId = when (plan) {
            SubscriptionPlan.MONTHLY_19 -> SubscriptionProducts.MONTHLY_19
            SubscriptionPlan.YEARLY_199 -> SubscriptionProducts.YEARLY_199
            SubscriptionPlan.FREE, SubscriptionPlan.TRIAL -> return false
        }
        val details = _billingState.value.productsById[productId] ?: return false
        val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken ?: return false

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(offerToken)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        return result.responseCode == BillingClient.BillingResponseCode.OK
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            handlePurchases(purchases)
        } else if (result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED) {
            _billingState.update {
                it.copy(statusMessage = result.debugMessage.ifBlank { "Purchase cancelled or unavailable" })
            }
        }
    }

    private fun handlePurchases(purchases: List<Purchase>) {
        purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }.forEach { purchase ->
            if (!purchase.isAcknowledged) {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(ackParams) { }
            }
            when {
                purchase.products.contains(SubscriptionProducts.YEARLY_199) ->
                    onPlanConfirmed(SubscriptionPlan.YEARLY_199)
                purchase.products.contains(SubscriptionProducts.MONTHLY_19) ->
                    onPlanConfirmed(SubscriptionPlan.MONTHLY_19)
            }
        }
    }

    fun endConnection() {
        runCatching { billingClient.endConnection() }
    }
}

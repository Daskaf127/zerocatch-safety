package eu.zerocatch.safety.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import eu.zerocatch.safety.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class TipProduct(
    val id: String,
    val title: String,
    val priceLabel: String,
)

class TipJarBilling(context: Context) {
    private val productsState = MutableStateFlow<List<TipProduct>>(fallbackProducts())
    val products: StateFlow<List<TipProduct>> = productsState

    private val details = mutableMapOf<String, ProductDetails>()

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases.orEmpty().forEach { consume(it) }
            }
        }
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build(),
        )
        .build()

    fun start() {
        if (!BuildConfig.ENABLE_TIP_JAR) return
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryProducts()
                }
            }

            override fun onBillingServiceDisconnected() = Unit
        })
    }

    fun launch(activity: Activity, productId: String) {
        if (!BuildConfig.ENABLE_TIP_JAR) return
        val product = details[productId] ?: return
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(product)
                        .build(),
                ),
            )
            .build()
        client.launchBillingFlow(activity, params)
    }

    fun stop() {
        if (client.isReady) client.endConnection()
    }

    private fun queryProducts() {
        val productList = PRODUCT_IDS.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(productList).build()
        client.queryProductDetailsAsync(params) { result, productDetails ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) return@queryProductDetailsAsync
            details.clear()
            productDetails.forEach { details[it.productId] = it }
            if (productDetails.isNotEmpty()) {
                productsState.value = productDetails.map { item ->
                    TipProduct(
                        id = item.productId,
                        title = item.title,
                        priceLabel = item.oneTimePurchaseOfferDetails?.formattedPrice ?: "",
                    )
                }
            }
        }
    }

    private fun consume(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        val params = ConsumeParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
        client.consumeAsync(params) { _, _ -> }
    }

    companion object {
        val PRODUCT_IDS = listOf("tip_199", "tip_499", "tip_999")

        fun fallbackProducts(): List<TipProduct> = listOf(
            TipProduct("tip_199", "€1.99", "€1.99"),
            TipProduct("tip_499", "€4.99", "€4.99"),
            TipProduct("tip_999", "€9.99", "€9.99"),
        )
    }
}

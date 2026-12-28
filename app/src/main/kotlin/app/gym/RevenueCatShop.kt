package app.gym

import android.content.Context
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import app.gym.ui.Offer
import app.gym.ui.Paid
import app.gym.ui.Shop
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.DangerousSettings
import com.revenuecat.purchases.DeviceIdentifierCollectionMode
import com.revenuecat.purchases.PackageType
import com.revenuecat.purchases.PurchaseParams
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import com.revenuecat.purchases.PurchasesException
import com.revenuecat.purchases.PurchasesTransactionException
import com.revenuecat.purchases.awaitLogIn
import com.revenuecat.purchases.awaitLogOut
import com.revenuecat.purchases.awaitOfferings
import com.revenuecat.purchases.awaitPurchase
import com.revenuecat.purchases.awaitRestore
import com.revenuecat.purchases.awaitShowManageSubscriptions
import com.revenuecat.purchases.interfaces.UpdatedCustomerInfoListener
import com.revenuecat.purchases.models.Period

/** The name of the entitlement in RevenueCat that both subscriptions give. */
private const val PREMIUM = "premium"

class RevenueCatShop private constructor(private val context: Context) : Shop {
    private val shop get() = Purchases.sharedInstance

    override fun listen(onChange: (Paid) -> Unit) {
        shop.updatedCustomerInfoListener = UpdatedCustomerInfoListener { onChange(it.paid()) }
    }

    override suspend fun user(id: String?) {
        try {
            if (id != null) shop.awaitLogIn(id) else if (!shop.isAnonymous) shop.awaitLogOut()
        } catch (_: PurchasesException) {
            // No connection. The app tries again at its next start.
        }
    }

    override suspend fun offers(): List<Offer> = packages().map {
        val free = it.product.defaultOption?.freePhase
        Offer(it.identifier, it.packageType == PackageType.ANNUAL, it.product.price.formatted, free?.billingPeriod?.days() ?: 0)
    }

    private suspend fun packages() = shop.awaitOfferings().current?.run { listOfNotNull(annual, monthly) }.orEmpty()

    @Composable
    override fun buyer(): suspend (Offer) -> Boolean {
        val activity = LocalActivity.current!!
        return { offer ->
            try {
                shop.awaitPurchase(PurchaseParams.Builder(activity, packages().first { it.identifier == offer.id }).build())
                true
            } catch (no: PurchasesTransactionException) {
                if (!no.userCancelled) throw no
                false
            }
        }
    }

    override suspend fun restore() = shop.awaitRestore().paid() == Paid.YES

    override suspend fun manage() = shop.awaitShowManageSubscriptions(context)

    private fun CustomerInfo.paid(): Paid {
        val premium = entitlements[PREMIUM]
        return when {
            premium == null -> Paid.NO
            premium.isActive -> Paid.YES
            premium.billingIssueDetectedAt != null -> Paid.FAILED
            else -> Paid.NO
        }
    }

    /** The store may write 7 days as 1 week. */
    private fun Period.days() = value * when (unit) {
        Period.Unit.DAY -> 1
        Period.Unit.WEEK -> 7
        Period.Unit.MONTH -> 30
        Period.Unit.YEAR -> 365
        Period.Unit.UNKNOWN -> 0
    }

    companion object {
        /** Null in an app without a `shopKey`, see gradle.properties. */
        fun of(context: Context): Shop? {
            if (BuildConfig.SHOP_KEY.isEmpty()) return null
            // Our test builds are release builds, where pretend subscriptions are otherwise refused. This changes nothing for a real key.
            val settings = DangerousSettings().apply { forceAllowTestStoreInReleaseBuilds() }
            Purchases.configure(
                PurchasesConfiguration.Builder(context, BuildConfig.SHOP_KEY)
                    .dangerousSettings(settings)
                    .deviceIdentifierCollectionMode(DeviceIdentifierCollectionMode.MANUAL_ONLY)
                    .build(),
            )
            return RevenueCatShop(context)
        }
    }
}

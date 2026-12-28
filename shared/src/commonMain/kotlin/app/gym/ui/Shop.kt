package app.gym.ui

import androidx.compose.runtime.Composable

/** What the shop knows about the user's subscription. */
enum class Paid { NO, YES, /** It stopped because the store couldn't take the payment. */ FAILED }

/** One way to pay. [price] is written the way the store shows it in the user's country. No trial is offered if [trialDays] is 0. */
data class Offer(val id: String, val yearly: Boolean, val price: String, val trialDays: Int)

/** Selling the subscription. The store takes the payment and decides when it ends. */
interface Shop {
    /** Called on the main thread, at the start with what was known last, and after every change. */
    fun listen(onChange: (Paid) -> Unit)

    /** Makes the subscription follow this account to other phones. Null after signing out. */
    suspend fun user(id: String?)

    /** Fails without a connection, like buying and restoring. */
    suspend fun offers(): List<Offer>

    /** Opens the window of the store. False if the user closed it. */
    @Composable
    fun buyer(): suspend (Offer) -> Boolean

    /** Finds what the user bought before. True if it is still paid for. */
    suspend fun restore(): Boolean

    /** Opens the store where the user can cancel, or fix a payment. */
    suspend fun manage()
}

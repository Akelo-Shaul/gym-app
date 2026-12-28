package app.gym.ui

/** The moments that are counted. A name is all that is sent, with nothing about the user or the training. */
enum class Step { WORKOUT_DONE, SIGNED_IN, SAW_PRICES, SUBSCRIBED }

/** Crash reports and counts. Nothing leaves the phone until the user agrees. */
interface Reports {
    fun allow(yes: Boolean)
    fun count(step: Step)
}

package dev.focusdown.app.automation

import android.content.Context
import android.content.Intent

/**
 * Tells other apps what the timer is doing, each time its state changes: a general broadcast
 * (for Tasker, MacroDroid…) and Kustom's own variables (for KWGT/KLWP, read with
 * `$br(flipfocus, state)$`). See docs/automation.md.
 */
object StateBroadcaster {

    const val ACTION_STATE = "dev.focusdown.app.action.SESSION_STATE"

    /** The state of the timer as sent out. */
    data class State(
        /** ready, running, picked_up, paused, finished, failed or idle. */
        val state: String,
        val elapsedSeconds: Long = 0,
        /** 0 for a session without a set length. */
        val targetMinutes: Long = 0,
        /** While running: when the target is reached, in epoch millis; otherwise 0. */
        val endsAt: Long = 0,
        val category: String = "",
        /** Today's saved focus so far, in minutes. */
        val todayMinutes: Long = 0,
    ) {
        /** Rounded up, so it reads 1 until the very end; 0 without a target. */
        val minutesLeft: Long
            get() = if (targetMinutes <= 0) 0 else ((targetMinutes * 60 - elapsedSeconds).coerceAtLeast(0) + 59) / 60

        fun asPairs(): List<Pair<String, String>> = listOf(
            "state" to state,
            "minutes_left" to minutesLeft.toString(),
            "ends_at" to endsAt.toString(),
            "elapsed_seconds" to elapsedSeconds.toString(),
            "target_minutes" to targetMinutes.toString(),
            "category" to category,
            "today_minutes" to todayMinutes.toString(),
        )
    }

    fun send(context: Context, state: State) {
        val pairs = state.asPairs()
        // General broadcast: picked up by apps that register for it while running (Tasker does).
        context.sendBroadcast(
            Intent(ACTION_STATE).apply {
                pairs.forEach { (key, value) -> putExtra(key, value) }
                // Numbers as numbers too, for apps that read typed extras.
                putExtra("minutes_left_int", state.minutesLeft.toInt())
                putExtra("ends_at_millis", state.endsAt)
            },
        )
        // Kustom: sent to each of its apps by name, since Android doesn't deliver unnamed
        // broadcasts to apps that aren't listening right then.
        KUSTOM_PACKAGES.forEach { pkg ->
            context.sendBroadcast(
                Intent(KUSTOM_ACTION).setPackage(pkg)
                    .putExtra(KUSTOM_EXT_NAME, KUSTOM_NAME)
                    .putExtra(KUSTOM_VAR_NAME_ARRAY, pairs.map { it.first }.toTypedArray())
                    .putExtra(KUSTOM_VAR_VALUE_ARRAY, pairs.map { it.second }.toTypedArray()),
            )
        }
    }

    // Kustom's broadcast API: https://docs.kustom.rocks/docs/developers/send_variables_broadcast/
    private const val KUSTOM_ACTION = "org.kustom.action.SEND_VAR"
    private const val KUSTOM_EXT_NAME = "org.kustom.action.EXT_NAME"
    private const val KUSTOM_VAR_NAME_ARRAY = "org.kustom.action.VAR_NAME_ARRAY"
    private const val KUSTOM_VAR_VALUE_ARRAY = "org.kustom.action.VAR_VALUE_ARRAY"
    /** What `$br(flipfocus, …)$` reads from. */
    private const val KUSTOM_NAME = "flipfocus"
    /** KWGT, KLWP and KLCK. */
    private val KUSTOM_PACKAGES = listOf("org.kustom.widget", "org.kustom.wallpaper", "org.kustom.lockscreen")
}

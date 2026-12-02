package dev.focusdown.app.automation

import android.content.Intent

/**
 * A start request from another app. Everything is optional: what's left out comes from the
 * Quick Settings tile's default session. Read from intent extras or, for apps that can only
 * open links (KWGT's "Open link"), from a `flipfocus://start?minutes=25&category=Study` URI.
 * Values may come as text ("25", "true"), since Tasker and friends often send strings.
 */
data class AutomationRequest(
    val minutes: Int? = null,
    /** A category's name (any case) or id. */
    val category: String? = null,
    val overtime: Boolean? = null,
    val dnd: Boolean? = null,
    val noPause: Boolean? = null,
) {
    companion object {
        const val ACTION_START = "dev.focusdown.app.action.START_SESSION"
        const val EXTRA_MINUTES = "minutes"
        const val EXTRA_CATEGORY = "category"
        const val EXTRA_OVERTIME = "overtime"
        const val EXTRA_DND = "dnd"
        const val EXTRA_NO_PAUSE = "no_pause"

        /** The longest session that can be asked for, as in the Timer screen's minutes field. */
        private const val MAX_MINUTES = 999

        fun from(intent: Intent?): AutomationRequest {
            val extras = intent?.extras
            val uri = intent?.data
            fun raw(key: String): String? =
                uri?.getQueryParameter(key)?.takeIf { it.isNotBlank() } ?: extras?.get(key)?.toString()?.takeIf { it.isNotBlank() }
            fun bool(key: String): Boolean? = when (raw(key)?.trim()?.lowercase()) {
                "true", "1", "yes", "on" -> true
                "false", "0", "no", "off" -> false
                else -> null
            }
            return AutomationRequest(
                minutes = raw(EXTRA_MINUTES)?.trim()?.toIntOrNull()?.takeIf { it in 1..MAX_MINUTES },
                category = raw(EXTRA_CATEGORY)?.trim(),
                overtime = bool(EXTRA_OVERTIME),
                dnd = bool(EXTRA_DND),
                noPause = bool(EXTRA_NO_PAUSE),
            )
        }
    }
}

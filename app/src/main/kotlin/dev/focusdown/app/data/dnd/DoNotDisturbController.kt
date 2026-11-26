package dev.focusdown.app.data.dnd

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Wraps system Do Not Disturb control.
 *
 * DND is gated behind a special grant — "Notification policy access" — that the person has
 * to turn on for this app in system settings; there's no in-app runtime permission dialog
 * for it like camera or location. [ACCESS_NOTIFICATION_POLICY][android.Manifest.permission.ACCESS_NOTIFICATION_POLICY]
 * in the manifest is necessary but not sufficient — [hasAccess] reflects the actual grant.
 */
class DoNotDisturbController(context: Context) {

    private val notificationManager =
        context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    /** Whatever filter was active before [enable] changed it, so [restore] can put it back exactly. */
    private var filterBeforeEnabling: Int? = null

    fun hasAccess(): Boolean = notificationManager.isNotificationPolicyAccessGranted

    /** Intent for the system settings screen where the person grants DND access to this app. */
    fun accessSettingsIntent(): Intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

    /**
     * Silences everything but priority notifications. No-ops if [hasAccess] is false rather
     * than throwing — callers should check access up front to explain why nothing happened,
     * since a `SecurityException` here would just crash the session for an unrelated reason.
     */
    fun enable() {
        if (!hasAccess()) return
        // Once per session: the service calls this on every tick, and turning DND off by hand
        // mid-session should stick rather than be undone a second later.
        if (filterBeforeEnabling != null) return
        filterBeforeEnabling = notificationManager.currentInterruptionFilter
        notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
    }

    /** Restores whatever filter was active right before [enable] was last called. */
    fun restore() {
        if (!hasAccess()) return
        val previous = filterBeforeEnabling ?: return
        notificationManager.setInterruptionFilter(previous)
        filterBeforeEnabling = null
    }
}

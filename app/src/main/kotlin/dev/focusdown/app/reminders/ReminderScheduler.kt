package dev.focusdown.app.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import dev.focusdown.app.data.settings.Reminder
import dev.focusdown.app.data.settings.ReminderKind
import dev.focusdown.app.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import java.time.ZonedDateTime

/**
 * Sets an alarm for each reminder that's on, at its next time: to the minute with the
 * "Alarms & reminders" permission, otherwise when Android allows (it can be up to an hour
 * late, to save battery).
 */
object ReminderScheduler {

    suspend fun rescheduleAll(context: Context) = reschedule(context, SettingsRepository(context).settings.first().reminders)

    fun reschedule(context: Context, reminders: Map<ReminderKind, Reminder>) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val now = ZonedDateTime.now()
        ReminderKind.entries.forEach { kind ->
            val intent = pendingIntent(context, kind)
            alarms.cancel(intent)
            val reminder = reminders[kind]?.takeIf { it.enabled } ?: return@forEach
            val next = ReminderRules.nextTrigger(kind, reminder, now) ?: return@forEach
            val at = next.toInstant().toEpochMilli()
            if (canBeExact(context)) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
            }
        }
    }

    /** Whether reminders can go out on the minute ("Alarms & reminders", Android 12+). */
    fun canBeExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    /** The system page that allows it, for this app. */
    fun exactPermissionIntent(context: Context): Intent =
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))

    private fun pendingIntent(context: Context, kind: ReminderKind): PendingIntent = PendingIntent.getBroadcast(
        context,
        kind.ordinal,
        Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_REMIND)
            .putExtra(ReminderReceiver.EXTRA_KIND, kind.name),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

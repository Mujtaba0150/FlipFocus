package dev.focusdown.app.reminders

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dev.focusdown.app.MainActivity
import dev.focusdown.app.R
import dev.focusdown.app.data.goals.GoalHistory
import dev.focusdown.app.data.local.AppDatabase
import dev.focusdown.app.data.repository.SessionRepository
import dev.focusdown.app.data.settings.DailyCondition
import dev.focusdown.app.data.settings.ReminderKind
import dev.focusdown.app.data.settings.SettingsRepository
import dev.focusdown.app.domain.stats.StatsCalculator
import dev.focusdown.app.service.FocusForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/** A reminder's alarm went off: posts it if it applies today, then sets the next one. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMIND) return
        val kind = intent.getStringExtra(EXTRA_KIND)?.let { name -> ReminderKind.entries.firstOrNull { it.name == name } } ?: return
        val app = context.applicationContext
        val result = goAsync()
        scope.launch {
            try {
                val settings = SettingsRepository(app).settings.first()
                val reminder = settings.reminders[kind]
                // During a session the daily reminder waits, and is checked once the session ends.
                // A streak at risk can't wait: it goes out now, and is checked again after the
                // session too, in case that session is given up.
                val held = reminder?.enabled == true && FocusForegroundService.holdReminderIfSessionActive(kind)
                if (reminder?.enabled == true && (!held || kind == ReminderKind.STREAK)) {
                    message(app, kind, reminder.condition)?.let { post(app, kind, it) }
                }
                ReminderScheduler.reschedule(app, settings.reminders)
            } finally {
                result.finish()
            }
        }
    }

    private suspend fun message(context: Context, kind: ReminderKind, condition: DailyCondition): ReminderMessage? {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val sessions = SessionRepository(AppDatabase.getInstance(context)).sessions.first()
        val goals = GoalHistory(context).goalDays.first()
        val summary = StatsCalculator.calculate(sessions, today, zone, goals)
        return ReminderRules.messageFor(
            kind,
            condition,
            todaySeconds = summary.todaySeconds,
            goalSeconds = summary.todayGoalSeconds,
            streakDays = summary.currentStreakDays,
            sessionActive = false, // held until the session ends: see onReceive
        )
    }

    private fun post(context: Context, kind: ReminderKind, message: ReminderMessage) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, context.getString(R.string.reminders), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = context.getString(R.string.reminders_channel_description)
                },
            )
        }
        val (title, text) = when (message) {
            ReminderMessage.Daily -> context.getString(R.string.reminder_daily_title) to context.getString(R.string.reminder_daily_text)
            ReminderMessage.NotFocused -> context.getString(R.string.reminder_not_focused_title) to context.getString(R.string.reminder_not_focused_text)
            is ReminderMessage.Goal -> context.getString(R.string.reminder_goal_title, duration(context, message.goalSeconds - message.doneSeconds)) to
                context.getString(R.string.reminder_goal_text, duration(context, message.doneSeconds), duration(context, message.goalSeconds))
            is ReminderMessage.Streak -> context.resources.getQuantityString(R.plurals.reminder_streak_title, message.days, message.days) to
                context.getString(R.string.reminder_streak_text)
        }
        // A tap opens the app on the Timer screen.
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        @SuppressLint("MissingPermission") // checked above: areNotificationsEnabled()
        manager.notify(NOTIFICATION_ID_BASE + kind.ordinal, notification)
    }

    /** "1h 20m", as elsewhere in the app. */
    private fun duration(context: Context, seconds: Long): String {
        val hours = (seconds / 3600).toInt()
        val minutes = ((seconds % 3600) / 60).toInt()
        return when {
            hours > 0 && minutes > 0 -> context.getString(R.string.duration_h_m, hours, minutes)
            hours > 0 -> context.getString(R.string.duration_h, hours)
            else -> context.getString(R.string.duration_m, minutes)
        }
    }

    companion object {
        const val ACTION_REMIND = "dev.focusdown.app.reminders.REMIND"
        const val EXTRA_KIND = "kind"
        private const val CHANNEL_ID = "reminders"
        private const val NOTIFICATION_ID_BASE = 2000
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}

/** Alarms don't survive a restart, an app update or a clock change: they're set again here. */
class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                ReminderScheduler.rescheduleAll(app)
            } finally {
                result.finish()
            }
        }
    }
}

package dev.focusdown.app.reminders

import dev.focusdown.app.data.settings.DailyCondition
import dev.focusdown.app.data.settings.Reminder
import dev.focusdown.app.data.settings.ReminderKind
import java.time.LocalTime
import java.time.ZonedDateTime

/** What a reminder says, when it applies. */
sealed interface ReminderMessage {
    data object Daily : ReminderMessage
    data object NotFocused : ReminderMessage
    data class Goal(val doneSeconds: Long, val goalSeconds: Long) : ReminderMessage
    data class Streak(val days: Int) : ReminderMessage
}

/** When reminders fire and whether they apply: kept free of Android, so it can be tested. */
object ReminderRules {

    /**
     * The message for [kind] right now, or `null` when it doesn't apply. Nothing is sent while
     * a session is under way. [streakDays] is the current day streak, which runs through
     * yesterday while today has no focus yet.
     */
    fun messageFor(
        kind: ReminderKind,
        condition: DailyCondition,
        todaySeconds: Long,
        goalSeconds: Long,
        streakDays: Int,
        sessionActive: Boolean,
    ): ReminderMessage? {
        if (sessionActive) return null
        return when (kind) {
            ReminderKind.DAILY -> when (condition) {
                DailyCondition.ALWAYS -> ReminderMessage.Daily
                DailyCondition.NOT_FOCUSED -> if (todaySeconds == 0L) ReminderMessage.NotFocused else null
                DailyCondition.GOAL_NOT_MET -> if (goalSeconds > 0 && todaySeconds < goalSeconds) ReminderMessage.Goal(todaySeconds, goalSeconds) else null
            }
            ReminderKind.STREAK -> if (streakDays > 0 && todaySeconds == 0L) ReminderMessage.Streak(streakDays) else null
        }
    }

    /**
     * The next time [reminder] fires after [now]: its time today if that's still ahead,
     * otherwise on a following day. Only the daily reminder has days; the rest fire every day.
     */
    fun nextTrigger(kind: ReminderKind, reminder: Reminder, now: ZonedDateTime): ZonedDateTime? {
        val time = LocalTime.of(reminder.minuteOfDay / 60, reminder.minuteOfDay % 60)
        val days = if (kind == ReminderKind.DAILY) reminder.days else Reminder.ALL_DAYS
        if (days == 0) return null
        for (offset in 0L..7L) {
            val date = now.toLocalDate().plusDays(offset)
            val at = date.atTime(time).atZone(now.zone)
            if (at.isAfter(now) && Reminder(true, reminder.minuteOfDay, days).onDay(date.dayOfWeek)) return at
        }
        return null
    }
}

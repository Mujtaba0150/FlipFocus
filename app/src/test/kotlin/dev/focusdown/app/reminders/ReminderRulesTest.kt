package dev.focusdown.app.reminders

import dev.focusdown.app.data.settings.DailyCondition
import dev.focusdown.app.data.settings.Reminder
import dev.focusdown.app.data.settings.ReminderKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderRulesTest {

    private val zone = ZoneId.of("UTC")
    // 2026-11-15 is a Sunday.
    private val sundayNoon = LocalDateTime.of(2026, 11, 15, 12, 0).atZone(zone)

    @Test
    fun `streak reminder only when a streak would end today`() {
        assertEquals(ReminderMessage.Streak(4), ReminderRules.messageFor(ReminderKind.STREAK, DailyCondition.ALWAYS, 0, 0, 4, false))
        assertNull(ReminderRules.messageFor(ReminderKind.STREAK, DailyCondition.ALWAYS, 600, 0, 5, false)) // already focused
        assertNull(ReminderRules.messageFor(ReminderKind.STREAK, DailyCondition.ALWAYS, 0, 0, 0, false)) // no streak
    }

    @Test
    fun `goal reminder only while the goal isn't met`() {
        assertEquals(ReminderMessage.Goal(1800, 3600), ReminderRules.messageFor(ReminderKind.DAILY, DailyCondition.GOAL_NOT_MET, 1800, 3600, 0, false))
        assertNull(ReminderRules.messageFor(ReminderKind.DAILY, DailyCondition.GOAL_NOT_MET, 3600, 3600, 0, false))
        assertNull(ReminderRules.messageFor(ReminderKind.DAILY, DailyCondition.GOAL_NOT_MET, 0, 0, 0, false)) // no goal today
    }

    @Test
    fun `daily reminder follows its condition`() {
        assertEquals(ReminderMessage.Daily, ReminderRules.messageFor(ReminderKind.DAILY, DailyCondition.ALWAYS, 600, 0, 0, false))
        assertEquals(ReminderMessage.NotFocused, ReminderRules.messageFor(ReminderKind.DAILY, DailyCondition.NOT_FOCUSED, 0, 0, 0, false))
        assertNull(ReminderRules.messageFor(ReminderKind.DAILY, DailyCondition.NOT_FOCUSED, 600, 0, 0, false))
    }

    @Test
    fun `nothing while a session is running`() {
        ReminderKind.entries.forEach { assertNull(ReminderRules.messageFor(it, DailyCondition.ALWAYS, 0, 3600, 3, sessionActive = true)) }
    }

    @Test
    fun `next trigger is later today, else tomorrow`() {
        val evening = Reminder(true, 20 * 60)
        assertEquals(sundayNoon.withHour(20), ReminderRules.nextTrigger(ReminderKind.STREAK, evening, sundayNoon))
        val morning = Reminder(true, 9 * 60)
        assertEquals(sundayNoon.plusDays(1).withHour(9), ReminderRules.nextTrigger(ReminderKind.STREAK, morning, sundayNoon))
    }

    @Test
    fun `daily reminder skips days that are off`() {
        // Weekdays only: from Sunday noon, next is Monday 9:00.
        val weekdays = Reminder(true, 9 * 60, days = 0b0011111)
        assertEquals(sundayNoon.plusDays(1).withHour(9), ReminderRules.nextTrigger(ReminderKind.DAILY, weekdays, sundayNoon))
        assertNull(ReminderRules.nextTrigger(ReminderKind.DAILY, Reminder(true, 9 * 60, days = 0), sundayNoon))
    }
}

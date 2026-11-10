package dev.focusdown.app.domain.stats

import dev.focusdown.app.domain.model.SessionRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class MilestoneCalculatorTest {

    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 11, 15)

    private fun session(date: LocalDate, minutes: Long) = SessionRecord(
        id = 0,
        startedAtEpochMillis = date.atTime(9, 0).atZone(zone).toInstant().toEpochMilli(),
        focusedSeconds = minutes * 60,
        pickupCount = 0,
        category = null,
        notes = null,
    )

    private fun List<MilestoneProgress>.on(kind: MilestoneKind, target: Int) = single { it.milestone == Milestone(kind, target) }.reachedOn

    @Test
    fun `total time and session count are dated by the session that crossed the line`() {
        val sessions = listOf(session(today.minusDays(2), 40), session(today.minusDays(1), 30), session(today, 30))
        val result = MilestoneCalculator.calculate(sessions, GoalDays.NONE, today, zone)
        assertEquals(today.minusDays(1), result.on(MilestoneKind.TOTAL_HOURS, 1))
        assertEquals(today.minusDays(2), result.on(MilestoneKind.SESSIONS, 1))
        assertNull(result.on(MilestoneKind.SESSIONS, 10))
    }

    @Test
    fun `a day streak is dated by the day it reached the length`() {
        // Three days, a gap, then three more: the 3-day streak was first reached on day 3.
        val days = listOf(10L, 9L, 8L, 5L, 4L, 3L).map { today.minusDays(it) }
        val result = MilestoneCalculator.calculate(days.map { session(it, 10) }, GoalDays.NONE, today, zone)
        assertEquals(today.minusDays(8), result.on(MilestoneKind.DAY_STREAK, 3))
        assertNull(result.on(MilestoneKind.DAY_STREAK, 7))
    }

    @Test
    fun `goal streak skips days without a goal`() {
        // A 30 minute goal saved for each day; the 2nd day has none and is skipped.
        val start = today.minusDays(4)
        val goals = GoalDays((0L..4L).associate { start.plusDays(it) to if (it == 1L) 0L else 1800L })
        val sessions = listOf(0L, 2L, 3L).map { session(start.plusDays(it), 30) }
        val result = MilestoneCalculator.calculate(sessions, goals, today, zone)
        assertEquals(start.plusDays(3), result.on(MilestoneKind.GOAL_STREAK, 3))
    }

    @Test
    fun `newly reached lists only what this session added`() {
        val history = listOf(session(today.minusDays(1), 50))
        val before = MilestoneCalculator.calculate(history, GoalDays.NONE, today, zone)
        val after = MilestoneCalculator.calculate(history + session(today, 20), GoalDays.NONE, today, zone)
        assertEquals(listOf(Milestone(MilestoneKind.TOTAL_HOURS, 1)), MilestoneCalculator.newlyReached(before, after))
    }
}

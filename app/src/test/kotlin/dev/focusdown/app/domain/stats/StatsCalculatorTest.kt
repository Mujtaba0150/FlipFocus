package dev.focusdown.app.domain.stats

import dev.focusdown.app.domain.model.SessionCategory
import dev.focusdown.app.domain.model.SessionRecord
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class StatsCalculatorTest {

    private val zone = ZoneId.of("UTC")
    private val work = SessionCategory("work", "Work")
    private val study = SessionCategory("study", "Study")

    // 2026-11-15 is a Sunday.
    private val today = LocalDate.of(2026, 11, 15)

    private fun session(date: LocalDate, hour: Int, minutes: Long, pickups: Int = 0, category: SessionCategory? = work) =
        SessionRecord(
            id = 0,
            startedAtEpochMillis = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli(),
            focusedSeconds = minutes * 60,
            pickupCount = pickups,
            category = category,
            notes = null,
        )

    @Test
    fun `empty history yields zeros`() {
        val stats = StatsCalculator.calculate(emptyList(), today, zone)
        assertEquals(0, stats.currentStreakDays)
        assertEquals(0L, stats.totalSeconds)
        assertEquals(StatsCalculator.HEATMAP_WEEKS, stats.heatmapWeeks.size)
        assertEquals(null, stats.bestWeekday)
    }

    @Test
    fun `streak counts back from yesterday when today has nothing yet`() {
        val sessions = listOf(
            session(today.minusDays(1), 9, 25),
            session(today.minusDays(2), 9, 25),
            session(today.minusDays(4), 9, 25),
        )
        val stats = StatsCalculator.calculate(sessions, today, zone)
        assertEquals(2, stats.currentStreakDays)
        assertEquals(2, stats.bestStreakDays)
    }

    @Test
    fun `totals, week and month are bucketed correctly`() {
        val sessions = listOf(
            session(today, 10, 30, pickups = 2),
            session(today.minusDays(6), 10, 20), // Monday of this week
            session(today.minusDays(7), 10, 15), // Sunday of last week
            session(LocalDate.of(2026, 10, 31), 22, 60, category = study),
        )
        val stats = StatsCalculator.calculate(sessions, today, zone)

        assertEquals(30L * 60, stats.todaySeconds)
        assertEquals((30L + 20 + 15) * 60, stats.thisMonthSeconds)
        assertEquals((30L + 20) * 60, stats.thisWeekSeconds)
        assertEquals(15L * 60, stats.lastWeekSeconds)
        assertEquals(20L * 60, stats.thisWeekByDay[0])
        assertEquals(30L * 60, stats.thisWeekByDay[6])
        assertEquals(60L * 60, stats.longestSessionSeconds)
        assertEquals(0.5, stats.averagePickups, 0.0001)
        assertEquals(work, stats.categoryTotals.first().category)
        assertEquals(DayOfWeek.SATURDAY, stats.bestWeekday)
        assertEquals(10, stats.peakHour) // 65 min started at 10:00 vs 60 min at 22:00
    }

    @Test
    fun `week breakdown works for any past week`() {
        val sessions = listOf(
            session(LocalDate.of(2026, 11, 3), 9, 30), // Tuesday of the week before today's week
            session(LocalDate.of(2026, 11, 3), 18, 15),
            session(LocalDate.of(2026, 11, 8), 9, 10), // Sunday of that same week
        )
        val totals = StatsCalculator.dailyTotals(sessions, zone)
        val week = StatsCalculator.weekByDay(totals, StatsCalculator.weekStart(LocalDate.of(2026, 11, 5)))

        assertEquals(LocalDate.of(2026, 11, 2), StatsCalculator.weekStart(LocalDate.of(2026, 11, 8)))
        assertEquals(listOf(0L, 45L * 60, 0L, 0L, 0L, 0L, 10L * 60), week)
    }
}

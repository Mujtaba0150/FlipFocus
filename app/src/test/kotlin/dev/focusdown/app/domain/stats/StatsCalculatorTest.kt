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

    private fun sessionAt(date: LocalDate, hour: Int, minute: Int, minutes: Long) =
        SessionRecord(
            id = 0,
            startedAtEpochMillis = date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli(),
            focusedSeconds = minutes * 60,
            pickupCount = 0,
            category = work,
            notes = null,
        )

    @Test
    fun `hourly totals split a session across the hours it covers`() {
        val sessions = listOf(
            sessionAt(today, 9, 10, 20), // inside 9am
            sessionAt(today, 10, 40, 90), // 10:40–12:10 → 20m, 60m, 10m
            sessionAt(today.minusDays(1), 9, 0, 30), // another day: ignored
        )
        val hours = StatsCalculator.hourlyTotals(sessions, today, zone)
        assertEquals(24, hours.size)
        assertEquals(20L * 60, hours[9])
        assertEquals(20L * 60, hours[10])
        assertEquals(60L * 60, hours[11])
        assertEquals(10L * 60, hours[12])
        assertEquals((20L + 90L) * 60, hours.sum())
    }

    @Test
    fun `hourly totals spread a session with an end time over its whole span`() {
        // 30 minutes of focus from 9:00, paused long enough that it ended at 11:00.
        val paused = sessionAt(today, 9, 0, 30).let {
            it.copy(endedAtEpochMillis = it.startedAtEpochMillis + 2 * 60 * 60 * 1000L)
        }
        val hours = StatsCalculator.hourlyTotals(listOf(paused), today, zone)
        assertEquals(15L * 60, hours[9])
        assertEquals(15L * 60, hours[10])
        assertEquals(30L * 60, hours.sum())
    }

    @Test
    fun `hourly totals only count the selected day's part of a session crossing midnight`() {
        val crossing = sessionAt(today.minusDays(1), 23, 30, 60) // 23:30–00:30
        assertEquals(30L * 60, StatsCalculator.hourlyTotals(listOf(crossing), today, zone)[0])
        assertEquals(30L * 60, StatsCalculator.hourlyTotals(listOf(crossing), today.minusDays(1), zone)[23])
        assertEquals(30L * 60, StatsCalculator.hourlyTotals(listOf(crossing), today, zone).sum())
    }

    @Test
    fun `month by day has one slot per day of the month`() {
        val totals = mapOf(LocalDate.of(2026, 2, 1) to 60L, LocalDate.of(2026, 2, 28) to 120L, LocalDate.of(2026, 3, 1) to 999L)
        val feb = StatsCalculator.monthByDay(totals, LocalDate.of(2026, 2, 1))
        assertEquals(28, feb.size)
        assertEquals(60L, feb.first())
        assertEquals(120L, feb.last())
        assertEquals(30, StatsCalculator.monthByDay(emptyMap(), LocalDate.of(2026, 11, 1)).size)
        assertEquals(31, StatsCalculator.monthByDay(emptyMap(), LocalDate.of(2026, 12, 1)).size)
    }

    @Test
    fun `period starts and counts`() {
        assertEquals(today, StatsCalculator.periodStart(today, StatsPeriod.DAY))
        assertEquals(LocalDate.of(2026, 11, 9), StatsCalculator.periodStart(today, StatsPeriod.WEEK))
        assertEquals(LocalDate.of(2026, 11, 1), StatsCalculator.periodStart(today, StatsPeriod.MONTH))
        assertEquals(LocalDate.of(2026, 12, 1), StatsCalculator.periodEnd(LocalDate.of(2026, 11, 1), StatsPeriod.MONTH))
        val earliest = LocalDate.of(2026, 8, 14)
        assertEquals(94, StatsCalculator.periodsBetween(earliest, today, StatsPeriod.DAY))
        assertEquals(14, StatsCalculator.periodsBetween(earliest, today, StatsPeriod.WEEK))
        assertEquals(4, StatsCalculator.periodsBetween(earliest, today, StatsPeriod.MONTH))
        assertEquals(1, StatsCalculator.periodsBetween(today, today, StatsPeriod.MONTH))
    }

    @Test
    fun `weeks can start on Saturday or Sunday`() {
        // today is a Sunday.
        assertEquals(today, StatsCalculator.periodStart(today, StatsPeriod.WEEK, DayOfWeek.SUNDAY))
        assertEquals(LocalDate.of(2026, 11, 14), StatsCalculator.periodStart(today, StatsPeriod.WEEK, DayOfWeek.SATURDAY))
        assertEquals(2, StatsCalculator.periodsBetween(LocalDate.of(2026, 11, 13), today, StatsPeriod.WEEK, DayOfWeek.SATURDAY))

        val sessions = listOf(session(today.minusDays(1), 10, 30), session(today, 10, 20))
        val sunday = StatsCalculator.calculate(sessions, today, ZoneId.of("UTC"), firstDay = DayOfWeek.SUNDAY)
        assertEquals(20 * 60L, sunday.thisWeekSeconds)
        assertEquals(today, sunday.heatmapWeeks.last().first().date)
        val saturday = StatsCalculator.calculate(sessions, today, ZoneId.of("UTC"), firstDay = DayOfWeek.SATURDAY)
        assertEquals(50 * 60L, saturday.thisWeekSeconds)
        assertEquals(DayOfWeek.SATURDAY, saturday.heatmapWeeks.first().first().date.dayOfWeek)
    }

    // ---- Daily goals ----------------------------------------------------------------------

    /** 60 minutes Monday..Friday, nothing at the weekend. */
    private val weekdayGoals = DailyGoals(listOf(60, 60, 60, 60, 60, 0, 0))

    /** [goals] saved for every day from [from] up to the day before [until], and still set now. */
    private fun savedGoals(goals: DailyGoals, from: LocalDate, until: LocalDate, current: DailyGoals = goals): GoalDays {
        val saved = generateSequence(from) { it.plusDays(1) }.takeWhile { it.isBefore(until) }.associateWith { goals.secondsFor(it) }
        return GoalDays(saved, current)
    }

    private val weekdayGoalDays = savedGoals(weekdayGoals, today.minusDays(20), today)

    @Test
    fun `goal streak skips days without a goal`() {
        // today is Sunday; Fri, Thu, Wed met; the weekend has no goal.
        val sessions = listOf(
            session(today.minusDays(2), 9, 60), // Friday
            session(today.minusDays(3), 9, 75), // Thursday
            session(today.minusDays(4), 9, 60), // Wednesday
            session(today.minusDays(5), 9, 30), // Tuesday: short of the goal
        )
        val stats = StatsCalculator.calculate(sessions, today, zone, weekdayGoalDays)
        assertEquals(3, stats.currentGoalStreakDays)
        assertEquals(3, stats.bestGoalStreakDays)
        assertEquals(0L, stats.todayGoalSeconds)
    }

    @Test
    fun `today not met yet doesn't break the goal streak`() {
        val friday = today.minusDays(2)
        val monday = today.plusDays(1)
        val sessions = listOf(
            session(friday, 9, 60),
            session(monday, 9, 20), // today (Monday) so far: short of the goal
        )
        val stats = StatsCalculator.calculate(sessions, monday, zone, savedGoals(weekdayGoals, today.minusDays(20), monday))
        assertEquals(1, stats.currentGoalStreakDays)
        assertEquals(1, stats.bestGoalStreakDays)
        assertEquals(3_600L, stats.todayGoalSeconds)
    }

    @Test
    fun `a missed goal day ends the streak and goal days are marked`() {
        val sessions = listOf(
            session(today.minusDays(2), 9, 60), // Friday: met
            session(today.minusDays(3), 9, 10), // Thursday: missed
            session(today.minusDays(4), 9, 60), // Wednesday: met
            session(today.minusDays(5), 9, 60), // Tuesday: met
        )
        val stats = StatsCalculator.calculate(sessions, today, zone, weekdayGoalDays)
        assertEquals(1, stats.currentGoalStreakDays)
        assertEquals(2, stats.bestGoalStreakDays)
        val days = stats.heatmapWeeks.flatten().associateBy { it.date }
        assertEquals(true, days.getValue(today.minusDays(2)).goalMet)
        assertEquals(false, days.getValue(today.minusDays(3)).goalMet)
    }

    @Test
    fun `no goals means no goal streak`() {
        val stats = StatsCalculator.calculate(listOf(session(today, 9, 90)), today, zone)
        assertEquals(0, stats.currentGoalStreakDays)
        assertEquals(false, stats.heatmapWeeks.flatten().any { it.goalMet })
    }

    @Test
    fun `changing the goals doesn't re-judge saved days`() {
        // Friday was saved with a 60 minute goal and met it; the goal is now 120.
        val raised = DailyGoals(listOf(120, 120, 120, 120, 120, 0, 0))
        val goals = savedGoals(weekdayGoals, today.minusDays(20), today, current = raised)
        val stats = StatsCalculator.calculate(listOf(session(today.minusDays(2), 9, 60)), today, zone, goals)
        assertEquals(1, stats.currentGoalStreakDays)
        assertEquals(true, stats.heatmapWeeks.flatten().single { it.date == today.minusDays(2) }.goalMet)
    }

    @Test
    fun `days missing from the saved goals still break the goal streak`() {
        // Saved up to last Friday week (as a restored backup would leave it), then today; the
        // days in between weren't saved and nobody focused on them.
        val restored = savedGoals(weekdayGoals, today.minusDays(30), today.minusDays(8)).saved
        val goals = GoalDays(restored + (today to 0L), weekdayGoals)
        // The last saved Monday..Friday (Nov 2..6) all met their goal.
        val sessions = (9L..13L).map { session(today.minusDays(it), 9, 60) }
        val stats = StatsCalculator.calculate(sessions, today, zone, goals)
        assertEquals(0, stats.currentGoalStreakDays)
        assertEquals(5, stats.bestGoalStreakDays)
    }

    @Test
    fun `a missing day takes the goal its weekday last had`() {
        val restored = savedGoals(weekdayGoals, today.minusDays(30), today.minusDays(13)).saved
        val goals = GoalDays(restored + (today to 0L), DailyGoals(List(7) { 120 }))
        assertEquals(3_600L, goals.secondsFor(today.minusDays(5), today)) // a Tuesday
        assertEquals(0L, goals.secondsFor(today.minusDays(1), today)) // a Saturday
        assertEquals(0L, goals.secondsFor(today.minusDays(40), today)) // before goals were set
    }

    @Test
    fun `with nothing saved only today has a goal`() {
        val monday = today.plusDays(1)
        val goals = GoalDays(current = weekdayGoals)
        val sessions = listOf(session(today.minusDays(2), 9, 90), session(monday, 9, 60))
        val stats = StatsCalculator.calculate(sessions, monday, zone, goals)
        val days = stats.heatmapWeeks.flatten().associateBy { it.date }
        assertEquals(false, days.getValue(today.minusDays(2)).goalMet) // before goals were set
        assertEquals(true, days.getValue(monday).goalMet)
        assertEquals(1, stats.currentGoalStreakDays)
    }

    @Test
    fun `days after the last saved one use the current goals`() {
        // Saved up to last Monday; Tue..Fri since then follow the current goals.
        val goals = savedGoals(weekdayGoals, today.minusDays(20), today.minusDays(5))
        val sessions = (2L..5L).map { session(today.minusDays(it), 9, 60) }
        val stats = StatsCalculator.calculate(sessions, today, zone, goals)
        assertEquals(4, stats.currentGoalStreakDays)
    }
}

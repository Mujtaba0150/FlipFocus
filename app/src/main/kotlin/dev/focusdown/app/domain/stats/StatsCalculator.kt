package dev.focusdown.app.domain.stats

import dev.focusdown.app.domain.model.SessionCategory
import dev.focusdown.app.domain.model.SessionRecord
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** [goalMet]: the day had a goal and reached it. */
data class HeatmapDay(val date: LocalDate, val seconds: Long, val isFuture: Boolean, val goalMet: Boolean = false)

/**
 * Daily focus goals as set in Settings, in minutes, Monday..Sunday; 0 means no goal that
 * day. Past days are judged by [GoalDays] instead, the goals they had at the time.
 */
data class DailyGoals(val minutesByWeekday: List<Int> = List(7) { 0 }) {
    init {
        require(minutesByWeekday.size == 7) { "One goal per weekday" }
    }

    /** True once any day has a goal; with none, nothing about goals is shown. */
    val isSet: Boolean get() = minutesByWeekday.any { it > 0 }

    /** The goal for [date] in seconds, or 0 if that day has none. */
    fun secondsFor(date: LocalDate): Long = minutesByWeekday[date.dayOfWeek.value - 1] * 60L

    fun isMet(date: LocalDate, seconds: Long): Boolean = secondsFor(date).let { it > 0 && seconds >= it }

    companion object {
        val NONE = DailyGoals()
    }
}

/**
 * The goal each day had: [saved] days keep the goal they were saved with, so changing the
 * goals never re-judges them. Days after the last saved one use the [current] goals (they'd
 * be saved with those), and days before goals were first set have none.
 *
 * A day missing from the middle of the saved ones (say, a restore brought back the history
 * up to a date while a later day was already saved) had the goals of the days before it: it
 * takes the goal its weekday last had. Treating it as a day without a goal would skip it, so
 * a goal streak would carry on over days nobody focused.
 */
data class GoalDays(val saved: Map<LocalDate, Long> = emptyMap(), val current: DailyGoals = DailyGoals.NONE) {
    private val firstSaved: LocalDate? = saved.keys.minOrNull()
    private val lastSaved: LocalDate? = saved.keys.maxOrNull()

    /** The goal for [date] in seconds, or 0 if it had none. */
    fun secondsFor(date: LocalDate, today: LocalDate): Long {
        saved[date]?.let { return it }
        // Nothing saved yet: only today follows the current goals.
        val after = lastSaved ?: today.minusDays(1)
        if (date.isAfter(after)) return current.secondsFor(date)
        val first = firstSaved ?: return 0L
        if (date.isBefore(first)) return 0L
        // A gap: the same weekday's last saved goal, or failing that the last saved day's.
        var week = date.minusWeeks(1)
        while (!week.isBefore(first)) {
            saved[week]?.let { return it }
            week = week.minusWeeks(1)
        }
        var day = date.minusDays(1)
        while (!day.isBefore(first)) {
            saved[day]?.let { return it }
            day = day.minusDays(1)
        }
        return 0L
    }

    fun isMet(date: LocalDate, today: LocalDate, seconds: Long): Boolean =
        secondsFor(date, today).let { it > 0 && seconds >= it }

    /** Any goal now or in the past. */
    val isSet: Boolean get() = current.isSet || saved.values.any { it > 0 }

    companion object {
        val NONE = GoalDays()
    }
}

data class CategoryTotal(val category: SessionCategory?, val seconds: Long, val sessions: Int)

data class StatsSummary(
    val currentStreakDays: Int,
    val bestStreakDays: Int,
    /** Days in a row the goal was met; days without a goal are skipped, not breaks. */
    val currentGoalStreakDays: Int,
    val bestGoalStreakDays: Int,
    val todaySeconds: Long,
    /** Today's goal in seconds, or 0 if today has none. */
    val todayGoalSeconds: Long,
    val thisMonthSeconds: Long,
    val totalSeconds: Long,
    val sessionCount: Int,
    /** Each day of the current week, from its first day. */
    val thisWeekByDay: List<Long>,
    val thisWeekSeconds: Long,
    val lastWeekSeconds: Long,
    /** Columns are weeks (oldest first), each exactly 7 days from the week's first day. */
    val heatmapWeeks: List<List<HeatmapDay>>,
    val categoryTotals: List<CategoryTotal>,
    val averageSessionSeconds: Long,
    val longestSessionSeconds: Long,
    val averagePickups: Double,
    /** Weekday with the most total focus time, or null with no history. */
    val bestWeekday: DayOfWeek?,
    /** Hour of day (0..23) in which most focus time was started, or null with no history. */
    val peakHour: Int?,
) {
    companion object {
        val EMPTY = StatsCalculator.calculate(emptyList(), LocalDate.of(2000, 1, 3), ZoneId.of("UTC"))
    }
}

/** The span a Stats snapshot covers. */
enum class StatsPeriod { DAY, WEEK, MONTH }

/** Turns raw session history into everything the Stats screen shows. Pure — no Android types. */
object StatsCalculator {

    /**
     * First day of the [period] containing [date]: the day itself, the first day of its week
     * (weeks starting on [firstDay]), or the 1st.
     */
    fun periodStart(date: LocalDate, period: StatsPeriod, firstDay: DayOfWeek = DayOfWeek.MONDAY): LocalDate = when (period) {
        StatsPeriod.DAY -> date
        StatsPeriod.WEEK -> weekStart(date, firstDay)
        StatsPeriod.MONTH -> date.withDayOfMonth(1)
    }

    /** The day after the [period] starting [start] ends (exclusive). */
    fun periodEnd(start: LocalDate, period: StatsPeriod): LocalDate = when (period) {
        StatsPeriod.DAY -> start.plusDays(1)
        StatsPeriod.WEEK -> start.plusWeeks(1)
        StatsPeriod.MONTH -> start.plusMonths(1)
    }

    /** The [period] [offset] periods after (or, negative, before) the one starting [start]. */
    fun shiftPeriod(start: LocalDate, period: StatsPeriod, offset: Long): LocalDate = when (period) {
        StatsPeriod.DAY -> start.plusDays(offset)
        StatsPeriod.WEEK -> start.plusWeeks(offset)
        StatsPeriod.MONTH -> start.plusMonths(offset)
    }

    /** How many [period]s from the one containing [earliest] up to and including [current]'s. */
    fun periodsBetween(earliest: LocalDate, current: LocalDate, period: StatsPeriod, firstDay: DayOfWeek = DayOfWeek.MONDAY): Int {
        val from = periodStart(earliest, period, firstDay)
        val to = periodStart(current, period, firstDay)
        val unit = when (period) {
            StatsPeriod.DAY -> ChronoUnit.DAYS
            StatsPeriod.WEEK -> ChronoUnit.WEEKS
            StatsPeriod.MONTH -> ChronoUnit.MONTHS
        }
        return (unit.between(from, to).toInt() + 1).coerceAtLeast(1)
    }

    /** The sessions that started within [start] (inclusive) .. [endExclusive]. */
    fun sessionsIn(sessions: List<SessionRecord>, start: LocalDate, endExclusive: LocalDate, zone: ZoneId): List<SessionRecord> {
        val from = start.atStartOfDay(zone).toInstant().toEpochMilli()
        val to = endExclusive.atStartOfDay(zone).toInstant().toEpochMilli()
        return sessions.filter { it.startedAtEpochMillis in from until to }
    }

    /**
     * Focus seconds in each hour (0..23) of [day], split across every hour a session covers,
     * including into or out of [day] across midnight. A session with an end time spreads its
     * focus evenly from start to end, so pauses stretch it out. Older ones have no end time;
     * their focus is taken as running straight on from the start.
     */
    fun hourlyTotals(sessions: List<SessionRecord>, day: LocalDate, zone: ZoneId): List<Long> {
        val totals = DoubleArray(24)
        val dayStart = day.atStartOfDay(zone).toInstant().epochSecond
        val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant().epochSecond
        for (s in sessions) {
            if (s.focusedSeconds <= 0) continue
            val start = s.startedAtEpochMillis / 1_000L
            val end = s.endedAtEpochMillis?.div(1_000L)?.takeIf { it > start } ?: (start + s.focusedSeconds)
            // Focus per second of the session's span: 1 without pauses, less with them.
            val density = s.focusedSeconds.toDouble() / (end - start)
            var t = maxOf(start, dayStart)
            val stop = minOf(end, dayEnd)
            while (t < stop) {
                val hour = Instant.ofEpochSecond(t).atZone(zone).hour
                val nextHour = Instant.ofEpochSecond(t).atZone(zone).withMinute(0).withSecond(0).withNano(0).plusHours(1).toEpochSecond()
                val sliceEnd = minOf(nextHour, stop)
                totals[hour] += (sliceEnd - t) * density
                t = sliceEnd
            }
        }
        return totals.map { Math.round(it) }
    }

    /** Totals for each day (1st..last) of the month starting [monthStart]. */
    fun monthByDay(dailyTotals: Map<LocalDate, Long>, monthStart: LocalDate): List<Long> =
        (0 until monthStart.lengthOfMonth()).map { dailyTotals[monthStart.plusDays(it.toLong())] ?: 0L }

    /** A year, shown as two half-year strips on the Stats screen. */
    const val HEATMAP_WEEKS = 52

    /** Focus seconds per calendar day — the basis for browsing any week's snapshot. */
    fun dailyTotals(sessions: List<SessionRecord>, zone: ZoneId): Map<LocalDate, Long> =
        sessions
            .groupBy { Instant.ofEpochMilli(it.startedAtEpochMillis).atZone(zone).toLocalDate() }
            .mapValues { (_, list) -> list.sumOf { it.focusedSeconds } }

    /** The first day of the week containing [date], for weeks starting on [firstDay]. */
    fun weekStart(date: LocalDate, firstDay: DayOfWeek = DayOfWeek.MONDAY): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(firstDay))

    /** Each day's totals, first to last, for the week starting [weekStart]. */
    fun weekByDay(dailyTotals: Map<LocalDate, Long>, weekStart: LocalDate): List<Long> =
        (0L until 7L).map { dailyTotals[weekStart.plusDays(it)] ?: 0L }

    fun calculate(
        sessions: List<SessionRecord>,
        today: LocalDate,
        zone: ZoneId,
        goals: GoalDays = GoalDays.NONE,
        /** The day weeks start on: for this week, last week and the grid's rows. */
        firstDay: DayOfWeek = DayOfWeek.MONDAY,
    ): StatsSummary {
        fun dateOf(s: SessionRecord): LocalDate = Instant.ofEpochMilli(s.startedAtEpochMillis).atZone(zone).toLocalDate()

        val secondsByDate: Map<LocalDate, Long> = sessions
            .groupBy(::dateOf)
            .mapValues { (_, list) -> list.sumOf { it.focusedSeconds } }
        val activeDates = secondsByDate.filterValues { it > 0 }.keys

        // Streaks: a day counts if it has any focus time. The current streak stays alive
        // through today even if today has nothing logged *yet*.
        var current = 0
        var cursor = if (today in activeDates) today else today.minusDays(1)
        while (cursor in activeDates) {
            current++
            cursor = cursor.minusDays(1)
        }
        var best = 0
        var run = 0
        var previous: LocalDate? = null
        activeDates.sorted().forEach { date ->
            run = if (previous != null && previous!!.plusDays(1) == date) run + 1 else 1
            best = maxOf(best, run)
            previous = date
        }

        val (currentGoal, bestGoal) = goalStreaks(secondsByDate, today, goals)

        val weekStart = weekStart(today, firstDay)
        val thisWeek = (0L until 7L).map { secondsByDate[weekStart.plusDays(it)] ?: 0L }
        val lastWeekStart = weekStart.minusWeeks(1)
        val lastWeek = (0L until 7L).sumOf { secondsByDate[lastWeekStart.plusDays(it)] ?: 0L }

        val heatmapStart = weekStart.minusWeeks((HEATMAP_WEEKS - 1).toLong())
        val heatmap = (0 until HEATMAP_WEEKS).map { week ->
            (0 until 7).map { day ->
                val date = heatmapStart.plusWeeks(week.toLong()).plusDays(day.toLong())
                val seconds = secondsByDate[date] ?: 0L
                HeatmapDay(date, seconds, isFuture = date.isAfter(today), goalMet = goals.isMet(date, today, seconds))
            }
        }

        val categoryTotals = sessions
            .groupBy { it.category }
            .map { (category, list) -> CategoryTotal(category, list.sumOf { it.focusedSeconds }, list.size) }
            .sortedByDescending { it.seconds }

        val total = sessions.sumOf { it.focusedSeconds }

        val bestWeekday = sessions
            .groupBy { dateOf(it).dayOfWeek }
            .mapValues { (_, list) -> list.sumOf { it.focusedSeconds } }
            .maxByOrNull { it.value }?.key

        val peakHour = sessions
            .groupBy { Instant.ofEpochMilli(it.startedAtEpochMillis).atZone(zone).hour }
            .mapValues { (_, list) -> list.sumOf { it.focusedSeconds } }
            .maxByOrNull { it.value }?.key

        return StatsSummary(
            currentStreakDays = current,
            bestStreakDays = best,
            currentGoalStreakDays = currentGoal,
            bestGoalStreakDays = bestGoal,
            todaySeconds = secondsByDate[today] ?: 0L,
            todayGoalSeconds = goals.secondsFor(today, today),
            thisMonthSeconds = secondsByDate.filterKeys { it.year == today.year && it.month == today.month }.values.sum(),
            totalSeconds = total,
            sessionCount = sessions.size,
            thisWeekByDay = thisWeek,
            thisWeekSeconds = thisWeek.sum(),
            lastWeekSeconds = lastWeek,
            heatmapWeeks = heatmap,
            categoryTotals = categoryTotals,
            averageSessionSeconds = if (sessions.isEmpty()) 0 else total / sessions.size,
            longestSessionSeconds = sessions.maxOfOrNull { it.focusedSeconds } ?: 0,
            averagePickups = if (sessions.isEmpty()) 0.0 else sessions.sumOf { it.pickupCount }.toDouble() / sessions.size,
            bestWeekday = bestWeekday,
            peakHour = peakHour,
        )
    }

    /**
     * The current and best goal streaks: days in a row that met their goal. A day without a
     * goal is skipped (it neither counts nor breaks the run), and today only counts once it's
     * met — until then the streak carries on from yesterday, like the day streak.
     */
    internal fun goalStreaks(secondsByDate: Map<LocalDate, Long>, today: LocalDate, goals: GoalDays): Pair<Int, Int> {
        if (!goals.isSet) return 0 to 0
        fun met(date: LocalDate) = goals.isMet(date, today, secondsByDate[date] ?: 0L)
        fun hasGoal(date: LocalDate) = goals.secondsFor(date, today) > 0

        var current = 0
        var cursor = if (met(today)) today else today.minusDays(1)
        val earliest = secondsByDate.keys.minOrNull() ?: return 0 to 0
        while (!cursor.isBefore(earliest)) {
            if (hasGoal(cursor)) {
                if (!met(cursor)) break
                current++
            }
            cursor = cursor.minusDays(1)
        }

        var best = 0
        var run = 0
        var day = earliest
        while (!day.isAfter(today)) {
            if (hasGoal(day)) {
                // Today not met yet isn't a miss.
                if (met(day)) run++ else if (day != today) run = 0
                best = maxOf(best, run)
            }
            day = day.plusDays(1)
        }
        return current to best
    }
}

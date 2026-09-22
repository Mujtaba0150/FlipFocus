package dev.focusdown.app.domain.stats

import dev.focusdown.app.domain.model.SessionCategory
import dev.focusdown.app.domain.model.SessionRecord
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class HeatmapDay(val date: LocalDate, val seconds: Long, val isFuture: Boolean)

data class CategoryTotal(val category: SessionCategory?, val seconds: Long, val sessions: Int)

data class StatsSummary(
    val currentStreakDays: Int,
    val bestStreakDays: Int,
    val todaySeconds: Long,
    val thisMonthSeconds: Long,
    val totalSeconds: Long,
    val sessionCount: Int,
    /** Monday..Sunday of the current week. */
    val thisWeekByDay: List<Long>,
    val thisWeekSeconds: Long,
    val lastWeekSeconds: Long,
    /** Columns are weeks (oldest first), each exactly 7 days Monday..Sunday. */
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

/** Turns raw session history into everything the Stats screen shows. Pure — no Android types. */
object StatsCalculator {

    const val HEATMAP_WEEKS = 17

    /** Focus seconds per calendar day — the basis for browsing any week's snapshot. */
    fun dailyTotals(sessions: List<SessionRecord>, zone: ZoneId): Map<LocalDate, Long> =
        sessions
            .groupBy { Instant.ofEpochMilli(it.startedAtEpochMillis).atZone(zone).toLocalDate() }
            .mapValues { (_, list) -> list.sumOf { it.focusedSeconds } }

    /** Monday of the week containing [date]. */
    fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** Monday..Sunday totals for the week starting [weekStart]. */
    fun weekByDay(dailyTotals: Map<LocalDate, Long>, weekStart: LocalDate): List<Long> =
        (0L until 7L).map { dailyTotals[weekStart.plusDays(it)] ?: 0L }

    fun calculate(
        sessions: List<SessionRecord>,
        today: LocalDate,
        zone: ZoneId,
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

        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val thisWeek = (0L until 7L).map { secondsByDate[weekStart.plusDays(it)] ?: 0L }
        val lastWeekStart = weekStart.minusWeeks(1)
        val lastWeek = (0L until 7L).sumOf { secondsByDate[lastWeekStart.plusDays(it)] ?: 0L }

        val heatmapStart = weekStart.minusWeeks((HEATMAP_WEEKS - 1).toLong())
        val heatmap = (0 until HEATMAP_WEEKS).map { week ->
            (0 until 7).map { day ->
                val date = heatmapStart.plusWeeks(week.toLong()).plusDays(day.toLong())
                HeatmapDay(date, secondsByDate[date] ?: 0L, isFuture = date.isAfter(today))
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
            todaySeconds = secondsByDate[today] ?: 0L,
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
}

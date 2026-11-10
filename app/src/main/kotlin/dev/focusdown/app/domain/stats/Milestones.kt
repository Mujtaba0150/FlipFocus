package dev.focusdown.app.domain.stats

import dev.focusdown.app.domain.model.SessionRecord
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The kinds of milestone, each with the targets that are celebrated. */
enum class MilestoneKind(val targets: List<Int>) {
    /** Hours focused, all time. */
    TOTAL_HOURS(listOf(1, 5, 10, 25, 50, 100, 250, 500, 1000)),
    /** Days in a row with any focus. */
    DAY_STREAK(listOf(3, 7, 14, 30, 50, 100, 200, 365)),
    /** Sessions saved. */
    SESSIONS(listOf(1, 10, 50, 100, 250, 500, 1000)),
    /** Days in a row meeting the daily goal (days without one are skipped). */
    GOAL_STREAK(listOf(3, 7, 14, 30, 100)),
}

data class Milestone(val kind: MilestoneKind, val target: Int)

/** A milestone and the day it was first reached, or `null` if it hasn't been. */
data class MilestoneProgress(val milestone: Milestone, val reachedOn: LocalDate?)

/**
 * Works out milestones from the history itself rather than storing them, so they cover
 * sessions from before this existed and from backups. Deleting sessions can un-reach one.
 */
object MilestoneCalculator {

    /** Every milestone, in [MilestoneKind] then target order. */
    fun calculate(sessions: List<SessionRecord>, goals: GoalDays, today: LocalDate, zone: ZoneId): List<MilestoneProgress> {
        fun dateOf(s: SessionRecord): LocalDate = Instant.ofEpochMilli(s.startedAtEpochMillis).atZone(zone).toLocalDate()
        val ordered = sessions.sortedBy { it.startedAtEpochMillis }
        val reached = mutableMapOf<Milestone, LocalDate>()
        fun reach(kind: MilestoneKind, value: Long, date: LocalDate) {
            kind.targets.forEach { target ->
                val milestone = Milestone(kind, target)
                if (value >= target && milestone !in reached) reached[milestone] = date
            }
        }

        // Total time and session count: the session that crossed each line.
        var seconds = 0L
        ordered.forEachIndexed { index, session ->
            val date = dateOf(session)
            seconds += session.focusedSeconds
            reach(MilestoneKind.TOTAL_HOURS, seconds / 3600, date)
            reach(MilestoneKind.SESSIONS, (index + 1).toLong(), date)
        }

        // Day streak: runs of days with focus.
        val secondsByDate = ordered.groupBy(::dateOf).mapValues { (_, list) -> list.sumOf { it.focusedSeconds } }
        var run = 0
        var previous: LocalDate? = null
        secondsByDate.filterValues { it > 0 }.keys.sorted().forEach { date ->
            run = if (previous?.plusDays(1) == date) run + 1 else 1
            previous = date
            reach(MilestoneKind.DAY_STREAK, run.toLong(), date)
        }

        // Goal streak: as on the Stats screen, days without a goal neither count nor break it.
        val earliest = secondsByDate.keys.minOrNull()
        if (earliest != null && goals.isSet) {
            var goalRun = 0
            var day: LocalDate = earliest
            while (!day.isAfter(today)) {
                if (goals.secondsFor(day, today) > 0) {
                    if (goals.isMet(day, today, secondsByDate[day] ?: 0L)) {
                        goalRun++
                        reach(MilestoneKind.GOAL_STREAK, goalRun.toLong(), day)
                    } else if (day != today) {
                        goalRun = 0
                    }
                }
                day = day.plusDays(1)
            }
        }

        return MilestoneKind.entries.flatMap { kind ->
            kind.targets.map { target -> Milestone(kind, target).let { MilestoneProgress(it, reached[it]) } }
        }
    }

    /** Milestones reached with [after] that weren't with [before]: what a session just achieved. */
    fun newlyReached(before: List<MilestoneProgress>, after: List<MilestoneProgress>): List<Milestone> {
        val had = before.filter { it.reachedOn != null }.map { it.milestone }.toSet()
        return after.filter { it.reachedOn != null && it.milestone !in had }.map { it.milestone }
    }
}

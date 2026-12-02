package dev.focusdown.app.data.goals

import android.content.Context
import dev.focusdown.app.data.local.AppDatabase
import dev.focusdown.app.data.local.GoalDayEntity
import dev.focusdown.app.data.settings.SettingsRepository
import dev.focusdown.app.domain.stats.DailyGoals
import dev.focusdown.app.domain.stats.GoalDays
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/**
 * Saves the daily goal each day had, so changing the goals never re-judges a past day.
 * Days are saved from the first day a goal is set; a day's "reached" is still worked out
 * from its sessions, so deleting one re-checks it against that day's own goal.
 */
class GoalHistory(context: Context) {

    private val dao = AppDatabase.getInstance(context).goalDayDao()
    private val settingsRepository = SettingsRepository(context)

    /** The saved days and the current goals, live. */
    val goalDays: Flow<GoalDays> = combine(
        dao.observeAll(),
        settingsRepository.settings.map { it.dailyGoals }.distinctUntilChanged(),
    ) { rows, current ->
        GoalDays(rows.associate { LocalDate.parse(it.date) to it.goalSeconds }, current)
    }

    /** Saves every day up to today that isn't saved yet with the current goals. */
    suspend fun saveUpToToday() = save(settingsRepository.settings.first().dailyGoals)

    /**
     * Changes the goals: the days so far are saved with the old ones first, then today is
     * saved again with the new ones (today follows the change).
     */
    suspend fun changeGoals(change: (DailyGoals) -> DailyGoals) {
        val old = settingsRepository.settings.first().dailyGoals
        save(old)
        val new = change(old)
        settingsRepository.update { it.copy(dailyGoals = new) }
        save(new)
    }

    /**
     * Saves [goals] for the days after the last saved one, up to and including today (today is
     * saved again, so it follows the goals as they are now). Any day missing from the middle
     * of the saved ones is filled in too, with the goal [GoalDays] gives it.
     */
    private suspend fun save(goals: DailyGoals, today: LocalDate = LocalDate.now()) {
        val saved = dao.getAll().associate { LocalDate.parse(it.date) to it.goalSeconds }
        val first = saved.keys.minOrNull()
        if (first == null) {
            // Nothing saved before: the history starts the day a goal is first set.
            if (goals.isSet) dao.upsertAll(listOf(GoalDayEntity(today.toString(), goals.secondsFor(today))))
            return
        }
        val known = GoalDays(saved, goals)
        val days = generateSequence(minOf(first, today)) { it.plusDays(1) }
            .takeWhile { !it.isAfter(today) }
            .filter { it == today || it !in saved }
            .map { GoalDayEntity(it.toString(), if (it == today) goals.secondsFor(it) else known.secondsFor(it, today)) }
            .toList()
        dao.upsertAll(days)
    }
}

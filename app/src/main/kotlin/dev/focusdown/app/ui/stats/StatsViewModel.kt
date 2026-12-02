package dev.focusdown.app.ui.stats

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import dev.focusdown.app.data.settings.SettingsRepository
import dev.focusdown.app.ui.components.todayFlow
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.focusdown.app.data.local.AppDatabase
import dev.focusdown.app.data.repository.SessionRepository
import dev.focusdown.app.domain.model.SessionCategory
import dev.focusdown.app.domain.model.SessionRecord
import dev.focusdown.app.data.goals.GoalHistory
import dev.focusdown.app.domain.stats.GoalDays
import dev.focusdown.app.domain.stats.StatsCalculator
import dev.focusdown.app.domain.stats.StatsSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class StatsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SessionRepository(AppDatabase.getInstance(application))

    val sessions: StateFlow<List<SessionRecord>> =
        repository.sessions.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val categories: StateFlow<List<SessionCategory>> =
        repository.categories.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The goal each day had, past days as saved. */
    val goals: StateFlow<GoalDays> = GoalHistory(application).goalDays
        .stateIn(viewModelScope, SharingStarted.Eagerly, GoalDays.NONE)

    /** The day weeks start on, from the "First day of the week" setting. */
    private val firstDay = SettingsRepository(application).settings
        .map { it.weekStart.firstDay(application.resources.configuration.locales[0]) }
        .distinctUntilChanged()

    // Worked out again each new day too, so the streak and "today" move on at midnight.
    val summary: StateFlow<StatsSummary> = combine(repository.sessions, goals, todayFlow(application), firstDay) { sessions, goals, today, firstDay ->
        StatsCalculator.calculate(sessions, today, ZoneId.systemDefault(), goals, firstDay)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, StatsSummary.EMPTY)

    fun updateSession(record: SessionRecord) {
        viewModelScope.launch { repository.updateSession(record) }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch { repository.deleteSession(id) }
    }
}

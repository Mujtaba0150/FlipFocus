package dev.focusdown.app.ui.settings

import dev.focusdown.app.data.settings.Reminder
import dev.focusdown.app.data.settings.ReminderKind
import dev.focusdown.app.reminders.ReminderScheduler
import dev.focusdown.app.domain.stats.MilestoneCalculator
import dev.focusdown.app.domain.stats.MilestoneProgress
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.ZoneId
import dev.focusdown.app.data.goals.GoalHistory
import dev.focusdown.app.domain.stats.DailyGoals
import android.app.Application
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.focusdown.app.data.backup.BackupManager
import dev.focusdown.app.data.dnd.DoNotDisturbController
import dev.focusdown.app.data.local.AppDatabase
import dev.focusdown.app.data.repository.SessionRepository
import dev.focusdown.app.data.settings.AppSettings
import dev.focusdown.app.data.settings.RingSettings
import dev.focusdown.app.data.settings.SettingsRepository
import dev.focusdown.app.domain.model.SessionCategory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.annotation.StringRes
import dev.focusdown.app.R

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val sessionRepository = SessionRepository(AppDatabase.getInstance(application))
    private val backupManager = BackupManager(application)
    private val dndController = DoNotDisturbController(application)
    private val goalHistory = GoalHistory(application)

    val settings: StateFlow<AppSettings?> =
        settingsRepository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val presetMinutes: StateFlow<List<Int>> =
        sessionRepository.presetMinutes.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Every milestone and when it was reached, from the history. */
    val milestones: StateFlow<List<MilestoneProgress>> =
        combine(sessionRepository.sessions, goalHistory.goalDays) { sessions, goals ->
            val zone = ZoneId.systemDefault()
            MilestoneCalculator.calculate(sessions, goals, LocalDate.now(zone), zone)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val categories: StateFlow<List<SessionCategory>> =
        sessionRepository.categories.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // ---- Durations & categories (moved here from the Timer screen's "+" chips) ----------

    fun addPreset(minutes: Int) {
        if (minutes <= 0) return
        viewModelScope.launch { sessionRepository.addPreset(minutes) }
    }

    fun editPreset(oldMinutes: Int, newMinutes: Int) {
        if (newMinutes <= 0 || newMinutes == oldMinutes) return
        viewModelScope.launch { sessionRepository.replacePreset(oldMinutes, newMinutes) }
    }

    fun deletePreset(minutes: Int) {
        // Always keep at least one quick-pick on the Timer screen.
        if (presetMinutes.value.size <= 1) return
        viewModelScope.launch { sessionRepository.deletePreset(minutes) }
    }

    fun addCategory(label: String) {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { sessionRepository.addCategory(trimmed) }
    }

    fun renameCategory(category: SessionCategory, label: String) {
        val trimmed = label.trim()
        if (trimmed.isEmpty() || trimmed == category.label) return
        viewModelScope.launch { sessionRepository.renameCategory(category.id, trimmed) }
    }

    fun reorderCategories(orderedIds: List<String>) {
        viewModelScope.launch { sessionRepository.reorderCategories(orderedIds) }
    }

    fun deleteCategory(category: SessionCategory) {
        if (categories.value.size <= 1) return
        viewModelScope.launch { sessionRepository.deleteCategory(category.id) }
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }

    /** Changes one reminder, then sets its alarm (and the others') again. */
    fun updateReminder(kind: ReminderKind, change: (Reminder) -> Reminder) {
        viewModelScope.launch {
            settingsRepository.update { s ->
                val current = s.reminders[kind] ?: Reminder.default(kind)
                s.copy(reminders = s.reminders + (kind to change(current)))
            }
            ReminderScheduler.rescheduleAll(getApplication())
        }
    }

    /** Goal changes go through [GoalHistory], so past days keep the goals they had. */
    fun updateDailyGoals(change: (DailyGoals) -> DailyGoals) {
        viewModelScope.launch { goalHistory.changeGoals(change) }
    }

    fun updateRing(transform: (RingSettings) -> RingSettings) {
        viewModelScope.launch { settingsRepository.updateRing(transform) }
    }

    fun resetAppearance() = update {
        val defaults = AppSettings()
        it.copy(
            themeMode = defaults.themeMode,
            pureBlack = defaults.pureBlack,
            useDynamicColor = defaults.useDynamicColor,
            seedColor = defaults.seedColor,
            paletteStyle = defaults.paletteStyle,
            ring = defaults.ring,
            gridLayout = defaults.gridLayout,
            markMonthStarts = defaults.markMonthStarts,
            monthStartColor = defaults.monthStartColor,
            showGoalBar = defaults.showGoalBar,
            showGoalDots = defaults.showGoalDots,
        )
    }

    fun hasDndAccess(): Boolean = dndController.hasAccess()
    fun dndAccessSettingsIntent(): Intent = dndController.accessSettingsIntent()

    // ---- Data ------------------------------------------------------------------------

    fun exportCsv(uri: Uri) = runDataTask(R.string.toast_exported_csv) { backupManager.exportCsv(uri) }

    fun exportJson(uri: Uri) = runDataTask(R.string.toast_backup_saved) { backupManager.exportJson(uri) }

    fun importJson(uri: Uri) = runDataTask(null) {
        val added = backupManager.importJson(uri)
        val resources = getApplication<Application>().resources
        toast(
            if (added == 0) {
                resources.getString(R.string.toast_nothing_to_import)
            } else {
                resources.getQuantityString(R.plurals.toast_imported, added, added)
            },
        )
    }

    fun setAutoBackupFolder(uri: Uri?) {
        val resolver = getApplication<Application>().contentResolver
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        settings.value?.autoBackupFolderUri?.let { old ->
            runCatching { resolver.releasePersistableUriPermission(Uri.parse(old), flags) }
        }
        if (uri != null) {
            // Keep access across reboots so the service can write after every session.
            runCatching { resolver.takePersistableUriPermission(uri, flags) }
        }
        update { it.copy(autoBackupFolderUri = uri?.toString()) }
        if (uri != null) runDataTask(R.string.toast_auto_backup_on) { backupManager.backupToFolder(uri) }
    }

    fun backupNow() {
        val folder = settings.value?.autoBackupFolderUri ?: return
        runDataTask(R.string.toast_backed_up) { backupManager.backupToFolder(Uri.parse(folder)) }
    }

    fun clearHistory() = runDataTask(R.string.toast_history_cleared) { sessionRepository.clearHistory() }

    private fun runDataTask(@StringRes successMessage: Int?, block: suspend () -> Unit) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            runCatching { block() }
                .onSuccess { successMessage?.let { toast(app.getString(it)) } }
                .onFailure { toast(it.message ?: app.getString(R.string.error_generic)) }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
    }
}

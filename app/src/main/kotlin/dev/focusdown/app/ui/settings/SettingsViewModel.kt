package dev.focusdown.app.ui.settings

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

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val sessionRepository = SessionRepository(AppDatabase.getInstance(application))
    private val backupManager = BackupManager(application)
    private val dndController = DoNotDisturbController(application)

    val settings: StateFlow<AppSettings?> =
        settingsRepository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val presetMinutes: StateFlow<List<Int>> =
        sessionRepository.presetMinutes.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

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
        )
    }

    fun hasDndAccess(): Boolean = dndController.hasAccess()
    fun dndAccessSettingsIntent(): Intent = dndController.accessSettingsIntent()

    // ---- Data ------------------------------------------------------------------------

    fun exportCsv(uri: Uri) = runDataTask("Exported to CSV") { backupManager.exportCsv(uri) }

    fun exportJson(uri: Uri) = runDataTask("Backup saved") { backupManager.exportJson(uri) }

    fun importJson(uri: Uri) = runDataTask(null) {
        val added = backupManager.importJson(uri)
        toast(if (added == 0) "Nothing new to import" else "Imported $added session${if (added == 1) "" else "s"}")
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
        if (uri != null) runDataTask("Auto-backup on — first backup written") { backupManager.backupToFolder(uri) }
    }

    fun backupNow() {
        val folder = settings.value?.autoBackupFolderUri ?: return
        runDataTask("Backed up") { backupManager.backupToFolder(Uri.parse(folder)) }
    }

    fun clearHistory() = runDataTask("History cleared") { sessionRepository.clearHistory() }

    private fun runDataTask(successMessage: String?, block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess { successMessage?.let(::toast) }
                .onFailure { toast(it.message ?: "Something went wrong") }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(getApplication(), message, Toast.LENGTH_SHORT).show()
    }
}

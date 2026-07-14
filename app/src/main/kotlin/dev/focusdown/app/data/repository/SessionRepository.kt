package dev.focusdown.app.data.repository

import dev.focusdown.app.data.local.AppDatabase
import dev.focusdown.app.data.local.CategoryEntity
import dev.focusdown.app.data.local.PresetEntity
import dev.focusdown.app.data.local.SessionEntity
import dev.focusdown.app.domain.model.DefaultCategories
import dev.focusdown.app.domain.model.SessionCategory
import dev.focusdown.app.domain.model.SessionResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Bridges Room's entities and the domain layer — [dev.focusdown.app.service.FocusForegroundService]
 * and `HomeViewModel` each hold their own instance, both backed by the same
 * [AppDatabase] singleton, so a session recorded by the service shows up immediately as a
 * Flow emission on the ViewModel's side.
 *
 * Also owns first-run seeding: default categories and presets are inserted once, the first
 * time [ensureSeeded] finds either table empty. Simpler than a Room
 * [androidx.room.RoomDatabase.Callback], and just as effective since the inserts are
 * IGNORE-on-conflict and only actually run against a genuinely empty table.
 */
class SessionRepository(database: AppDatabase) {

    private val categoryDao = database.categoryDao()
    private val presetDao = database.presetDao()
    private val sessionDao = database.sessionDao()

    val categories: Flow<List<SessionCategory>> =
        categoryDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    val presetMinutes: Flow<List<Int>> = presetDao.observeAll()

    suspend fun ensureSeeded() {
        if (categoryDao.count() == 0) {
            categoryDao.insertAll(DefaultCategories.all.map { it.toEntity() })
        }
        if (presetDao.count() == 0) {
            presetDao.insertAll(DEFAULT_PRESET_MINUTES.map { PresetEntity(it) })
        }
    }

    /** Adds a user-defined category and returns it, ready to be selected immediately. */
    suspend fun addCategory(label: String): SessionCategory {
        val category = SessionCategory(id = "custom_${System.nanoTime()}", label = label)
        categoryDao.insert(category.toEntity())
        return category
    }

    suspend fun addPreset(minutes: Int) {
        presetDao.insert(PresetEntity(minutes))
    }

    /** Persists a completed session. Returns the new row id (useful for immediate re-categorization). */
    suspend fun recordSession(result: SessionResult): Long =
        sessionDao.insert(
            SessionEntity(
                startedAtEpochMillis = result.startedAtEpochMillis,
                focusedSeconds = result.focusedSeconds,
                pickupCount = result.pickupCount,
                categoryId = result.category.id,
            ),
        )

    /** The "change what this session counts as" edit from the (future) recent-sessions list. */
    suspend fun updateSessionCategory(sessionId: Long, category: SessionCategory) {
        sessionDao.updateCategory(sessionId, category.id)
    }

    /**
     * Re-categorizes whatever session was most recently recorded — used by the
     * session-complete dialog, which only ever needs to touch the session it's showing.
     * Safe because it's shown immediately after [recordSession] returns, with no
     * opportunity for another session to be inserted in between.
     */
    suspend fun updateLatestSessionCategory(category: SessionCategory) {
        val latest = sessionDao.getMostRecent() ?: return
        sessionDao.updateCategory(latest.id, category.id)
    }

    /** Same idea as [updateLatestSessionCategory], for the optional notes field. */
    suspend fun updateLatestSessionNotes(notes: String) {
        val latest = sessionDao.getMostRecent() ?: return
        sessionDao.updateNotes(latest.id, notes)
    }

    private fun CategoryEntity.toDomain() = SessionCategory(id = id, label = label)
    private fun SessionCategory.toEntity() = CategoryEntity(id = id, label = label)

    private companion object {
        val DEFAULT_PRESET_MINUTES = listOf(15, 25, 30, 45, 60)
    }
}

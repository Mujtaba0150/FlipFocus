package dev.focusdown.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Insert
    suspend fun insert(session: SessionEntity): Long

    @Query("SELECT * FROM sessions ORDER BY startedAtEpochMillis DESC")
    fun observeAll(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions ORDER BY id DESC LIMIT 1")
    suspend fun getMostRecent(): SessionEntity?

    /** Re-categorizes a past session — the "change what this counts as" edit. */
    @Query("UPDATE sessions SET categoryId = :categoryId WHERE id = :sessionId")
    suspend fun updateCategory(sessionId: Long, categoryId: String)

    @Query("UPDATE sessions SET notes = :notes WHERE id = :sessionId")
    suspend fun updateNotes(sessionId: Long, notes: String)
}

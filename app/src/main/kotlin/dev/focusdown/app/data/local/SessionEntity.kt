package dev.focusdown.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A persisted [dev.focusdown.app.domain.model.SessionResult]. `categoryId` is nullable with
 * `SET_NULL` on delete so that removing a category in the future doesn't take past session
 * history down with it — the session just becomes uncategorized. `notes` is filled in later,
 * from the session-complete dialog — it's never part of [dev.focusdown.app.domain.model.SessionResult]
 * itself since the engine has no concept of it.
 */
@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("categoryId")],
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtEpochMillis: Long,
    val focusedSeconds: Long,
    val pickupCount: Int,
    val categoryId: String?,
    val notes: String? = null,
    /** `null` for sessions saved before end times were kept. */
    val endedAtEpochMillis: Long? = null,
    /** The rounds of one Pomodoro share this (its start time); `null` outside a Pomodoro. */
    val pomodoroId: Long? = null,
)

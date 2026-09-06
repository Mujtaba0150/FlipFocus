package dev.focusdown.app.domain.model

/** A session as stored in history — what Stats, history, editing and backups work with. */
data class SessionRecord(
    val id: Long,
    val startedAtEpochMillis: Long,
    val focusedSeconds: Long,
    val pickupCount: Int,
    /** `null` when the session's category was deleted, or when it was imported without one. */
    val category: SessionCategory?,
    val notes: String?,
)

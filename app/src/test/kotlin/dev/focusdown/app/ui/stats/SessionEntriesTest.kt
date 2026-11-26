package dev.focusdown.app.ui.stats

import dev.focusdown.app.domain.model.SessionRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionEntriesTest {

    private fun session(id: Long, pomodoroId: Long? = null) =
        SessionRecord(id, startedAtEpochMillis = id, focusedSeconds = 60, pickupCount = 0, category = null, notes = null, pomodoroId = pomodoroId)

    @Test
    fun `a Pomodoro's rounds become one entry where its newest round was`() {
        // Newest first, as the lists are.
        val sessions = listOf(session(5), session(4, 100), session(3, 100), session(2), session(1, 50))
        val entries = sessions.toEntries()
        assertEquals(
            listOf(
                SessionEntry.Single(session(5)),
                SessionEntry.Pomodoro(listOf(session(4, 100), session(3, 100))),
                SessionEntry.Single(session(2)),
                // A Pomodoro with one saved round is shown as a plain session.
                SessionEntry.Single(session(1, 50)),
            ),
            entries,
        )
    }
}

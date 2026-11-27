package dev.focusdown.app.widget

import dev.focusdown.app.domain.engine.PomodoroPlan
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PomodoroWidgetTimelineTest {

    // The timeline on a 2x2 widget about 131 dp across: 45% of it.
    private val width = 59f

    @Test
    fun `a usual plan's timeline is shown`() {
        assertTrue(timelineReadable(PomodoroPlan(), width))
        assertTrue(timelineReadable(PomodoroPlan(rounds = 8), width))
    }

    @Test
    fun `a plan with so many rounds that its bars turn to slivers is not`() {
        assertFalse(timelineReadable(PomodoroPlan(rounds = 12), width))
    }
}

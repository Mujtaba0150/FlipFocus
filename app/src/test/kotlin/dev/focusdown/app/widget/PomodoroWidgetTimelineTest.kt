package dev.focusdown.app.widget

import dev.focusdown.app.data.settings.RingSettings
import dev.focusdown.app.domain.engine.PomodoroPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    // A 2x2 about 131 dp across: the ring 111 dp, the number 39sp, the timeline 59 by 4 dp.
    private fun gap(ring: RingSettings) = timelineGap(ring, 111.7f, 59.3f, 4f, digitsHalf = 39.5f * 0.36f, font = 39.5f)

    @Test
    fun `with room to spare, the gap is the full 30 percent of the number`() {
        assertEquals(39.5f * 0.3f, gap(RingSettings())!!, 0.01f)
    }

    @Test
    fun `a thicker ring leaves a smaller gap, but the timeline still shows`() {
        val g = gap(RingSettings(thickness = 12f, waveAmplitude = 6f))!!
        assertTrue(g < 39.5f * 0.3f && g >= 39.5f * 0.15f)
    }

    @Test
    fun `when not even the smallest gap fits, the timeline is hidden`() {
        assertNull(gap(RingSettings(thickness = 20f, waveAmplitude = 8f)))
    }
}

package dev.focusdown.app.domain.engine

import dev.focusdown.app.domain.model.SessionCategory
import dev.focusdown.app.domain.model.SessionResult
import dev.focusdown.app.domain.model.TimerPhase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PomodoroControllerTest {

    private val plan = PomodoroPlan(focusMinutes = 1, shortBreakMinutes = 1, longBreakMinutes = 2, longBreakEvery = 2, rounds = 3)

    private class Fake {
        val phases = MutableStateFlow<TimerPhase>(TimerPhase.Idle)
        val starts = mutableListOf<Boolean>()
        var stopped = 0
        var alerts = 0
    }

    private fun TestScope.controller(fake: Fake) = PomodoroController(
        scope = TestScope(StandardTestDispatcher(testScheduler)),
        phases = fake.phases,
        startRound = { fake.starts += it; fake.phases.value = TimerPhase.Running(0, 60, true) },
        stopEngine = { fake.stopped++; fake.phases.value = TimerPhase.Idle },
        onBreakOver = { fake.alerts++ },
    )

    private fun completed(seconds: Long) = TimerPhase.Completed(SessionResult(0, seconds, 0, SessionCategory(id = "test", label = "Test")))

    @Test
    fun `rounds alternate with breaks, the long one where it's due, then done`() = runTest {
        val fake = Fake()
        val pomodoro = controller(fake)
        runCurrent()
        pomodoro.start(plan)
        runCurrent()

        fake.phases.value = completed(60)
        runCurrent()
        assertEquals(PomodoroStage.BREAK, pomodoro.state.value?.stage)
        assertEquals(false, pomodoro.state.value?.longBreak)

        advanceTimeBy(60_500) // short break runs out
        assertEquals(2, pomodoro.state.value?.round)
        assertEquals(listOf(false, true), fake.starts) // round 2 waits for the flip
        assertEquals(1, fake.alerts)

        fake.phases.value = completed(60)
        runCurrent()
        assertEquals(true, pomodoro.state.value?.longBreak) // after round 2 of every 2
        pomodoro.skipBreak()
        runCurrent()
        assertEquals(1, fake.alerts) // skipping doesn't alert

        fake.phases.value = completed(60)
        runCurrent()
        val done = pomodoro.state.value!!
        assertEquals(PomodoroStage.DONE, done.stage)
        assertEquals(3, done.roundsCompleted)
        assertEquals(180L, done.focusedSeconds)
    }

    @Test
    fun `a break can be extended once`() = runTest {
        val fake = Fake()
        val pomodoro = controller(fake)
        runCurrent()
        pomodoro.start(plan)
        runCurrent()
        fake.phases.value = completed(60)
        runCurrent()

        advanceTimeBy(30_500) // halfway through the 1-minute break
        pomodoro.extendBreak()
        pomodoro.extendBreak() // the second does nothing
        assertEquals(30 + PomodoroController.EXTEND_BREAK_SECONDS, pomodoro.state.value?.breakSecondsLeft)
        assertEquals(true, pomodoro.state.value?.breakExtended)

        advanceTimeBy((30L + PomodoroController.EXTEND_BREAK_SECONDS) * 1_000 - 1_000)
        assertEquals(PomodoroStage.BREAK, pomodoro.state.value?.stage) // still on the extra time
        advanceTimeBy(1_500)
        assertEquals(2, pomodoro.state.value?.round)
        assertEquals(false, pomodoro.state.value?.breakExtended) // the next break can be extended again
    }

    @Test
    fun `a failed round can be retried`() = runTest {
        val fake = Fake()
        val pomodoro = controller(fake)
        runCurrent()
        pomodoro.start(plan)
        runCurrent()
        fake.phases.value = TimerPhase.Failed(20, 60)
        runCurrent()
        assertEquals(PomodoroStage.ROUND_FAILED, pomodoro.state.value?.stage)

        pomodoro.retryRound()
        runCurrent()
        assertEquals(PomodoroStage.FOCUS, pomodoro.state.value?.stage)
        assertEquals(1, pomodoro.state.value?.round)
        assertEquals(listOf(false, true), fake.starts)
    }

    @Test
    fun `giving up a round ends the Pomodoro`() = runTest {
        val fake = Fake()
        val pomodoro = controller(fake)
        runCurrent()
        pomodoro.start(plan)
        runCurrent()
        fake.phases.value = TimerPhase.Idle
        runCurrent()
        assertNull(pomodoro.state.value)
    }

    @Test
    fun `total time includes the breaks between rounds`() {
        // 3 rounds of 25: short (5) after round 1, long (15) after round 2.
        assertEquals(75 + 5 + 15, PomodoroPlan(25, 5, 15, longBreakEvery = 2, rounds = 3).totalMinutes)
    }
}

package dev.focusdown.app.domain.engine

import dev.focusdown.app.domain.model.OrientationState
import dev.focusdown.app.domain.model.SessionCategory
import dev.focusdown.app.domain.model.SessionConfig
import dev.focusdown.app.domain.model.TimerPhase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusTimerEngineTest {

    private val testCategory = SessionCategory(id = "test", label = "Test")

    private fun TestScope.newEngine(
        orientation: MutableStateFlow<OrientationState>,
        gracePeriodSeconds: Int = 15,
        startupGracePeriodSeconds: Int = 15,
    ) = FocusTimerEngine(
        scope = TestScope(StandardTestDispatcher(testScheduler)),
        orientationFlow = orientation,
        gracePeriodSeconds = gracePeriodSeconds,
        startupGracePeriodSeconds = startupGracePeriodSeconds,
        nowMillis = { 0L },
        clockMillis = { testScheduler.currentTime },
    )

    @Test
    fun `completes automatically when target reached and overtime disabled`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation)

        engine.start(SessionConfig(targetSeconds = 3, overtimeEnabled = false, dndEnabled = false), testCategory)
        advanceTimeBy(3_500)

        val phase = engine.phase.value
        assertTrue(phase is TimerPhase.Completed)
        phase as TimerPhase.Completed
        assertEquals(3L, phase.result.focusedSeconds)
        assertEquals(0, phase.result.pickupCount)
        assertEquals(testCategory, phase.result.category)
    }

    @Test
    fun `fails when grace period expires before target is reached`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation, gracePeriodSeconds = 3)

        engine.start(SessionConfig(targetSeconds = 60, overtimeEnabled = false, dndEnabled = false), testCategory)
        advanceTimeBy(2_500)

        orientation.value = OrientationState.FACE_UP
        advanceTimeBy(4_000) // 3s grace period fully expires, still face up

        assertEquals(TimerPhase.Failed(2, 60), engine.phase.value)
    }

    @Test
    fun `a tick that fires late, as after the CPU slept, credits the time that really passed`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        var slept = 0L
        val engine = FocusTimerEngine(
            scope = TestScope(StandardTestDispatcher(testScheduler)),
            orientationFlow = orientation,
            nowMillis = { 0L },
            clockMillis = { testScheduler.currentTime + slept },
        )

        engine.start(SessionConfig(targetSeconds = 1500, overtimeEnabled = false, dndEnabled = false), testCategory)
        advanceTimeBy(2_500)
        slept = 600_000 // the phone slept through ten minutes of this tick
        advanceTimeBy(1_000)

        assertEquals(TimerPhase.Running(603, 1500, canFail = true), engine.phase.value)

        // Sleeping past the end saves the session as exactly its target, not more.
        slept += 3_600_000
        advanceTimeBy(1_000)
        val done = engine.phase.value as TimerPhase.Completed
        assertEquals(1500L, done.result.focusedSeconds)
    }

    @Test
    fun `returning face down before grace expires resumes the run`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation, gracePeriodSeconds = 10)

        engine.start(SessionConfig(targetSeconds = 60, overtimeEnabled = false, dndEnabled = false), testCategory)
        advanceTimeBy(2_500)

        orientation.value = OrientationState.FACE_UP
        advanceTimeBy(3_500) // 3 seconds into a 10-second grace period

        orientation.value = OrientationState.FACE_DOWN
        advanceTimeBy(500)

        assertEquals(TimerPhase.Running(2, 60, canFail = true), engine.phase.value)
    }

    @Test
    fun `overtime keeps counting past target and can be manually ended`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation)

        engine.start(SessionConfig(targetSeconds = 2, overtimeEnabled = true, dndEnabled = false), testCategory)
        advanceTimeBy(2_500) // target reached at t=2000, now 500ms into overtime running

        assertEquals(TimerPhase.Running(2, 2, canFail = false), engine.phase.value)

        engine.endSession()

        val phase = engine.phase.value
        assertTrue(phase is TimerPhase.Completed)
        phase as TimerPhase.Completed
        assertEquals(2L, phase.result.focusedSeconds)
        assertEquals(0, phase.result.pickupCount)
    }

    @Test
    fun `overtime pickup ends the session immediately with no grace period`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation)

        engine.start(SessionConfig(targetSeconds = 2, overtimeEnabled = true, dndEnabled = false), testCategory)
        advanceTimeBy(2_500) // now in overtime, canFail = false

        orientation.value = OrientationState.FACE_UP
        advanceTimeBy(200) // no grace period to wait out — this should already be done

        val phase = engine.phase.value
        assertTrue(phase is TimerPhase.Completed)
        phase as TimerPhase.Completed
        assertEquals(2L, phase.result.focusedSeconds)
        assertEquals(1, phase.result.pickupCount)
    }

    @Test
    fun `freehand pickup ends the session immediately with no grace period`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation)

        engine.start(SessionConfig(targetSeconds = null, overtimeEnabled = false, dndEnabled = false), testCategory)
        advanceTimeBy(2_500)

        assertEquals(TimerPhase.Running(2, null, canFail = false), engine.phase.value)

        orientation.value = OrientationState.FACE_UP
        advanceTimeBy(200)

        val phase = engine.phase.value
        assertTrue(phase is TimerPhase.Completed)
        phase as TimerPhase.Completed
        assertEquals(2L, phase.result.focusedSeconds)
        assertEquals(1, phase.result.pickupCount)
    }

    @Test
    fun `waits in WaitingToStart when not yet face down, then begins running once flipped`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_UP)
        val engine = newEngine(orientation, startupGracePeriodSeconds = 5)

        engine.start(SessionConfig(targetSeconds = 60, overtimeEnabled = false, dndEnabled = false), testCategory)
        advanceTimeBy(2_500)

        assertEquals(TimerPhase.WaitingToStart(3), engine.phase.value)

        orientation.value = OrientationState.FACE_DOWN
        advanceTimeBy(500)

        assertEquals(TimerPhase.Running(0, 60, canFail = true), engine.phase.value)
    }

    @Test
    fun `returns to idle without failing or logging if never flipped face down in time`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_UP)
        val engine = newEngine(orientation, startupGracePeriodSeconds = 3)

        engine.start(SessionConfig(targetSeconds = 60, overtimeEnabled = false, dndEnabled = false), testCategory)
        advanceTimeBy(4_000) // 3s startup window fully expires, still face up

        assertEquals(TimerPhase.Idle, engine.phase.value)
        assertTrue(engine.startMissed.value)

        // A new start clears it.
        engine.start(SessionConfig(targetSeconds = 60, overtimeEnabled = false, dndEnabled = false), testCategory)
        assertFalse(engine.startMissed.value)
    }

    @Test
    fun `pause freezes the clock and ignores orientation until resumed`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation, gracePeriodSeconds = 3)

        engine.start(SessionConfig(targetSeconds = 60, overtimeEnabled = false, dndEnabled = false), testCategory)
        advanceTimeBy(2_500)
        orientation.value = OrientationState.FACE_UP
        advanceTimeBy(1_000) // in grace period now

        engine.pause()
        advanceTimeBy(30_000) // far longer than the grace period — must not fail while paused

        assertEquals(TimerPhase.Paused(2, 60, canFail = true), engine.phase.value)
    }

    @Test
    fun `resume waits for a flip without counting a pickup, then continues the clock`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation, startupGracePeriodSeconds = 5)

        engine.start(SessionConfig(targetSeconds = 60, overtimeEnabled = false, dndEnabled = false), testCategory)
        advanceTimeBy(2_500)
        orientation.value = OrientationState.FACE_UP
        advanceTimeBy(200)
        engine.pause()

        engine.resume()
        advanceTimeBy(1_500)
        assertEquals(TimerPhase.WaitingToStart(4, isResuming = true), engine.phase.value)

        orientation.value = OrientationState.FACE_DOWN
        advanceTimeBy(3_500)
        assertEquals(TimerPhase.Running(5, 60, canFail = true), engine.phase.value)

        engine.endSession()
        val phase = engine.phase.value as TimerPhase.Completed
        assertEquals(1, phase.result.pickupCount) // only the original pickup, not the resume
    }

    @Test
    fun `resume that is never flipped drops back to paused instead of failing`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation, startupGracePeriodSeconds = 3)

        engine.start(SessionConfig(targetSeconds = 60, overtimeEnabled = false, dndEnabled = false), testCategory)
        advanceTimeBy(2_500)
        orientation.value = OrientationState.FACE_UP
        advanceTimeBy(200)
        engine.pause()

        engine.resume()
        advanceTimeBy(4_000)

        assertEquals(TimerPhase.Paused(2, 60, canFail = true), engine.phase.value)
    }

    @Test
    fun `no pause mode can't be paused`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation)
        val config = SessionConfig(targetSeconds = 10, overtimeEnabled = false, dndEnabled = false, noPauseEnabled = true)

        engine.start(config, testCategory)
        assertFalse(engine.pauseAllowed.value)
        advanceTimeBy(1_500)
        engine.pause()
        advanceTimeBy(1_000)
        assertEquals(TimerPhase.Running(2, 10, canFail = true), engine.phase.value)

        engine.giveUp()
        // A normal session can be paused again.
        engine.start(config.copy(noPauseEnabled = false), testCategory)
        assertTrue(engine.pauseAllowed.value)
        engine.giveUp()
    }

    @Test
    fun `no pause mode still fails when the phone stays up`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation, gracePeriodSeconds = 2)
        val config = SessionConfig(targetSeconds = 10, overtimeEnabled = false, dndEnabled = false, noPauseEnabled = true)

        engine.start(config, testCategory)
        advanceTimeBy(2_500)
        orientation.value = OrientationState.FACE_UP
        advanceTimeBy(500)
        assertTrue(engine.phase.value is TimerPhase.GracePeriod)
        advanceTimeBy(3_000) // past the grace period

        assertTrue(engine.phase.value is TimerPhase.Failed)
    }

    @Test
    fun `the test drive keeps counting while lifted and counts each pickup`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation, gracePeriodSeconds = 2)
        val config = SessionConfig(targetSeconds = 10, overtimeEnabled = false, dndEnabled = false, noPauseEnabled = true, practice = true)

        engine.start(config, testCategory)
        advanceTimeBy(2_500)
        orientation.value = OrientationState.FACE_UP
        advanceTimeBy(3_000) // longer than the grace period — must not fail
        assertEquals(TimerPhase.Running(5, 10, canFail = true, isFaceDown = false), engine.phase.value)

        orientation.value = OrientationState.FACE_DOWN
        advanceTimeBy(1_000)
        orientation.value = OrientationState.FACE_UP
        advanceTimeBy(5_000) // reaches the 10s target while lifted

        val phase = engine.phase.value as TimerPhase.Completed
        assertEquals(10L, phase.result.focusedSeconds)
        assertEquals(2, phase.result.pickupCount)
    }

    @Test
    fun `practice keeps insisting on the flip after its countdown instead of giving up`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_UP)
        val engine = newEngine(orientation, startupGracePeriodSeconds = 3)
        val config = SessionConfig(targetSeconds = 5, overtimeEnabled = false, dndEnabled = false, noPauseEnabled = true, practice = true)

        engine.start(config, testCategory)
        advanceTimeBy(1_500)
        assertEquals(TimerPhase.WaitingToStart(2), engine.phase.value) // the normal countdown first

        advanceTimeBy(30_000) // long after the countdown — still waiting, not idle
        assertEquals(TimerPhase.WaitingToStart(0, untimed = true), engine.phase.value)

        orientation.value = OrientationState.FACE_DOWN
        advanceTimeBy(5_500)
        val phase = engine.phase.value as TimerPhase.Completed
        assertEquals(5L, phase.result.focusedSeconds)
    }

    @Test
    fun `giveUp abandons the session and nothing is logged`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation)

        engine.start(SessionConfig(targetSeconds = 60, overtimeEnabled = false, dndEnabled = false), testCategory)
        advanceTimeBy(2_500)

        engine.giveUp()

        assertEquals(TimerPhase.Idle, engine.phase.value)
        assertFalse(engine.startMissed.value)
    }

    @Test
    fun `waitForFlip waits with no countdown, then runs`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_UP)
        val engine = newEngine(orientation, startupGracePeriodSeconds = 3)

        engine.start(SessionConfig(targetSeconds = 60, overtimeEnabled = false, dndEnabled = false, waitForFlip = true), testCategory)
        advanceTimeBy(30_000) // far past the startup countdown

        assertEquals(TimerPhase.WaitingToStart(0, untimed = true), engine.phase.value)
        orientation.value = OrientationState.FACE_DOWN
        advanceTimeBy(2_500)
        assertEquals(TimerPhase.Running(2, 60, canFail = true), engine.phase.value)
    }
}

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
    fun `overtime grace period expiring ends and logs the session instead of failing it`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation, gracePeriodSeconds = 3)

        engine.start(SessionConfig(targetSeconds = 2, overtimeEnabled = true, dndEnabled = false), testCategory)
        advanceTimeBy(2_500) // now in overtime, canFail = false

        orientation.value = OrientationState.FACE_UP
        advanceTimeBy(4_000) // 3s grace fully expires, still face up

        val phase = engine.phase.value
        assertTrue(phase is TimerPhase.Completed)
        phase as TimerPhase.Completed
        assertEquals(2L, phase.result.focusedSeconds)
        assertEquals(1, phase.result.pickupCount)
    }

    @Test
    fun `freehand mode behaves like overtime from the start and logs on grace expiry`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation, gracePeriodSeconds = 3)

        engine.start(SessionConfig(targetSeconds = null, overtimeEnabled = false, dndEnabled = false), testCategory)
        advanceTimeBy(2_500)

        assertEquals(TimerPhase.Running(2, null, canFail = false), engine.phase.value)

        orientation.value = OrientationState.FACE_UP
        advanceTimeBy(4_000)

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
    }

    @Test
    fun `giveUp abandons the session and nothing is logged`() = runTest {
        val orientation = MutableStateFlow(OrientationState.FACE_DOWN)
        val engine = newEngine(orientation)

        engine.start(SessionConfig(targetSeconds = 60, overtimeEnabled = false, dndEnabled = false), testCategory)
        advanceTimeBy(2_500)

        engine.giveUp()

        assertEquals(TimerPhase.Idle, engine.phase.value)
    }
}

package dev.focusdown.app.domain.engine

import dev.focusdown.app.domain.model.TimerPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** A Pomodoro's shape: focus rounds with a short break between, and a long one every [longBreakEvery] rounds. */
data class PomodoroPlan(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val longBreakEvery: Int = 4,
    val rounds: Int = 4,
) {
    /** The break after [round] (1-based) is a long one. */
    fun longBreakAfter(round: Int): Boolean = longBreakEvery > 0 && round % longBreakEvery == 0

    /** From start to the end of the last round, breaks included, in minutes. */
    val totalMinutes: Int
        get() = focusMinutes * rounds + (1 until rounds).sumOf { if (longBreakAfter(it)) longBreakMinutes else shortBreakMinutes }

    companion object {
        const val MAX_ROUNDS = 12
        val DEFAULT_PRESETS = listOf(
            PomodoroPlan(),
            PomodoroPlan(focusMinutes = 50, shortBreakMinutes = 10, longBreakMinutes = 30, longBreakEvery = 4, rounds = 3),
        )
    }
}

enum class PomodoroStage {
    /** A focus round: the timer engine's own phases show how it's going. */
    FOCUS,
    /** Between rounds: the phone can be used freely. */
    BREAK,
    /** The round was failed (picked up too long); retry it or end. */
    ROUND_FAILED,
    /** Every round done. */
    DONE,
}

data class PomodoroState(
    val plan: PomodoroPlan,
    /** The round under way, or just finished during a break (1-based). */
    val round: Int,
    val stage: PomodoroStage,
    val roundsCompleted: Int = 0,
    /** Focus time across the finished rounds. */
    val focusedSeconds: Long = 0,
    val breakSecondsLeft: Int = 0,
    val breakSeconds: Int = 0,
    val longBreak: Boolean = false,
    /** This break has had its one extension ([PomodoroController.extendBreak]). */
    val breakExtended: Boolean = false,
)

/**
 * Runs a Pomodoro on top of [FocusTimerEngine]: each focus round is an ordinary session
 * (saved as one, with the usual pickup rules), with timed breaks between that don't care
 * how the phone lies. After a break it waits for the flip for as long as it takes.
 *
 * Android-free, so it can be tested: the engine is reached through [phases], [startRound]
 * (whether to wait for the flip without a countdown) and [stopEngine].
 */
class PomodoroController(
    private val scope: CoroutineScope,
    phases: StateFlow<TimerPhase>,
    private val startRound: (waitForFlip: Boolean) -> Unit,
    private val stopEngine: () -> Unit,
    /** A break just ran out (not skipped): time to alert. */
    private val onBreakOver: () -> Unit = {},
    private val tickMillis: Long = 1_000L,
) {
    private val mutableState = MutableStateFlow<PomodoroState?>(null)
    /** `null` when no Pomodoro is running. */
    val state: StateFlow<PomodoroState?> = mutableState.asStateFlow()

    private var breakJob: Job? = null

    init {
        scope.launch { phases.collect(::onPhase) }
    }

    fun start(plan: PomodoroPlan) {
        breakJob?.cancel()
        mutableState.value = PomodoroState(plan, round = 1, stage = PomodoroStage.FOCUS)
        startRound(false)
    }

    /** Ends the break now and moves on to the next round. */
    fun skipBreak() {
        if (mutableState.value?.stage != PomodoroStage.BREAK) return
        breakJob?.cancel()
        nextRound()
    }

    /**
     * Makes the break under way [EXTEND_BREAK_SECONDS] longer: for when something comes up.
     * Once per break.
     */
    fun extendBreak() {
        val current = mutableState.value ?: return
        if (current.stage != PomodoroStage.BREAK || current.breakExtended) return
        mutableState.value = current.copy(
            breakSecondsLeft = current.breakSecondsLeft + EXTEND_BREAK_SECONDS,
            breakSeconds = current.breakSeconds + EXTEND_BREAK_SECONDS,
            breakExtended = true,
        )
    }

    /** After a failed round: the same round again, waiting for the flip. */
    fun retryRound() {
        val current = mutableState.value ?: return
        if (current.stage != PomodoroStage.ROUND_FAILED) return
        mutableState.value = current.copy(stage = PomodoroStage.FOCUS)
        startRound(true)
    }

    /** Stops the Pomodoro; rounds already finished stay saved. */
    fun end() {
        breakJob?.cancel()
        mutableState.value = null
        stopEngine()
    }

    private fun onPhase(phase: TimerPhase) {
        val current = mutableState.value ?: return
        if (current.stage != PomodoroStage.FOCUS) return
        when (phase) {
            is TimerPhase.Completed -> {
                val done = current.copy(
                    roundsCompleted = current.roundsCompleted + 1,
                    focusedSeconds = current.focusedSeconds + phase.result.focusedSeconds,
                )
                if (current.round >= current.plan.rounds) {
                    mutableState.value = done.copy(stage = PomodoroStage.DONE)
                } else {
                    startBreak(done)
                }
            }
            is TimerPhase.Failed -> mutableState.value = current.copy(stage = PomodoroStage.ROUND_FAILED)
            // Given up, or the first round's flip countdown ran out: the Pomodoro is over.
            is TimerPhase.Idle -> {
                breakJob?.cancel()
                mutableState.value = null
            }
            else -> Unit
        }
    }

    private fun startBreak(after: PomodoroState) {
        val long = after.plan.longBreakAfter(after.round)
        val seconds = (if (long) after.plan.longBreakMinutes else after.plan.shortBreakMinutes) * 60
        mutableState.value = after.copy(
            stage = PomodoroStage.BREAK,
            breakSeconds = seconds,
            breakSecondsLeft = seconds,
            longBreak = long,
            breakExtended = false,
        )
        breakJob?.cancel()
        breakJob = scope.launch {
            // Reads the time left from the state each tick, so an extension carries straight on.
            while (true) {
                delay(tickMillis)
                val current = mutableState.value ?: return@launch
                val left = current.breakSecondsLeft - 1
                mutableState.value = current.copy(breakSecondsLeft = left)
                if (left <= 0) break
            }
            onBreakOver()
            nextRound()
        }
    }

    private fun nextRound() {
        val current = mutableState.value ?: return
        mutableState.value = current.copy(round = current.round + 1, stage = PomodoroStage.FOCUS, breakSecondsLeft = 0, breakExtended = false)
        startRound(true)
    }

    companion object {
        /** How much [extendBreak] adds. */
        const val EXTEND_BREAK_SECONDS = 5 * 60
    }
}

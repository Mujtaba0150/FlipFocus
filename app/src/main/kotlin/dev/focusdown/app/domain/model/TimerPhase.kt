package dev.focusdown.app.domain.model

/**
 * Every state a focus run can be in. Modeled as a sealed interface so the UI layer
 * can exhaustively `when`-match without an `else` branch, and so each state only
 * carries the data that is actually meaningful for it.
 */
sealed interface TimerPhase {

    /** No run has been started yet. */
    data object Idle : TimerPhase

    /**
     * Waiting for the phone to be flipped face down. Distinct from [GracePeriod] on purpose:
     * nothing is lost here and it never counts as a pickup.
     *
     * @param isResuming `false` right after Start (expiry quietly returns to [Idle]);
     *   `true` after Resume from [Paused] (expiry drops back to [Paused], never fails).
     */
    data class WaitingToStart(
        val secondsLeft: Int,
        val isResuming: Boolean = false,
        /**
         * The onboarding test's countdown ran out: it now waits, insisting on the flip, for as
         * long as it takes. [secondsLeft] is unused.
         */
        val untimed: Boolean = false,
    ) : TimerPhase

    /**
     * Time is actively accumulating.
     *
     * @param targetSeconds `null` in freehand mode.
     * @param canFail `true` only while there's still a target ahead that hasn't been reached
     *   yet — drives whether the UI shows "Give Up" (true) or "End Session" (false).
     * @param isFaceDown always `true` outside the onboarding test drive (a pickup leaves this
     *   state); in the test drive the timer keeps running while lifted, and this says so.
     */
    data class Running(
        val elapsedSeconds: Long,
        val targetSeconds: Long?,
        val canFail: Boolean,
        val isFaceDown: Boolean = true,
    ) : TimerPhase

    /**
     * Phone was picked up; counting down the recovery window.
     *
     * @param canFail `true` means expiry fails the session (nothing logged); `false` means
     *   expiry ends the session and logs the time already accumulated.
     */
    data class GracePeriod(
        val elapsedSeconds: Long,
        val targetSeconds: Long?,
        val graceSecondsLeft: Int,
        val canFail: Boolean,
    ) : TimerPhase

    /**
     * Manually paused: the clock is frozen and picking the phone up has no consequence.
     * Nothing about the session is lost — Resume asks for the phone to go face down again.
     */
    data class Paused(
        val elapsedSeconds: Long,
        val targetSeconds: Long?,
        val canFail: Boolean,
    ) : TimerPhase

    /** Grace period expired while still face up, before the target was reached: nothing is logged. */
    data class Failed(
        val elapsedSeconds: Long,
        val targetSeconds: Long?,
    ) : TimerPhase

    /**
     * The session is over and [result] is ready to persist. Reached by: hitting the target
     * with overtime off, a manual "End Session", or a pickup once `canFail` was already
     * false (overtime or freehand, outside no-pause mode).
     */
    data class Completed(
        val result: SessionResult,
    ) : TimerPhase
}

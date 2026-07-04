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
     * Session was just started but the phone isn't face down yet. Distinct from
     * [GracePeriod] on purpose: nothing has been logged or lost yet, so this doesn't count
     * as a pickup and doesn't carry the "you're about to fail" framing — it's just the
     * window to get the phone face down before the session gives up on starting.
     */
    data class WaitingToStart(
        val secondsLeft: Int,
    ) : TimerPhase

    /**
     * Phone is face down and time is actively accumulating.
     *
     * @param targetSeconds `null` in freehand mode.
     * @param canFail `true` only while there's still a target ahead that hasn't been reached
     *   yet — drives whether the UI shows "Give Up" (true) or "End Session" (false).
     */
    data class Running(
        val elapsedSeconds: Long,
        val targetSeconds: Long?,
        val canFail: Boolean,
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

    /** Grace period expired while still face up, before the target was reached: nothing is logged. */
    data class Failed(
        val elapsedSeconds: Long,
        val targetSeconds: Long?,
    ) : TimerPhase

    /**
     * The session is over and [result] is ready to persist. Reached by: hitting the target
     * with overtime off, a manual "End Session", or a grace-period expiry once `canFail` was
     * already false (overtime or freehand).
     */
    data class Completed(
        val result: SessionResult,
    ) : TimerPhase
}

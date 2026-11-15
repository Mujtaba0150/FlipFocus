package dev.focusdown.app.domain.model

/**
 * Everything the engine needs to know before [dev.focusdown.app.domain.engine.FocusTimerEngine.start]
 * is called. Built by the home screen from whichever mode the user picked (preset, custom, or freehand).
 */
data class SessionConfig(
    /** Target duration in seconds, or `null` for freehand (no target, runs until picked up). */
    val targetSeconds: Long?,
    /** Only meaningful when [targetSeconds] is non-null: keep counting past the target instead of stopping. */
    val overtimeEnabled: Boolean,
    /** Whether DND should be toggled on while this session is face-down. Read by the DND controller, not the engine. */
    val dndEnabled: Boolean,
    /**
     * "No pause" mode: once the session has started, picking the phone up never pauses,
     * fails or ends it — pickups are still counted, but the timer keeps running regardless
     * of orientation. The session only ends at its target (overtime off), via End Session,
     * or via Give Up.
     */
    val noPauseEnabled: Boolean = false,
    /**
     * The onboarding test drive: runs like any session but is never recorded or backed up.
     * It's the only way to run a session shorter than a minute.
     */
    val practice: Boolean = false,
    /**
     * Started from the Timer widget: there's no category up front, so the finished session
     * isn't saved straight away — it waits (see PendingSessionStore) until one is picked.
     */
    val categoryRequired: Boolean = false,
    /**
     * Wait for the flip for as long as it takes, with no countdown: a Pomodoro round after a
     * break, when the phone probably isn't in hand.
     */
    val waitForFlip: Boolean = false,
)

/**
 * A finished, loggable session. Only produced when a session actually completes —
 * a [dev.focusdown.app.domain.model.TimerPhase.Failed] run never produces one of these,
 * matching the rule that failed sessions aren't recorded at all.
 */
data class SessionResult(
    val startedAtEpochMillis: Long,
    /** Seconds actually counted. Never includes grace-period, paused, or (outside no-pause mode) pickup time. */
    val focusedSeconds: Long,
    val pickupCount: Int,
    val category: SessionCategory,
)

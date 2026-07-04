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
)

/**
 * A finished, loggable session. Only produced when a session actually completes —
 * a [dev.focusdown.app.domain.model.TimerPhase.Failed] run never produces one of these,
 * matching the rule that failed sessions aren't recorded at all.
 */
data class SessionResult(
    val startedAtEpochMillis: Long,
    /** Seconds actually spent face down. Never includes grace-period or pickup time. */
    val focusedSeconds: Long,
    val pickupCount: Int,
    val category: SessionCategory,
)

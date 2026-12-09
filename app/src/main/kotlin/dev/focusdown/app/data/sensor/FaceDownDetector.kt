package dev.focusdown.app.data.sensor

import dev.focusdown.app.domain.model.OrientationState
import kotlin.math.sqrt

/**
 * Decides face down or face up from raw sensor readings. Has no Android dependencies, so
 * [OrientationSensorSource] feeds it and it can be tested on the plain JVM.
 *
 * It keeps an estimate of which way is down, as a unit vector in the phone's own axes:
 *  - **With a gyroscope** ([hasGyroscope]) the gyroscope moves that estimate as the phone
 *    turns, and the accelerometer only pulls it back slowly to stop it drifting. Bumps and
 *    bounces push the accelerometer around but don't turn the phone, so they barely move it.
 *  - **Without one**, the estimate is the accelerometer's reading, smoothed over a fraction of a
 *    second, so short jolts fade out and only a lasting tilt gets through.
 *
 * Either way, readings far from 1 g are skipped: the phone is being shaken or dropped, and
 * that reading says little about which way it faces. A mattress bouncing under a phone
 * lying flat changes how hard gravity seems to pull, not its direction, so it moves the
 * estimate hardly at all.
 *
 * The tilt has two thresholds (hysteresis): one to *enter* face down and a looser one to
 * *leave* it, so noise near the boundary doesn't flicker. On phones with a proximity sensor
 * ([hasProximity]) face down also needs the screen covered, as it is lying on a table: held
 * upside down above your face, the phone is tilted down but uncovered.
 *
 * Going face down counts at once. Coming back up has to last ([pickupHoldNanos]) before it
 * counts as a pickup, so a wobble or a flicker of the proximity sensor is ignored while a
 * real pickup, which lasts, gets through within a fraction of a second.
 */
class FaceDownDetector(
    private val hasGyroscope: Boolean,
    private val hasProximity: Boolean,
) {
    var state: OrientationState = OrientationState.FACE_UP
        private set

    // Which way is down, as a unit vector in the phone's axes. The accelerometer reads the
    // pull it resists, so face down this is close to (0, 0, -1).
    private var downX = 0f
    private var downY = 0f
    private var downZ = 0f
    private var haveEstimate = false

    private var lastAccelNanos = 0L
    private var lastGyroNanos = 0L

    private var tiltedDown = false
    // Until the proximity sensor's first reading, the screen counts as uncovered.
    private var covered = false
    /** When the phone, face down, first looked face up again; 0 while it hasn't. */
    private var leavingSinceNanos = 0L

    private val pickupHoldNanos = if (hasGyroscope) GYRO_PICKUP_HOLD_NANOS else ACCEL_PICKUP_HOLD_NANOS

    /** An accelerometer reading in m/s². Returns the state, which may have changed. */
    fun onAccelerometer(x: Float, y: Float, z: Float, timestampNanos: Long): OrientationState {
        val magnitude = sqrt(x * x + y * y + z * z)
        if (magnitude in MIN_TRUSTED_G * GRAVITY..MAX_TRUSTED_G * GRAVITY) {
            val ux = x / magnitude
            val uy = y / magnitude
            val uz = z / magnitude
            if (!haveEstimate) {
                downX = ux; downY = uy; downZ = uz
                haveEstimate = true
            } else {
                val dt = secondsSince(lastAccelNanos, timestampNanos)
                val timeConstant = if (hasGyroscope) GYRO_ACCEL_TRUST_SECONDS else ACCEL_SMOOTHING_SECONDS
                val weight = dt / (timeConstant + dt)
                setEstimate(
                    downX + weight * (ux - downX),
                    downY + weight * (uy - downY),
                    downZ + weight * (uz - downZ),
                )
            }
        }
        lastAccelNanos = timestampNanos
        return evaluate(timestampNanos)
    }

    /** A gyroscope reading in rad/s, counterclockwise about each axis. */
    fun onGyroscope(x: Float, y: Float, z: Float, timestampNanos: Long): OrientationState {
        val dt = secondsSince(lastGyroNanos, timestampNanos)
        lastGyroNanos = timestampNanos
        if (!haveEstimate || dt == 0f) return state

        // A direction fixed in the world, seen from a phone turning at ω, turns at -ω:
        // d/dt v = -ω × v.
        setEstimate(
            downX - (y * downZ - z * downY) * dt,
            downY - (z * downX - x * downZ) * dt,
            downZ - (x * downY - y * downX) * dt,
        )
        return evaluate(timestampNanos)
    }

    fun onProximity(near: Boolean, timestampNanos: Long): OrientationState {
        covered = near
        return evaluate(timestampNanos)
    }

    private fun setEstimate(x: Float, y: Float, z: Float) {
        val length = sqrt(x * x + y * y + z * z)
        if (length == 0f) return
        downX = x / length
        downY = y / length
        downZ = z / length
    }

    private fun evaluate(nowNanos: Long): OrientationState {
        if (!haveEstimate) return state
        tiltedDown = when {
            downZ < ENTER_FACE_DOWN_Z -> true
            downZ > EXIT_FACE_DOWN_Z -> false
            else -> tiltedDown // Inside the dead zone: hold the previous reading.
        }
        val looksFaceDown = tiltedDown && (!hasProximity || covered)

        if (state == OrientationState.FACE_UP) {
            if (looksFaceDown) state = OrientationState.FACE_DOWN
            leavingSinceNanos = 0L
        } else if (looksFaceDown) {
            leavingSinceNanos = 0L
        } else if (leavingSinceNanos == 0L) {
            leavingSinceNanos = nowNanos
        } else if (nowNanos - leavingSinceNanos >= pickupHoldNanos) {
            state = OrientationState.FACE_UP
            leavingSinceNanos = 0L
        }
        return state
    }

    /** Seconds between two sensor timestamps; 0 for the first reading, and capped after a gap. */
    private fun secondsSince(previousNanos: Long, nowNanos: Long): Float {
        if (previousNanos == 0L || nowNanos <= previousNanos) return 0f
        return ((nowNanos - previousNanos) / 1e9f).coerceAtMost(MAX_STEP_SECONDS)
    }

    companion object {
        private const val GRAVITY = 9.81f

        // The Z part of the down estimate: about -1 lying flat face down, +1 face up. These
        // are the old -8.5 and -6.5 m/s² thresholds, about 30° and 48° from flat.
        const val ENTER_FACE_DOWN_Z = -0.87f
        const val EXIT_FACE_DOWN_Z = -0.66f

        // Accelerometer readings outside this range (in g) are a shake or a drop, not a tilt.
        const val MIN_TRUSTED_G = 0.7f
        const val MAX_TRUSTED_G = 1.3f

        /** Without a gyroscope: how long the accelerometer is smoothed over. */
        const val ACCEL_SMOOTHING_SECONDS = 0.3f
        /** With a gyroscope: how slowly the accelerometer corrects the gyroscope's drift. */
        const val GYRO_ACCEL_TRUST_SECONDS = 1.0f

        /** How long the phone must look picked up before it counts, without and with a gyroscope. */
        const val ACCEL_PICKUP_HOLD_NANOS = 400_000_000L
        const val GYRO_PICKUP_HOLD_NANOS = 200_000_000L

        /** A gap between readings longer than this is counted as this, so it can't swing the estimate. */
        private const val MAX_STEP_SECONDS = 0.2f
    }
}

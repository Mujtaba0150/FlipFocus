package dev.focusdown.app.data.sensor

import dev.focusdown.app.domain.model.OrientationState
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class FaceDownDetectorTest {

    private val g = 9.81f
    private val stepNanos = 20_000_000L // 50 readings a second

    /** Feeds readings against one clock, so every sensor shares the same timestamps. */
    private class Feed(val detector: FaceDownDetector) {
        var now = 1_000_000_000L
    }

    private fun newFeed(gyroscope: Boolean, proximity: Boolean = false) =
        Feed(FaceDownDetector(hasGyroscope = gyroscope, hasProximity = proximity))

    /** Lies still with the accelerometer reading (x, y, z) for [millis]. */
    private fun Feed.still(x: Float, y: Float, z: Float, millis: Long, withGyro: Boolean = false) {
        repeat((millis * 1_000_000 / stepNanos).toInt()) {
            now += stepNanos
            if (withGyro) detector.onGyroscope(0f, 0f, 0f, now)
            detector.onAccelerometer(x, y, z, now)
        }
    }

    private fun Feed.faceDown(millis: Long = 1_000, withGyro: Boolean = false) =
        still(0f, 0f, -g, millis, withGyro)

    /**
     * Turns the phone about its x-axis from face down toward face up by [degrees] over
     * [millis], with the gyroscope reporting the turn when [withGyro] is set.
     */
    private fun Feed.turn(degrees: Double, millis: Long, withGyro: Boolean) {
        val steps = (millis * 1_000_000 / stepNanos).toInt()
        val rate = (degrees * PI / 180 / (millis / 1000.0)).toFloat()
        repeat(steps) { i ->
            now += stepNanos
            val angle = PI - degrees * PI / 180 * (i + 1) / steps
            if (withGyro) detector.onGyroscope(rate, 0f, 0f, now)
            detector.onAccelerometer(0f, (g * sin(angle)).toFloat(), (g * cos(angle)).toFloat(), now)
        }
    }

    @Test
    fun `lying flat face down counts at once`() {
        val feed = newFeed(gyroscope = false)
        feed.faceDown(millis = 40)
        assertEquals(OrientationState.FACE_DOWN, feed.detector.state)
    }

    @Test
    fun `face up stays face up`() {
        val feed = newFeed(gyroscope = false)
        feed.still(0f, 0f, g, millis = 1_000)
        assertEquals(OrientationState.FACE_UP, feed.detector.state)
    }

    @Test
    fun `without a gyroscope a short sideways jolt is not a pickup`() {
        val feed = newFeed(gyroscope = false)
        feed.faceDown()
        // A sharp sideways shove for a tenth of a second, then still again. Taken alone,
        // each of its readings points far enough from down to count as picked up.
        feed.still(8f, 0f, -6f, millis = 100)
        feed.faceDown(millis = 500)
        assertEquals(OrientationState.FACE_DOWN, feed.detector.state)
    }

    @Test
    fun `a bouncing mattress is not a pickup`() {
        for (gyro in listOf(false, true)) {
            val feed = newFeed(gyroscope = gyro)
            feed.faceDown(withGyro = gyro)
            // Up-and-down bouncing: the pull changes strength, not direction.
            repeat(20) {
                feed.still(0f, 0f, -g * 1.25f, millis = 60, withGyro = gyro)
                feed.still(0f, 0f, -g * 0.75f, millis = 60, withGyro = gyro)
            }
            assertEquals("gyroscope=$gyro", OrientationState.FACE_DOWN, feed.detector.state)
        }
    }

    @Test
    fun `without a gyroscope a real pickup counts within a second`() {
        val feed = newFeed(gyroscope = false)
        feed.faceDown()
        feed.turn(degrees = 120.0, millis = 400, withGyro = false)
        feed.still(0f, (g * sin(PI / 3)).toFloat(), g * 0.5f, millis = 600)
        assertEquals(OrientationState.FACE_UP, feed.detector.state)
    }

    @Test
    fun `with a gyroscope a turn counts even while the accelerometer is shaken`() {
        val feed = newFeed(gyroscope = true)
        feed.faceDown(withGyro = true)
        // The gyroscope reports a 120° turn, but the accelerometer readings are too strong to
        // trust (a hand moving fast), so only the gyroscope can see it.
        val steps = 20
        val rate = (120 * PI / 180 / 0.4).toFloat()
        repeat(steps) {
            feed.now += stepNanos
            feed.detector.onGyroscope(rate, 0f, 0f, feed.now)
            feed.detector.onAccelerometer(0f, 0f, -g * 2f, feed.now)
        }
        repeat(15) {
            feed.now += stepNanos
            feed.detector.onGyroscope(0f, 0f, 0f, feed.now)
        }
        assertEquals(OrientationState.FACE_UP, feed.detector.state)
    }

    @Test
    fun `with a gyroscope a sideways jolt without turning is not a pickup`() {
        val feed = newFeed(gyroscope = true)
        feed.faceDown(withGyro = true)
        // A long, strong sideways push that the accelerometer still trusts, with no turn.
        feed.still(8f, 0f, -6f, millis = 400, withGyro = true)
        feed.faceDown(millis = 500, withGyro = true)
        assertEquals(OrientationState.FACE_DOWN, feed.detector.state)
    }

    @Test
    fun `with a gyroscope a real pickup counts quickly`() {
        val feed = newFeed(gyroscope = true)
        feed.faceDown(withGyro = true)
        feed.turn(degrees = 120.0, millis = 400, withGyro = true)
        feed.still(0f, (g * sin(PI / 3)).toFloat(), (g * 0.5f), millis = 300, withGyro = true)
        assertEquals(OrientationState.FACE_UP, feed.detector.state)
    }

    @Test
    fun `a proximity flicker is not a pickup`() {
        val feed = newFeed(gyroscope = false, proximity = true)
        feed.detector.onProximity(near = true, timestampNanos = feed.now)
        feed.faceDown()
        feed.detector.onProximity(near = false, timestampNanos = feed.now)
        feed.faceDown(millis = 100)
        feed.detector.onProximity(near = true, timestampNanos = feed.now)
        feed.faceDown(millis = 1_000)
        assertEquals(OrientationState.FACE_DOWN, feed.detector.state)
    }

    @Test
    fun `uncovering the screen for long enough is a pickup`() {
        val feed = newFeed(gyroscope = false, proximity = true)
        feed.detector.onProximity(near = true, timestampNanos = feed.now)
        feed.faceDown()
        // Held upside down above your face: still tilted down, but uncovered.
        feed.detector.onProximity(near = false, timestampNanos = feed.now)
        feed.faceDown(millis = 600)
        assertEquals(OrientationState.FACE_UP, feed.detector.state)
    }

    @Test
    fun `face down needs the screen covered when there is a proximity sensor`() {
        val feed = newFeed(gyroscope = false, proximity = true)
        feed.faceDown()
        assertEquals(OrientationState.FACE_UP, feed.detector.state)
        feed.detector.onProximity(near = true, timestampNanos = feed.now)
        assertEquals(OrientationState.FACE_DOWN, feed.detector.state)
    }
}

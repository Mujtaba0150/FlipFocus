package dev.focusdown.app.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import dev.focusdown.app.domain.model.OrientationState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

/**
 * Wraps the device accelerometer, and the proximity sensor if there is one, in a cold [Flow]
 * of [OrientationState].
 *
 * Registration happens lazily inside [callbackFlow] and is torn down in [awaitClose],
 * so the sensor is only ever listening while something is actually collecting —
 * i.e. while a focus run is active.
 *
 * Unlike a single-threshold check, this applies hysteresis: one threshold to *enter*
 * FACE_DOWN and a separate, looser one to *exit* it. A single cutoff flickers when the
 * phone is resting near-flat and noise pushes the Z-axis reading back and forth across
 * the boundary; two thresholds with a gap between them give the boundary "friction".
 *
 * Tilt alone can be fooled: lifted off the table and held upside down above your face, the
 * phone still reads as face down. So on phones with a proximity sensor, face down also needs
 * the screen to be covered, as it is when lying on a table. Without one, tilt decides alone.
 */
class OrientationSensorSource(
    context: Context,
) {
    private val sensorManager = context.applicationContext
        .getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun observe(): Flow<OrientationState> = callbackFlow {
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensor == null) {
            close(IllegalStateException("Device has no accelerometer"))
            return@callbackFlow
        }

        val proximity = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        // Both listeners run on the main thread, so these are never touched at the same time.
        var tiltedDown = false
        // Until the proximity sensor's first reading, the screen counts as uncovered.
        var covered = false
        var lastState = OrientationState.FACE_UP

        fun publish() {
            val faceDown = tiltedDown && (proximity == null || covered)
            val nextState = if (faceDown) OrientationState.FACE_DOWN else OrientationState.FACE_UP
            if (nextState != lastState) {
                lastState = nextState
                trySend(nextState)
            }
        }

        val tiltListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val zAxis = event.values[2]
                tiltedDown = when {
                    zAxis < ENTER_FACE_DOWN_THRESHOLD -> true
                    zAxis > EXIT_FACE_DOWN_THRESHOLD -> false
                    else -> tiltedDown // Inside the dead zone: hold the previous reading.
                }
                publish()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val proximityListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                // Most proximity sensors only report "near" (below their range) or "far".
                covered = event.values[0] < event.sensor.maximumRange.coerceAtMost(MAX_NEAR_CM)
                publish()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(tiltListener, sensor, SensorManager.SENSOR_DELAY_UI)
        if (proximity != null) {
            sensorManager.registerListener(proximityListener, proximity, SensorManager.SENSOR_DELAY_UI)
        }
        trySend(lastState)

        awaitClose {
            sensorManager.unregisterListener(tiltListener)
            sensorManager.unregisterListener(proximityListener)
        }
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    private companion object {
        // m/s^2 on the Z-axis. A resting phone reads close to -9.8 face down, +9.8 face up.
        const val ENTER_FACE_DOWN_THRESHOLD = -8.5f
        const val EXIT_FACE_DOWN_THRESHOLD = -6.5f
        // Some proximity sensors report a long range; anything this close is "covered".
        const val MAX_NEAR_CM = 5f
    }
}

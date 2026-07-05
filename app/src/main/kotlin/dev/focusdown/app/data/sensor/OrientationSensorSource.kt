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
 * Wraps the device accelerometer in a cold [Flow] of [OrientationState].
 *
 * Registration happens lazily inside [callbackFlow] and is torn down in [awaitClose],
 * so the sensor is only ever listening while something is actually collecting —
 * i.e. while a focus run is active.
 *
 * Unlike a single-threshold check, this applies hysteresis: one threshold to *enter*
 * FACE_DOWN and a separate, looser one to *exit* it. A single cutoff flickers when the
 * phone is resting near-flat and noise pushes the Z-axis reading back and forth across
 * the boundary; two thresholds with a gap between them give the boundary "friction".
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

        var lastState = OrientationState.FACE_UP

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val zAxis = event.values[2]

                val nextState = when {
                    zAxis < ENTER_FACE_DOWN_THRESHOLD -> OrientationState.FACE_DOWN
                    zAxis > EXIT_FACE_DOWN_THRESHOLD -> OrientationState.FACE_UP
                    else -> lastState // Inside the dead zone: hold the previous state.
                }

                if (nextState != lastState) {
                    lastState = nextState
                    trySend(nextState)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        trySend(lastState)

        awaitClose { sensorManager.unregisterListener(listener) }
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    private companion object {
        // m/s^2 on the Z-axis. A resting phone reads close to -9.8 face down, +9.8 face up.
        const val ENTER_FACE_DOWN_THRESHOLD = -8.5f
        const val EXIT_FACE_DOWN_THRESHOLD = -6.5f
    }
}

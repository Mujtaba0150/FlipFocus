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
 * Wraps the device's motion sensors in a cold [Flow] of [OrientationState]: the accelerometer,
 * plus the gyroscope and the proximity sensor where the phone has them. [FaceDownDetector]
 * decides the state; this class only registers the sensors and feeds it their readings.
 *
 * Only the accelerometer is required. A gyroscope, if there is one, makes detection steadier
 * (it tells turning the phone over from being jolted), and the proximity sensor tells a phone
 * lying on a table from one held upside down.
 *
 * Registration happens lazily inside [callbackFlow] and is torn down in [awaitClose],
 * so the sensors are only ever listening while something is actually collecting —
 * i.e. while a focus run is active.
 */
class OrientationSensorSource(
    context: Context,
) {
    private val sensorManager = context.applicationContext
        .getSystemService(Context.SENSOR_SERVICE) as SensorManager

    fun observe(): Flow<OrientationState> = callbackFlow {
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer == null) {
            close(IllegalStateException("Device has no accelerometer"))
            return@callbackFlow
        }
        val gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val proximity = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        // All listeners run on the main thread, so the detector is never used at the same time.
        val detector = FaceDownDetector(hasGyroscope = gyroscope != null, hasProximity = proximity != null)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val values = event.values
                val state = when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER ->
                        detector.onAccelerometer(values[0], values[1], values[2], event.timestamp)
                    Sensor.TYPE_GYROSCOPE ->
                        detector.onGyroscope(values[0], values[1], values[2], event.timestamp)
                    // Most proximity sensors only report "near" (below their range) or "far".
                    Sensor.TYPE_PROXIMITY -> detector.onProximity(
                        near = values[0] < event.sensor.maximumRange.coerceAtMost(MAX_NEAR_CM),
                        timestampNanos = event.timestamp,
                    )
                    else -> return
                }
                trySend(state)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        // The gyroscope's readings are added up over time, so it needs a faster rate to stay accurate.
        gyroscope?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
        proximity?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        trySend(detector.state)

        awaitClose { sensorManager.unregisterListener(listener) }
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    private companion object {
        // Some proximity sensors report a long range; anything this close is "covered".
        const val MAX_NEAR_CM = 5f
    }
}

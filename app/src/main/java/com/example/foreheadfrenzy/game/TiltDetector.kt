package com.example.foreheadfrenzy.game

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * Detects the "tilt down" / "tilt up" gestures with the phone held on the forehead.
 *
 * With the phone upright and the screen facing the audience, gravity is ~0 on the device's
 * z axis (z points out of the screen). Tilting the top of the phone forward so the screen
 * faces the floor drives z towards -g (CORRECT); tilting back so it faces the ceiling drives
 * z towards +g (PASS). Using z only makes this independent of which landscape side is up.
 *
 * The detector must return to neutral before it fires again, so one tilt = one event.
 */
class TiltDetector(
    private val sensorManager: SensorManager,
    private val onTilt: (TiltDirection) -> Unit,
) : SensorEventListener {

    enum class TiltDirection { DOWN, UP }

    private var armed = false
    private var filteredZ = 0f
    private var primed = false

    fun start() {
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        armed = false // must see neutral first
        primed = false
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val z = event.values[2]
        filteredZ = if (!primed) z.also { primed = true } else filteredZ + ALPHA * (z - filteredZ)

        if (!armed) {
            if (kotlin.math.abs(filteredZ) < NEUTRAL_ZONE) armed = true
            return
        }
        when {
            filteredZ < -TRIGGER -> fire(TiltDirection.DOWN)
            filteredZ > TRIGGER -> fire(TiltDirection.UP)
        }
    }

    private fun fire(direction: TiltDirection) {
        armed = false
        onTilt(direction)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val ALPHA = 0.5f
        private const val TRIGGER = 6.0f      // ~37 degrees past vertical (g = 9.81)
        private const val NEUTRAL_ZONE = 3.5f // ~21 degrees
    }
}

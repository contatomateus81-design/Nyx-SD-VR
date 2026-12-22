package com.nyx.spatial.tracking

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

class AndroidInertialSensorSource(
    context: Context,
    private val onSample: (TimedImuSample) -> Unit
) : SensorEventListener {
    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val capabilities = InertialSensorCapabilities(
        gyroscopeAvailable = gyroscope != null,
        accelerometerAvailable = accelerometer != null
    )

    private var listening = false

    fun start() {
        if (listening) return
        gyroscope?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        listening = true
    }

    fun stop() {
        if (!listening) return
        sensorManager.unregisterListener(this)
        listening = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        val type = when (event.sensor.type) {
            Sensor.TYPE_GYROSCOPE -> ImuSensorType.GYROSCOPE
            Sensor.TYPE_ACCELEROMETER -> ImuSensorType.ACCELEROMETER
            else -> return
        }
        if (event.values.size < 3) return
        onSample(
            TimedImuSample(
                type = type,
                timestampNanos = event.timestamp,
                x = event.values[0],
                y = event.values[1],
                z = event.values[2]
            )
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun close() = stop()
}

package com.nyx.spatial.tracking

enum class ImuSensorType {
    GYROSCOPE,
    ACCELEROMETER
}

data class TimedImuSample(
    val type: ImuSensorType,
    val timestampNanos: Long,
    val x: Float,
    val y: Float,
    val z: Float
)

data class InertialSensorCapabilities(
    val gyroscopeAvailable: Boolean,
    val accelerometerAvailable: Boolean
) {
    val supportsVisualInertialTracking: Boolean
        get() = gyroscopeAvailable && accelerometerAvailable
}

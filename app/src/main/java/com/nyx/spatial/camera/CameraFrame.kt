package com.nyx.spatial.camera

import androidx.camera.core.ImageProxy

data class CameraFrameMetadata(
    val timestampNanos: Long,
    val width: Int,
    val height: Int,
    val rotationDegrees: Int
)

class CameraFrame internal constructor(
    val image: ImageProxy
) : AutoCloseable {
    val metadata = CameraFrameMetadata(
        timestampNanos = image.imageInfo.timestamp,
        width = image.width,
        height = image.height,
        rotationDegrees = image.imageInfo.rotationDegrees
    )

    override fun close() {
        image.close()
    }
}

fun interface CameraFrameConsumer {
    /** The consumer owns the frame and must close it after processing. */
    fun onFrame(frame: CameraFrame)
}

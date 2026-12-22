package com.nyx.spatial

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.nyx.spatial.camera.AndroidCameraCapturePlatform
import com.nyx.spatial.camera.CameraCaptureController
import com.nyx.spatial.camera.CameraCaptureState
import com.nyx.spatial.camera.CameraFrameConsumer
import com.nyx.spatial.tracking.AndroidInertialSensorSource
import com.nyx.spatial.ui.CameraPreviewScreen

class MainActivity : ComponentActivity() {
    private lateinit var screen: CameraPreviewScreen
    private lateinit var captureController: CameraCaptureController
    private lateinit var inertialSensors: AndroidInertialSensorSource
    private var captureRequested = false

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            screen.render(
                captureController.onCameraPermissionResult(granted),
                inertialSensors.capabilities
            )
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        inertialSensors = AndroidInertialSensorSource(this) {
            // Timestamped IMU samples are ready for the SLAM adapter in the next task.
        }

        screen = CameraPreviewScreen(this) {
            captureRequested = true
            screen.render(captureController.start(), inertialSensors.capabilities)
        }

        val platform = AndroidCameraCapturePlatform(
            context = this,
            lifecycleOwner = this,
            previewView = screen.previewView,
            requestPermission = {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        )

        captureController = CameraCaptureController(
            platform = platform,
            frameConsumer = CameraFrameConsumer { frame ->
                // The SLAM and hand-tracking consumers will be connected after their frame contract is validated.
                frame.close()
            },
            onStateChanged = { state ->
                if (::screen.isInitialized && ::inertialSensors.isInitialized) {
                    if (state == CameraCaptureState.Ready) inertialSensors.start()
                    else inertialSensors.stop()
                    screen.render(state, inertialSensors.capabilities)
                }
            }
        )

        setContentView(screen)
    }

    override fun onResume() {
        super.onResume()
        if (captureRequested && captureController.state == CameraCaptureState.Paused) {
            captureController.resume()
        }
    }

    override fun onPause() {
        if (::captureController.isInitialized) captureController.pause()
        if (::inertialSensors.isInitialized) inertialSensors.stop()
        super.onPause()
    }

    override fun onDestroy() {
        if (::captureController.isInitialized) captureController.close()
        if (::inertialSensors.isInitialized) inertialSensors.close()
        super.onDestroy()
    }
}

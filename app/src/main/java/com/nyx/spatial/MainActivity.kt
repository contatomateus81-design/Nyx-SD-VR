package com.nyx.spatial

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ScrollView
import android.widget.TextView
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
    private var startupFailed = false

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!startupFailed && ::screen.isInitialized && ::captureController.isInitialized &&
                ::inertialSensors.isInitialized
            ) {
                screen.render(
                    captureController.onCameraPermissionResult(granted),
                    inertialSensors.capabilities
                )
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemUi()

        try {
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
                    // Tracking consumers will be connected after their frame contract is validated.
                    frame.close()
                },
                onStateChanged = { state ->
                    if (!startupFailed && ::screen.isInitialized && ::inertialSensors.isInitialized) {
                        if (state == CameraCaptureState.Ready) inertialSensors.start()
                        else inertialSensors.stop()
                        screen.render(state, inertialSensors.capabilities)
                    }
                }
            )

            setContentView(screen)
            hideSystemUi()
        } catch (error: Exception) {
            startupFailed = true
            showStartupFailure(error)
        }
    }

    private fun showStartupFailure(error: Exception) {
        val details = error.stackTraceToString()
        val message = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(32, 32, 32, 32)
            text = "NYX Spatial Desktop não conseguiu iniciar.\n\n" +
                "${error.javaClass.simpleName}: ${error.message ?: "sem detalhes"}\n\n" +
                "DETALHES PARA DIAGNÓSTICO\n$details"
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.rgb(18, 14, 25))
            isFillViewport = true
            addView(message)
        }
        setContentView(scroll)
    }

    private fun hideSystemUi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                controller.hide(
                    android.view.WindowInsets.Type.statusBars() or
                        android.view.WindowInsets.Type.navigationBars()
                )
                controller.systemBarsBehavior =
                    android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUi()
    }

    override fun onResume() {
        super.onResume()
        if (!startupFailed) hideSystemUi()
        if (!startupFailed && captureRequested &&
            ::captureController.isInitialized &&
            captureController.state == CameraCaptureState.Paused
        ) {
            captureController.resume()
        }
    }

    override fun onPause() {
        if (::captureController.isInitialized) captureController.pause()
        if (::inertialSensors.isInitialized) inertialSensors.stop()
        super.onPause()
    }

    override fun onDestroy() {
        if (::screen.isInitialized) screen.destroyWindows()
        if (::captureController.isInitialized) captureController.close()
        if (::inertialSensors.isInitialized) inertialSensors.close()
        super.onDestroy()
    }
}

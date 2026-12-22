package com.nyx.spatial.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraCaptureControllerTest {
    @Test
    fun startRequestsCameraPermissionOnlyOnceUntilPermissionResult() {
        val platform = FakeCameraCapturePlatform(permissionGranted = false)
        val controller = CameraCaptureController(platform)

        assertEquals(CameraCaptureState.PermissionRequired, controller.start())
        assertEquals(CameraCaptureState.PermissionRequired, controller.start())
        assertEquals(1, platform.permissionRequests)
        assertEquals(0, platform.startCalls)
    }

    @Test
    fun grantedPermissionStartsCaptureAndPauseResumeReusesPlatform() {
        val platform = FakeCameraCapturePlatform()
        val controller = CameraCaptureController(platform)

        assertEquals(CameraCaptureState.Starting, controller.start())
        platform.completeStart()
        assertEquals(CameraCaptureState.Ready, controller.state)
        assertEquals(CameraCaptureState.Paused, controller.pause())
        assertEquals(CameraCaptureState.Starting, controller.resume())
        platform.completeStart()

        assertEquals(CameraCaptureState.Ready, controller.state)
        assertEquals(2, platform.startCalls)
        assertEquals(1, platform.pauseCalls)
    }

    @Test
    fun deniedPermissionDoesNotStartCaptureOrPromptAgain() {
        val platform = FakeCameraCapturePlatform(permissionGranted = false)
        val controller = CameraCaptureController(platform)

        controller.start()
        assertEquals(
            CameraCaptureState.Error("A permissão da câmera foi negada."),
            controller.onCameraPermissionResult(false)
        )
        assertEquals(
            CameraCaptureState.Error("A permissão da câmera foi negada."),
            controller.start()
        )
        assertEquals(1, platform.permissionRequests)
        assertEquals(0, platform.startCalls)
    }

    @Test
    fun missingBackCameraIsReportedWithoutStartingCapture() {
        val platform = FakeCameraCapturePlatform(backCameraAvailable = false)
        val controller = CameraCaptureController(platform)

        assertEquals(CameraCaptureState.CameraUnavailable, controller.start())
        assertEquals(0, platform.startCalls)
    }

    @Test
    fun closeIsTerminalAndReleasesCaptureOnce() {
        val platform = FakeCameraCapturePlatform()
        val controller = CameraCaptureController(platform)

        controller.start()
        controller.close()
        assertEquals(CameraCaptureState.Closed, controller.start())
        assertEquals(CameraCaptureState.Closed, controller.resume())

        assertEquals(1, platform.closeCalls)
        assertTrue(controller.isClosed)
    }

    private class FakeCameraCapturePlatform(
        private val permissionGranted: Boolean = true,
        private val backCameraAvailable: Boolean = true
    ) : CameraCapturePlatform {
        var permissionRequests = 0
        var startCalls = 0
        var pauseCalls = 0
        var closeCalls = 0
        private var started: (() -> Unit)? = null

        override fun hasBackCamera() = backCameraAvailable
        override fun hasCameraPermission() = permissionGranted
        override fun requestCameraPermission() {
            permissionRequests += 1
        }

        override fun startCapture(
            onFrame: (CameraFrame) -> Unit,
            onStarted: () -> Unit,
            onError: (String) -> Unit
        ) {
            startCalls += 1
            started = onStarted
        }

        fun completeStart() {
            started?.invoke()
            started = null
        }

        override fun pauseCapture() {
            pauseCalls += 1
        }

        override fun closeCapture() {
            closeCalls += 1
        }
    }
}

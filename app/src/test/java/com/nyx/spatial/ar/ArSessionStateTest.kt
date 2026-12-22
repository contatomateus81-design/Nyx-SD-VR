package com.nyx.spatial.ar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArSessionStateTest {
    @Test
    fun pauseAndResumePreserveTheExistingSession() {
        val platform = FakeArSessionPlatform()
        val controller = ArSessionController(platform)

        assertEquals(ArSessionState.Ready, controller.start())
        assertEquals(ArSessionState.Paused, controller.pause())
        assertEquals(ArSessionState.Ready, controller.resume())

        assertEquals(1, platform.createSessionCalls)
        assertEquals(2, platform.resumeCalls)
        assertEquals(1, platform.pauseCalls)
        assertEquals(ArSessionState.Ready, controller.state)
    }

    @Test
    fun closeIsTerminalAndReleasesTheSessionOnce() {
        val platform = FakeArSessionPlatform()
        val controller = ArSessionController(platform)

        controller.start()
        assertEquals(ArSessionState.Closed, controller.close())
        assertEquals(ArSessionState.Closed, controller.start())
        assertEquals(ArSessionState.Closed, controller.resume())

        assertEquals(1, platform.closeCalls)
        assertEquals(1, platform.createSessionCalls)
        assertTrue(controller.isClosed)
    }

    @Test
    fun trackingLimitedIsNotReportedAsReady() {
        val controller = ArSessionController(FakeArSessionPlatform())

        controller.start()
        val state = controller.onTrackingLimited("Movimento insuficiente.")

        assertEquals(
            ArSessionState.TrackingLimited("Movimento insuficiente."),
            state
        )
        assertFalse(state is ArSessionState.Ready)
    }

    @Test
    fun deniedCameraPermissionDoesNotStartOrRepeatedlyPrompt() {
        val platform = FakeArSessionPlatform(cameraPermissionGranted = false)
        val controller = ArSessionController(platform)

        assertEquals(ArSessionState.PermissionRequired, controller.start())
        assertEquals(ArSessionState.Error("A permissão da câmera foi negada."), controller.onCameraPermissionResult(false))
        assertEquals(ArSessionState.Error("A permissão da câmera foi negada."), controller.start())

        assertEquals(1, platform.permissionRequests)
        assertEquals(0, platform.createSessionCalls)
    }

    private class FakeArSessionPlatform(
        private val cameraPermissionGranted: Boolean = true
    ) : ArSessionPlatform {
        var createSessionCalls = 0
        var resumeCalls = 0
        var pauseCalls = 0
        var closeCalls = 0
        var permissionRequests = 0

        override fun checkAvailability() = ArAvailabilityMapper.map(
            ArCoreAvailability.SUPPORTED_INSTALLED
        )

        override fun requestInstall(userRequested: Boolean) = ArInstallResult.INSTALLED

        override fun hasCameraPermission() = cameraPermissionGranted

        override fun requestCameraPermission() {
            permissionRequests += 1
        }

        override fun createSession() {
            createSessionCalls += 1
        }

        override fun resumeSession() {
            resumeCalls += 1
        }

        override fun pauseSession() {
            pauseCalls += 1
        }

        override fun closeSession() {
            closeCalls += 1
        }
    }
}

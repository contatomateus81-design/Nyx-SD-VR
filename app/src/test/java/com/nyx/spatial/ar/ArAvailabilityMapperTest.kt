package com.nyx.spatial.ar

import org.junit.Assert.assertEquals
import org.junit.Test

class ArAvailabilityMapperTest {
    @Test
    fun supportedInstalledMapsToReady() {
        assertEquals(
            ArSessionState.Ready,
            ArAvailabilityMapper.map(ArCoreAvailability.SUPPORTED_INSTALLED)
        )
    }

    @Test
    fun unsupportedDeviceMapsToUnsupported() {
        assertEquals(
            ArSessionState.Unsupported("Este aparelho não oferece suporte ao ARCore."),
            ArAvailabilityMapper.map(ArCoreAvailability.UNSUPPORTED_DEVICE_NOT_CAPABLE)
        )
    }

    @Test
    fun unknownCheckingMapsToChecking() {
        assertEquals(
            ArSessionState.Checking,
            ArAvailabilityMapper.map(ArCoreAvailability.UNKNOWN_CHECKING)
        )
    }

    @Test
    fun missingOrOutdatedArCoreMapsToInstallState() {
        assertEquals(
            ArSessionState.NeedsInstallOrUpdate,
            ArAvailabilityMapper.map(ArCoreAvailability.SUPPORTED_NOT_INSTALLED)
        )
        assertEquals(
            ArSessionState.NeedsInstallOrUpdate,
            ArAvailabilityMapper.map(ArCoreAvailability.SUPPORTED_APK_TOO_OLD)
        )
    }

    @Test
    fun availabilityErrorsAreNotReportedAsReady() {
        assertEquals(
            ArSessionState.Error("Não foi possível verificar a compatibilidade com o ARCore."),
            ArAvailabilityMapper.map(ArCoreAvailability.UNKNOWN_ERROR)
        )
        assertEquals(
            ArSessionState.Error("A verificação de compatibilidade com o ARCore expirou."),
            ArAvailabilityMapper.map(ArCoreAvailability.UNKNOWN_TIMED_OUT)
        )
    }
}

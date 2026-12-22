package com.nyx.spatial.ar

sealed interface ArSessionState {
    data object Checking : ArSessionState
    data class Unsupported(val reason: String) : ArSessionState
    data object NeedsInstallOrUpdate : ArSessionState
    data object PermissionRequired : ArSessionState
    data object Ready : ArSessionState
    data object Paused : ArSessionState
    data class TrackingLimited(val reason: String) : ArSessionState
    data class Error(val reason: String) : ArSessionState
    data object Closed : ArSessionState
}

enum class ArCoreAvailability {
    SUPPORTED_INSTALLED,
    SUPPORTED_NOT_INSTALLED,
    SUPPORTED_APK_TOO_OLD,
    UNSUPPORTED_DEVICE_NOT_CAPABLE,
    UNKNOWN_CHECKING,
    UNKNOWN_ERROR,
    UNKNOWN_TIMED_OUT
}

object ArAvailabilityMapper {
    fun map(availability: ArCoreAvailability): ArSessionState =
        when (availability) {
            ArCoreAvailability.SUPPORTED_INSTALLED -> ArSessionState.Ready
            ArCoreAvailability.SUPPORTED_NOT_INSTALLED,
            ArCoreAvailability.SUPPORTED_APK_TOO_OLD -> ArSessionState.NeedsInstallOrUpdate
            ArCoreAvailability.UNSUPPORTED_DEVICE_NOT_CAPABLE -> ArSessionState.Unsupported(
                "Este aparelho não oferece suporte ao ARCore."
            )
            ArCoreAvailability.UNKNOWN_CHECKING -> ArSessionState.Checking
            ArCoreAvailability.UNKNOWN_ERROR -> ArSessionState.Error(
                "Não foi possível verificar a compatibilidade com o ARCore."
            )
            ArCoreAvailability.UNKNOWN_TIMED_OUT -> ArSessionState.Error(
                "A verificação de compatibilidade com o ARCore expirou."
            )
        }
}

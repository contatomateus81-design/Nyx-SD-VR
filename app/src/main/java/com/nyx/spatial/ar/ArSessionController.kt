package com.nyx.spatial.ar

enum class ArInstallResult {
    INSTALLED,
    INSTALL_REQUESTED
}

interface ArSessionPlatform {
    fun checkAvailability(): ArSessionState
    fun requestInstall(userRequested: Boolean): ArInstallResult
    fun hasCameraPermission(): Boolean
    fun requestCameraPermission()
    fun createSession()
    fun resumeSession()
    fun pauseSession()
    fun closeSession()
}

class ArSessionController(
    private val platform: ArSessionPlatform
) {
    var state: ArSessionState = ArSessionState.Checking
        private set

    var isClosed: Boolean = false
        private set

    private var installRequestIssued = false
    private var permissionRequestIssued = false
    private var permissionDenied = false
    private var sessionCreated = false

    fun start(): ArSessionState {
        if (isClosed) return ArSessionState.Closed
        if (permissionDenied) {
            return setState(
                ArSessionState.Error("A permissão da câmera foi negada.")
            )
        }
        if (sessionCreated) return resume()

        val availability = platform.checkAvailability()
        when (availability) {
            ArSessionState.Checking,
            is ArSessionState.Unsupported,
            is ArSessionState.Error -> return setState(availability)
            ArSessionState.Ready,
            ArSessionState.NeedsInstallOrUpdate -> Unit
            else -> return setState(
                ArSessionState.Error("O estado de compatibilidade do ARCore é inválido.")
            )
        }

        val installResult = try {
            platform.requestInstall(userRequested = !installRequestIssued)
        } catch (_: Exception) {
            return setState(
                ArSessionState.Error(
                    "Não foi possível instalar ou atualizar os serviços do ARCore."
                )
            )
        }

        if (installResult == ArInstallResult.INSTALL_REQUESTED) {
            installRequestIssued = true
            return setState(ArSessionState.NeedsInstallOrUpdate)
        }

        installRequestIssued = false

        if (!platform.hasCameraPermission()) {
            if (!permissionRequestIssued) {
                permissionRequestIssued = true
                platform.requestCameraPermission()
            }
            return setState(ArSessionState.PermissionRequired)
        }

        permissionRequestIssued = false
        return createAndResumeSession()
    }

    fun onCameraPermissionResult(granted: Boolean): ArSessionState {
        if (isClosed) return ArSessionState.Closed
        permissionRequestIssued = false
        if (!granted) {
            permissionDenied = true
            return setState(
                ArSessionState.Error("A permissão da câmera foi negada.")
            )
        }
        permissionDenied = false
        return start()
    }

    fun pause(): ArSessionState {
        if (isClosed) return ArSessionState.Closed
        if (sessionCreated &&
            (state == ArSessionState.Ready || state is ArSessionState.TrackingLimited)
        ) {
            return try {
                platform.pauseSession()
                setState(ArSessionState.Paused)
            } catch (_: Exception) {
                setState(
                    ArSessionState.Error("Não foi possível pausar a sessão AR.")
                )
            }
        }
        return state
    }

    fun resume(): ArSessionState {
        if (isClosed) return ArSessionState.Closed
        if (!sessionCreated) return start()
        return try {
            platform.resumeSession()
            setState(ArSessionState.Ready)
        } catch (_: Exception) {
            setState(
                ArSessionState.Error(
                    "Não foi possível retomar a sessão AR. Verifique a câmera e tente novamente."
                )
            )
        }
    }

    fun onTrackingLimited(reason: String): ArSessionState {
        if (isClosed) return ArSessionState.Closed
        if (!sessionCreated) return state
        return setState(ArSessionState.TrackingLimited(reason))
    }

    fun close(): ArSessionState {
        if (!isClosed) {
            isClosed = true
            if (sessionCreated) {
                try {
                    platform.closeSession()
                } finally {
                    sessionCreated = false
                }
            }
            state = ArSessionState.Closed
        }
        return ArSessionState.Closed
    }

    private fun createAndResumeSession(): ArSessionState =
        try {
            platform.createSession()
            sessionCreated = true
            platform.resumeSession()
            setState(ArSessionState.Ready)
        } catch (_: Exception) {
            if (sessionCreated) {
                runCatching { platform.closeSession() }
                sessionCreated = false
            }
            setState(
                ArSessionState.Error(
                    "Não foi possível iniciar a sessão AR neste aparelho."
                )
            )
        }

    private fun setState(newState: ArSessionState): ArSessionState {
        state = newState
        return newState
    }
}

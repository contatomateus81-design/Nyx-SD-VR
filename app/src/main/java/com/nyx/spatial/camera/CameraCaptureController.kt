package com.nyx.spatial.camera

interface CameraCapturePlatform {
    fun hasBackCamera(): Boolean
    fun hasCameraPermission(): Boolean
    fun requestCameraPermission()
    fun startCapture(
        onFrame: (CameraFrame) -> Unit,
        onStarted: () -> Unit,
        onError: (String) -> Unit
    )
    fun pauseCapture()
    fun closeCapture()
}

class CameraCaptureController(
    private val platform: CameraCapturePlatform,
    private val frameConsumer: CameraFrameConsumer = CameraFrameConsumer { it.close() },
    private val onStateChanged: (CameraCaptureState) -> Unit = {}
) {
    var state: CameraCaptureState = CameraCaptureState.Idle
        private set

    var isClosed: Boolean = false
        private set

    private var permissionRequestIssued = false
    private var permissionDenied = false
    private var generation = 0L

    fun start(): CameraCaptureState {
        if (isClosed) return CameraCaptureState.Closed
        if (permissionDenied) {
            return setState(CameraCaptureState.Error("A permissão da câmera foi negada."))
        }
        if (!platform.hasBackCamera()) {
            return setState(CameraCaptureState.CameraUnavailable)
        }
        if (!platform.hasCameraPermission()) {
            if (!permissionRequestIssued) {
                permissionRequestIssued = true
                platform.requestCameraPermission()
            }
            return setState(CameraCaptureState.PermissionRequired)
        }
        if (state == CameraCaptureState.Ready || state == CameraCaptureState.Starting) {
            return state
        }

        permissionRequestIssued = false
        val operation = ++generation
        setState(CameraCaptureState.Starting)
        return try {
            platform.startCapture(
                onFrame = { frame ->
                    if (!isClosed && operation == generation) frameConsumer.onFrame(frame)
                    else frame.close()
                },
                onStarted = {
                    if (!isClosed && operation == generation) setState(CameraCaptureState.Ready)
                },
                onError = { reason ->
                    if (!isClosed && operation == generation) {
                        setState(CameraCaptureState.Error(reason))
                    }
                }
            )
            state
        } catch (_: Exception) {
            setState(CameraCaptureState.Error("Não foi possível iniciar a câmera."))
        }
    }

    fun onCameraPermissionResult(granted: Boolean): CameraCaptureState {
        if (isClosed) return CameraCaptureState.Closed
        permissionRequestIssued = false
        if (!granted) {
            permissionDenied = true
            return setState(CameraCaptureState.Error("A permissão da câmera foi negada."))
        }
        permissionDenied = false
        return start()
    }

    fun pause(): CameraCaptureState {
        if (isClosed) return CameraCaptureState.Closed
        if (state == CameraCaptureState.Ready || state == CameraCaptureState.Starting) {
            generation += 1
            return try {
                platform.pauseCapture()
                setState(CameraCaptureState.Paused)
            } catch (_: Exception) {
                setState(CameraCaptureState.Error("Não foi possível pausar a câmera."))
            }
        }
        return state
    }

    fun resume(): CameraCaptureState {
        if (isClosed) return CameraCaptureState.Closed
        if (state != CameraCaptureState.Paused) return state
        return start()
    }

    fun close(): CameraCaptureState {
        if (!isClosed) {
            isClosed = true
            generation += 1
            try {
                platform.closeCapture()
            } finally {
                setState(CameraCaptureState.Closed)
            }
        }
        return CameraCaptureState.Closed
    }

    private fun setState(next: CameraCaptureState): CameraCaptureState {
        state = next
        onStateChanged(next)
        return next
    }
}

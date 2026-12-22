package com.nyx.spatial.camera

sealed interface CameraCaptureState {
    data object Idle : CameraCaptureState
    data object PermissionRequired : CameraCaptureState
    data object Starting : CameraCaptureState
    data object Ready : CameraCaptureState
    data object Paused : CameraCaptureState
    data object CameraUnavailable : CameraCaptureState
    data class Error(val reason: String) : CameraCaptureState
    data object Closed : CameraCaptureState
}

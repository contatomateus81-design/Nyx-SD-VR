package com.nyx.spatial.ar

import android.content.Context
import com.google.ar.core.ArCoreApk

class ArAvailabilityChecker(context: Context) {
    private val applicationContext = context.applicationContext

    fun check(): ArSessionState {
        val availability = try {
            ArCoreApk.getInstance().checkAvailability(applicationContext)
        } catch (_: Exception) {
            return ArSessionState.Error(
                "Não foi possível consultar os serviços de realidade aumentada."
            )
        }

        val mappedAvailability = when (availability) {
            ArCoreApk.Availability.SUPPORTED_INSTALLED ->
                ArCoreAvailability.SUPPORTED_INSTALLED
            ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED ->
                ArCoreAvailability.SUPPORTED_NOT_INSTALLED
            ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD ->
                ArCoreAvailability.SUPPORTED_APK_TOO_OLD
            ArCoreApk.Availability.UNSUPPORTED_DEVICE_NOT_CAPABLE ->
                ArCoreAvailability.UNSUPPORTED_DEVICE_NOT_CAPABLE
            ArCoreApk.Availability.UNKNOWN_CHECKING ->
                ArCoreAvailability.UNKNOWN_CHECKING
            ArCoreApk.Availability.UNKNOWN_ERROR ->
                ArCoreAvailability.UNKNOWN_ERROR
            ArCoreApk.Availability.UNKNOWN_TIMED_OUT ->
                ArCoreAvailability.UNKNOWN_TIMED_OUT
        }

        return ArAvailabilityMapper.map(mappedAvailability)
    }
}

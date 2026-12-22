package com.nyx.spatial.ar

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Session

class AndroidArSessionPlatform(
    private val activity: Activity
) : ArSessionPlatform {
    private val availabilityChecker = ArAvailabilityChecker(activity)
    private var session: Session? = null

    override fun checkAvailability(): ArSessionState =
        availabilityChecker.check()

    override fun requestInstall(userRequested: Boolean): ArInstallResult =
        when (ArCoreApk.getInstance().requestInstall(activity, userRequested)) {
            ArCoreApk.InstallStatus.INSTALLED -> ArInstallResult.INSTALLED
            ArCoreApk.InstallStatus.INSTALL_REQUESTED -> ArInstallResult.INSTALL_REQUESTED
        }

    override fun hasCameraPermission(): Boolean =
        activity.checkSelfPermission(Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    override fun requestCameraPermission() {
        activity.requestPermissions(
            arrayOf(Manifest.permission.CAMERA),
            CAMERA_PERMISSION_REQUEST_CODE
        )
    }

    override fun createSession() {
        if (session == null) {
            session = Session(activity)
        }
    }

    override fun resumeSession() {
        checkNotNull(session) { "ARCore session has not been created." }.resume()
    }

    override fun pauseSession() {
        session?.pause()
    }

    override fun closeSession() {
        session?.close()
        session = null
    }

    companion object {
        const val CAMERA_PERMISSION_REQUEST_CODE = 4102
    }
}

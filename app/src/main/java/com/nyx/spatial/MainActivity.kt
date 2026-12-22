package com.nyx.spatial

import android.app.Activity
import android.os.Bundle
import com.nyx.spatial.ar.AndroidArSessionPlatform
import com.nyx.spatial.ar.ArSessionController
import com.nyx.spatial.ar.ArSessionState
import com.nyx.spatial.ar.AndroidArSessionPlatform.Companion.CAMERA_PERMISSION_REQUEST_CODE
import com.nyx.spatial.ui.CompatibilityScreen

class MainActivity : Activity() {
    private lateinit var sessionController: ArSessionController
    private lateinit var compatibilityScreen: CompatibilityScreen
    private var arFlowRequested = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sessionController = ArSessionController(AndroidArSessionPlatform(this))
        compatibilityScreen = CompatibilityScreen(this) {
            arFlowRequested = true
            compatibilityScreen.render(sessionController.start())
        }
        setContentView(compatibilityScreen)
    }

    override fun onResume() {
        super.onResume()
        if (!arFlowRequested) return

        val nextState = when (sessionController.state) {
            ArSessionState.Paused -> sessionController.resume()
            ArSessionState.NeedsInstallOrUpdate,
            ArSessionState.Checking -> sessionController.start()
            else -> sessionController.state
        }
        compatibilityScreen.render(nextState)
    }

    override fun onPause() {
        if (::sessionController.isInitialized) {
            compatibilityScreen.render(sessionController.pause())
        }
        super.onPause()
    }

    @Deprecated("Use the Activity Result API when the onboarding flow is expanded.")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != CAMERA_PERMISSION_REQUEST_CODE) return

        val granted = grantResults.isNotEmpty() &&
            grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED
        compatibilityScreen.render(
            sessionController.onCameraPermissionResult(granted)
        )
    }

    override fun onDestroy() {
        if (::sessionController.isInitialized) {
            sessionController.close()
        }
        super.onDestroy()
    }
}

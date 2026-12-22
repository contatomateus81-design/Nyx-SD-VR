package com.nyx.spatial.ui

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.camera.view.PreviewView
import com.nyx.spatial.camera.CameraCaptureState
import com.nyx.spatial.tracking.InertialSensorCapabilities

class CameraPreviewScreen(
    context: Context,
    onStart: () -> Unit
) : LinearLayout(context) {
    val previewView = PreviewView(context)
    private val statusText = TextView(context)
    private val startButton = Button(context)

    init {
        orientation = VERTICAL
        setBackgroundColor(Color.rgb(24, 18, 38))

        val title = TextView(context).apply {
            text = "NYX Spatial Desktop"
            textSize = 24f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(16, 20, 16, 12)
        }
        statusText.apply {
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(16, 12, 16, 12)
        }
        startButton.apply {
            text = "Iniciar câmera"
            setOnClickListener { onStart() }
        }

        addView(title, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(
            previewView,
            LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
        )
        addView(statusText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(startButton, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        setPadding(12, 12, 12, 16)
        render(CameraCaptureState.Idle, InertialSensorCapabilities(false, false))
    }

    fun render(
        state: CameraCaptureState,
        sensors: InertialSensorCapabilities
    ) {
        val sensorStatus = when {
            sensors.supportsVisualInertialTracking -> "Giroscópio e acelerômetro disponíveis."
            !sensors.gyroscopeAvailable && !sensors.accelerometerAvailable ->
                "Giroscópio e acelerômetro não encontrados."
            !sensors.gyroscopeAvailable -> "Giroscópio não encontrado."
            else -> "Acelerômetro não encontrado."
        }
        statusText.text = when (state) {
            CameraCaptureState.Idle -> "A câmera só será iniciada quando você solicitar."
            CameraCaptureState.PermissionRequired -> "O NYX precisa da permissão da câmera."
            CameraCaptureState.Starting -> "Iniciando câmera..."
            CameraCaptureState.Ready -> "Câmera ativa. $sensorStatus"
            CameraCaptureState.Paused -> "Câmera pausada. $sensorStatus"
            CameraCaptureState.CameraUnavailable -> "Não foi encontrada uma câmera neste aparelho."
            is CameraCaptureState.Error -> state.reason
            CameraCaptureState.Closed -> "Captura encerrada."
        }
        startButton.text = when (state) {
            CameraCaptureState.Ready -> "Câmera ativa"
            CameraCaptureState.Closed -> "Encerrada"
            else -> "Iniciar câmera"
        }
        startButton.isEnabled = state != CameraCaptureState.Ready &&
            state != CameraCaptureState.Starting &&
            state != CameraCaptureState.Closed
    }
}

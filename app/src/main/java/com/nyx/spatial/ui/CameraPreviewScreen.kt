package com.nyx.spatial.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.camera.view.PreviewView
import com.nyx.spatial.camera.CameraCaptureState
import com.nyx.spatial.tracking.InertialSensorCapabilities

class CameraPreviewScreen(
    context: Context,
    onStart: () -> Unit
) : FrameLayout(context) {
    val previewView = PreviewView(context)
    private val windowsLayer = FrameLayout(context)
    private val statusText = TextView(context)
    private val startButton = Button(context)
    private var nextWindowNumber = 1

    init {
        setBackgroundColor(Color.BLACK)
        previewView.scaleType = PreviewView.ScaleType.FILL_CENTER
        addView(
            previewView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        )
        addView(
            windowsLayer,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        )

        val toolbar = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = GradientDrawable().apply {
                setColor(0xE6201729.toInt())
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), 0xFF76519A.toInt())
            }
            elevation = dp(8).toFloat()
        }
        val title = TextView(context).apply {
            text = "NYX SPATIAL DESKTOP"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(5), dp(2), dp(5), dp(7))
        }
        val controls = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        startButton.apply {
            text = "Iniciar câmera"
            isAllCaps = false
            setOnClickListener { onStart() }
        }
        val newWindowButton = Button(context).apply {
            text = "+ Janela"
            isAllCaps = false
            setOnClickListener { createBrowserWindow() }
        }
        controls.addView(
            startButton,
            LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(6) }
        )
        controls.addView(newWindowButton, LinearLayout.LayoutParams(0, dp(46), 1f))
        statusText.apply {
            textSize = 12f
            setTextColor(0xFFE0D7EA.toInt())
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(5), dp(5), dp(5), dp(2))
        }
        toolbar.addView(title, LinearLayout.LayoutParams(
            LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT
        ))
        toolbar.addView(controls, LinearLayout.LayoutParams(
            LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT
        ))
        toolbar.addView(statusText, LinearLayout.LayoutParams(
            LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT
        ))
        addView(
            toolbar,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.TOP).apply {
                setMargins(dp(10), dp(10), dp(10), 0)
            }
        )

        render(CameraCaptureState.Idle, InertialSensorCapabilities(false, false))
    }

    private fun createBrowserWindow() {
        val number = nextWindowNumber++
        val browserWindow = BrowserWindow(context, number) { closingWindow ->
            windowsLayer.removeView(closingWindow)
            closingWindow.destroy()
        }
        val offset = (number - 1) % 4
        val params = LayoutParams(dp(340), dp(440), Gravity.TOP or Gravity.START).apply {
            leftMargin = dp(12 + offset * 18)
            topMargin = dp(148 + offset * 24)
        }
        windowsLayer.addView(browserWindow, params)
        browserWindow.bringToFront()
    }

    fun destroyWindows() {
        val windows = (0 until windowsLayer.childCount)
            .mapNotNull { windowsLayer.getChildAt(it) as? BrowserWindow }
        windows.forEach { it.destroy() }
        windowsLayer.removeAllViews()
    }

    fun render(
        state: CameraCaptureState,
        sensors: InertialSensorCapabilities
    ) {
        val sensorStatus = when {
            sensors.supportsVisualInertialTracking -> "IMU: giroscópio + acelerômetro."
            !sensors.gyroscopeAvailable && !sensors.accelerometerAvailable ->
                "IMU: sensores inerciais não encontrados."
            !sensors.gyroscopeAvailable -> "IMU: giroscópio não encontrado."
            else -> "IMU: acelerômetro não encontrado."
        }
        statusText.text = when (state) {
            CameraCaptureState.Idle -> "Câmera desligada. Abra uma janela do navegador quando quiser."
            CameraCaptureState.PermissionRequired -> "Permita o acesso à câmera para iniciar o ambiente."
            CameraCaptureState.Starting -> "Iniciando câmera…"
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

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}

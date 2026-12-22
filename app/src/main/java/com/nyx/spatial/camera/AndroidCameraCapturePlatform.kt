package com.nyx.spatial.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class AndroidCameraCapturePlatform(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val previewView: PreviewView,
    private val requestPermission: () -> Unit
) : CameraCapturePlatform {
    private var cameraProvider: ProcessCameraProvider? = null
    private var analysisExecutor: ExecutorService? = null
    private var closed = false
    private var generation = 0L

    override fun hasBackCamera(): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

    override fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    override fun requestCameraPermission() = requestPermission()

    override fun startCapture(
        onFrame: (CameraFrame) -> Unit,
        onStarted: () -> Unit,
        onError: (String) -> Unit
    ) {
        closed = false
        val request = ++generation
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            if (closed || request != generation) return@addListener
            try {
                val provider = providerFuture.get()
                cameraProvider = provider
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                val executor = analysisExecutor ?: Executors.newSingleThreadExecutor().also {
                    analysisExecutor = it
                }
                analysis.setAnalyzer(executor) { image ->
                    try {
                        onFrame(CameraFrame(image))
                    } catch (_: Exception) {
                        image.close()
                    }
                }
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
                if (request == generation && !closed) onStarted()
                else provider.unbindAll()
            } catch (_: Exception) {
                if (request == generation && !closed) {
                    onError("Não foi possível abrir a câmera traseira neste aparelho.")
                }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    override fun pauseCapture() {
        generation += 1
        cameraProvider?.unbindAll()
    }

    override fun closeCapture() {
        generation += 1
        closed = true
        cameraProvider?.unbindAll()
        cameraProvider = null
        analysisExecutor?.shutdown()
        analysisExecutor = null
    }
}

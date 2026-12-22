package com.nyx.spatial.ui

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.nyx.spatial.ar.ArSessionState

class CompatibilityScreen(
    context: Context,
    onStartAr: () -> Unit
) : LinearLayout(context) {
    private val statusText = TextView(context)
    private val startButton = Button(context)

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        setPadding(32, 48, 32, 48)
        setBackgroundColor(Color.rgb(24, 18, 38))

        val title = TextView(context).apply {
            text = "NYX Spatial Desktop"
            textSize = 26f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        statusText.apply {
            textSize = 16f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 32)
        }

        startButton.apply {
            text = "Iniciar AR"
            setOnClickListener { onStartAr() }
        }

        addView(
            title,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        )
        addView(
            statusText,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        )
        addView(
            startButton,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        )

        showWelcome()
    }

    fun showWelcome() {
        statusText.text =
            "Inicie a experiência para verificar a compatibilidade e preparar a sessão AR."
        startButton.isEnabled = true
        startButton.text = "Iniciar AR"
    }

    fun render(state: ArSessionState) {
        statusText.text = when (state) {
            ArSessionState.Checking -> "Verificando a compatibilidade com o ARCore..."
            is ArSessionState.Unsupported -> state.reason
            ArSessionState.NeedsInstallOrUpdate ->
                "O Google Play Services para RA precisa ser instalado ou atualizado. Conclua a etapa exibida e volte ao NYX."
            ArSessionState.PermissionRequired ->
                "O NYX precisa da permissão da câmera para iniciar a experiência AR."
            ArSessionState.Ready ->
                "Sessão AR iniciada. A composição das janelas espaciais será ativada nas próximas etapas."
            ArSessionState.Paused -> "Sessão AR pausada."
            is ArSessionState.TrackingLimited ->
                "Rastreamento limitado: ${state.reason}"
            is ArSessionState.Error -> state.reason
            ArSessionState.Closed -> "Sessão AR encerrada."
        }

        startButton.isEnabled = state != ArSessionState.Ready &&
            state != ArSessionState.Closed
        startButton.text = when (state) {
            ArSessionState.Ready -> "AR iniciado"
            ArSessionState.Closed -> "Sessão encerrada"
            else -> "Tentar novamente"
        }
    }
}

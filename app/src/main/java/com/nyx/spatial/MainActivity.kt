package com.nyx.spatial

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val welcome = TextView(this).apply {
            text = "NYX Spatial Desktop\n\nBase Android pronta. A experiência AR será inicializada nas próximas etapas."
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(32, 32, 32, 32)
            setBackgroundColor(Color.rgb(24, 18, 38))
        }

        setContentView(welcome)
    }
}

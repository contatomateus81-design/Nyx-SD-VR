package com.nyx.spatial.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

/**
 * A movable, independent in-app browser surface hosted above the camera preview.
 * Web content is restricted to normal HTTP(S) navigation; local file access is disabled.
 */
class BrowserWindow(
    context: Context,
    windowNumber: Int,
    private val onClose: (BrowserWindow) -> Unit
) : LinearLayout(context) {
    private val titleView = TextView(context)
    private val addressField = EditText(context)
    private val webView = WebView(context)
    private var destroyed = false

    init {
        orientation = VERTICAL
        setBackgroundColor(Color.rgb(30, 25, 42))
        elevation = dp(12).toFloat()
        background = GradientDrawable().apply {
            setColor(Color.rgb(30, 25, 42))
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), Color.rgb(130, 88, 190))
        }
        clipToOutline = true

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(4), dp(6), dp(4))
            setBackgroundColor(Color.rgb(55, 39, 75))
        }
        titleView.apply {
            text = "Navegador $windowNumber"
            setTextColor(Color.WHITE)
            textSize = 14f
            maxLines = 1
            setPadding(dp(4), dp(8), dp(4), dp(8))
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }
        titleView.setOnTouchListener(::handleDrag)
        header.addView(titleView)
        header.addView(actionButton("‹") { if (webView.canGoBack()) webView.goBack() })
        header.addView(actionButton("›") { if (webView.canGoForward()) webView.goForward() })
        header.addView(actionButton("↻") { webView.reload() })
        header.addView(actionButton("×") { onClose(this) })
        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, dp(46)))

        val addressRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(7), dp(5), dp(7), dp(5))
        }
        addressField.apply {
            hint = "https://…"
            setSingleLine(true)
            textSize = 13f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
            setPadding(dp(9), dp(2), dp(9), dp(2))
            setBackgroundColor(Color.rgb(48, 42, 58))
            layoutParams = LayoutParams(0, dp(42), 1f)
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO) {
                    navigateFromAddress()
                    true
                } else false
            }
        }
        addressRow.addView(addressField)
        addressRow.addView(actionButton("Ir") { navigateFromAddress() })
        addView(addressRow, LayoutParams(LayoutParams.MATCH_PARENT, dp(54)))

        webView.apply {
            setBackgroundColor(Color.WHITE)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.setSupportMultipleWindows(false)
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                settings.safeBrowsingEnabled = true
            }
            webChromeClient = object : WebChromeClient() {
                override fun onReceivedTitle(view: WebView?, title: String?) {
                    titleView.text = title?.takeIf { it.isNotBlank() } ?: "Navegador $windowNumber"
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest
                ): Boolean = !isWebUrl(request.url.toString())

                override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean =
                    !isWebUrl(url)

                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    if (!url.isNullOrBlank() && isWebUrl(url)) addressField.setText(url)
                }
            }
        }
        addView(webView, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        webView.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) bringToFront()
            false
        }
        webView.loadUrl("https://www.google.com")
    }

    private fun navigateFromAddress() {
        val raw = addressField.text.toString().trim()
        if (raw.isEmpty()) return
        val normalized = when {
            raw.startsWith("https://", true) || raw.startsWith("http://", true) -> raw
            raw.contains(" ") || !raw.contains(".") -> "https://www.google.com/search?q=" +
                android.net.Uri.encode(raw)
            else -> "https://$raw"
        }
        if (isWebUrl(normalized)) webView.loadUrl(normalized)
    }

    private fun isWebUrl(value: String): Boolean =
        value.startsWith("https://", true) || value.startsWith("http://", true)

    private fun actionButton(label: String, action: () -> Unit): Button =
        Button(context).apply {
            text = label
            textSize = 15f
            minWidth = dp(38)
            minimumWidth = dp(38)
            minHeight = dp(40)
            minimumHeight = dp(40)
            setPadding(dp(3), 0, dp(3), 0)
            setOnClickListener { action() }
        }

    private var lastRawX = 0f
    private var lastRawY = 0f

    private fun handleDrag(view: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastRawX = event.rawX
                lastRawY = event.rawY
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val params = layoutParams as? ViewGroup.MarginLayoutParams ?: return false
                val dx = (event.rawX - lastRawX).toInt()
                val dy = (event.rawY - lastRawY).toInt()
                val parent = this.parent as? ViewGroup
                val maxLeft = ((parent?.width ?: 0) - width).coerceAtLeast(0)
                val maxTop = ((parent?.height ?: 0) - height).coerceAtLeast(0)
                params.leftMargin = (params.leftMargin + dx).coerceIn(0, maxLeft)
                params.topMargin = (params.topMargin + dy).coerceIn(0, maxTop)
                layoutParams = params
                lastRawX = event.rawX
                lastRawY = event.rawY
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> return true
        }
        return false
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        webView.stopLoading()
        webView.loadUrl("about:blank")
        webView.clearHistory()
        webView.removeAllViews()
        webView.destroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}

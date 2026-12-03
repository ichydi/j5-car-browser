package com.example.j5carbrowser

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var urlInput: EditText

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.phoneWebView)
        urlInput = findViewById(R.id.urlInput)

        val prefs = getSharedPreferences("j5_browser_prefs", Context.MODE_PRIVATE)
        val savedUrl = prefs.getString("last_url", "https://www.netflix.com") ?: "https://www.netflix.com"

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            userAgentString = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        }

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                if (!url.isNullOrBlank()) {
                    urlInput.setText(url)
                    prefs.edit().putString("last_url", url).apply()
                    cookieManager.flush()
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread { request.grant(request.resources) }
            }
        }

        fun loadFromInput() {
            var input = urlInput.text.toString().trim()
            if (input.isEmpty()) return
            input = if (input.startsWith("http://") || input.startsWith("https://")) {
                input
            } else if (input.contains(".") && !input.contains(" ")) {
                "https://$input"
            } else {
                "https://www.google.com/search?q=${input.replace(" ", "+")}"
            }
            webView.loadUrl(input)
        }

        findViewById<Button>(R.id.btnGo).setOnClickListener { loadFromInput() }
        urlInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO) {
                loadFromInput()
                true
            } else false
        }

        findViewById<Button>(R.id.btnNetflix).setOnClickListener {
            webView.loadUrl("https://www.netflix.com")
        }

        findViewById<Button>(R.id.btnBack).setOnClickListener {
            if (webView.canGoBack()) webView.goBack()
        }

        webView.loadUrl(savedUrl)
    }

    override fun onPause() {
        super.onPause()
        CookieManager.getInstance().flush()
    }
}

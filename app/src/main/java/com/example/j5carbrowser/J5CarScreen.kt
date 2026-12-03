package com.example.j5carbrowser

import android.annotation.SuppressLint
import android.app.Presentation
import android.content.Context
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Bundle
import android.os.SystemClock
import android.view.Display
import android.view.MotionEvent
import android.view.Surface
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate

class J5CarScreen(carContext: CarContext) : Screen(carContext) {

    private var virtualDisplay: VirtualDisplay? = null
    private var presentation: BrowserPresentation? = null

    private fun getSavedUrl(): String {
        val prefs = carContext.getSharedPreferences("j5_browser_prefs", Context.MODE_PRIVATE)
        return prefs.getString("last_url", "https://www.netflix.com") ?: "https://www.netflix.com"
    }

    init {
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(object : SurfaceCallback {
            override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
                val surface = surfaceContainer.surface ?: return
                setupVirtualDisplay(
                    surface,
                    surfaceContainer.width,
                    surfaceContainer.height,
                    surfaceContainer.dpi
                )
            }

            override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
                presentation?.dismiss()
                presentation = null
                virtualDisplay?.release()
                virtualDisplay = null
            }

            override fun onClick(x: Float, y: Float) {
                presentation?.simulateTap(x, y)
            }

            override fun onScroll(distanceX: Float, distanceY: Float) {
                presentation?.scrollWebView(distanceX.toInt(), distanceY.toInt())
            }
        })
    }

    private fun setupVirtualDisplay(surface: Surface, width: Int, height: Int, dpi: Int) {
        val displayManager = carContext.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        virtualDisplay = displayManager.createVirtualDisplay(
            "J5CarDisplay",
            width,
            height,
            dpi,
            surface,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY
        )
        virtualDisplay?.display?.let { display ->
            presentation = BrowserPresentation(carContext, display, getSavedUrl())
            presentation?.show()
        }
    }

    override fun onGetTemplate(): Template {
        val actionStrip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle("Netflix")
                    .setOnClickListener {
                        presentation?.loadUrl("https://www.netflix.com")
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle("Google")
                    .setOnClickListener {
                        presentation?.loadUrl("https://www.google.com")
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle("Sync Phone")
                    .setOnClickListener {
                        presentation?.loadUrl(getSavedUrl())
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle("Back")
                    .setOnClickListener {
                        presentation?.goBack()
                    }
                    .build()
            )
            .build()

        return NavigationTemplate.Builder()
            .setActionStrip(actionStrip)
            .build()
    }
}

class BrowserPresentation(
    context: Context,
    display: Display,
    private val initialUrl: String
) : Presentation(context, display) {

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(context)
        setContentView(webView)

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

        webView.webViewClient = WebViewClient()
        webView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                request.grant(request.resources)
            }
        }

        webView.loadUrl(initialUrl)
    }

    fun loadUrl(url: String) = webView.loadUrl(url)
    fun goBack() { if (webView.canGoBack()) webView.goBack() }
    fun scrollWebView(dx: Int, dy: Int) = webView.scrollBy(dx, dy)

    fun simulateTap(x: Float, y: Float) {
        val downTime = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
        val up = MotionEvent.obtain(downTime, downTime + 50, MotionEvent.ACTION_UP, x, y, 0)
        webView.dispatchTouchEvent(down)
        webView.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }
}

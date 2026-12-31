package com.velotube.app

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowInsets
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.Locale

data class MediaPlaybackState(
    val isPlaying: Boolean = false,
    val title: String = "YouTube",
    val isWatchPage: Boolean = false
)

class VeloJsBridge(
    private val onJsAdBlockedCallback: (Int) -> Unit,
    private val onMediaStateCallback: (MediaPlaybackState) -> Unit,
    private val onVideoEndedCallback: () -> Unit,
    private val onControlsVisibilityCallback: (Boolean) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onJsAdBlocked(count: Int) {
        if (count > 0) {
            onJsAdBlockedCallback(count)
        }
    }

    @JavascriptInterface
    fun onMediaStateChanged(isPlaying: Boolean, title: String?, isWatchPage: Boolean) {
        val cleanTitle = title?.trim().orEmpty().ifBlank { "YouTube" }
        mainHandler.post {
            onMediaStateCallback(
                MediaPlaybackState(
                    isPlaying = isPlaying,
                    title = cleanTitle,
                    isWatchPage = isWatchPage
                )
            )
        }
    }

    @JavascriptInterface
    fun onVideoEnded() {
        mainHandler.post { onVideoEndedCallback() }
    }

    @JavascriptInterface
    fun onControlsVisibilityChanged(visible: Boolean) {
        mainHandler.post { onControlsVisibilityCallback(visible) }
    }
}

enum class NavTab(
    val key: String,
    val label: String,
    val url: String
) {
    HOME(key = "home", label = "Trang chủ", url = "https://m.youtube.com/"),
    SHORTS(key = "shorts", label = "Shorts", url = "https://m.youtube.com/shorts"),
    SUBS(key = "subs", label = "Đăng ký", url = "https://m.youtube.com/feed/subscriptions"),
    YOU(key = "you", label = "Bạn", url = "https://m.youtube.com/feed/library");

    companion object {
        fun fromUrl(url: String?): NavTab? {
            if (url.isNullOrBlank()) return HOME
            val path = runCatching { Uri.parse(url).path.orEmpty().lowercase(Locale.ROOT) }.getOrNull().orEmpty()
            return when {
                path == "" || path == "/" || path.startsWith("/feed/explore") -> HOME
                path.startsWith("/shorts") -> SHORTS
                path.startsWith("/feed/subscriptions") -> SUBS
                path.startsWith("/feed/library") ||
                    path.startsWith("/feed/you") ||
                    path.startsWith("/feed/history") ||
                    path.startsWith("/feed/playlists") -> YOU
                else -> null
            }
        }
    }
}

class VeloWebView(context: Context) : WebView(context) {

    @Volatile
    var backgroundPlayEnabled: Boolean = true

    private val adblockScript: String by lazy {
        context.assets.open("youtube_adblock.js").bufferedReader().use { it.readText() }
    }

    private val gifCommentsScript: String by lazy {
        context.assets.open("youtube_gif_comments.js").bufferedReader().use { it.readText() }
    }

    private val cinematicScript: String by lazy {
        context.assets.open("youtube_cinematic.js").bufferedReader().use { it.readText() }
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        // Compose already pads statusBars and navigationBars outside VeloWebView.
        // Forward zero cutout/bar insets (preserving IME keyboard insets) so Chromium
        // never caches a landscape camera-cutout safe-area-inset-left after exiting fullscreen.
        val compat = WindowInsetsCompat.toWindowInsetsCompat(insets, this)
        val imeInsets = compat.getInsets(WindowInsetsCompat.Type.ime())
        val cleaned = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.ime(), imeInsets)
            .build()
            .toWindowInsets()
        val fallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            @Suppress("DEPRECATION")
            insets.consumeDisplayCutout()
        } else {
            insets
        }
        return super.onApplyWindowInsets(cleaned ?: fallback)
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        // ponytail: spoof VISIBLE when background audio is enabled so Chromium does not suspend HTML5 media;
        // ceiling: Android Doze may still throttle without MediaPlaybackService foreground notification.
        if (backgroundPlayEnabled && visibility != View.VISIBLE) {
            super.onWindowVisibilityChanged(View.VISIBLE)
        } else {
            super.onWindowVisibilityChanged(visibility)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun configure(
        adblockEngine: AdblockEngine,
        settingsProvider: () -> VeloSettings,
        onAdBlocked: (Int) -> Unit,
        onMediaStateChanged: (MediaPlaybackState) -> Unit,
        onVideoEnded: () -> Unit,
        onControlsVisibilityChanged: (Boolean) -> Unit,
        onProgressChanged: (Int) -> Unit,
        onNavigationStateChanged: (canGoBack: Boolean, url: String) -> Unit,
        onMainFrameError: (String?) -> Unit,
        onEnterFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit,
        onExitFullscreen: () -> Unit
    ) {
        setBackgroundColor(canvasColorFor(settingsProvider().themePreset))
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        isNestedScrollingEnabled = true
        setRendererPriorityPolicy(RENDERER_PRIORITY_IMPORTANT, false)

        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = false
            displayZoomControls = false
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            cacheMode = WebSettings.LOAD_DEFAULT
            javaScriptCanOpenWindowsAutomatically = true

            // Strip "; wv" token so standard Google Sign-In works smoothly in WebView
            val baseUa = userAgentString ?: ""
            if (baseUa.contains("; wv")) {
                userAgentString = baseUa.replace("; wv", "")
            }
        }

        val cookies = CookieManager.getInstance()
        cookies.setAcceptCookie(true)
        cookies.setAcceptThirdPartyCookies(this, true)

        addJavascriptInterface(
            VeloJsBridge(onAdBlocked, onMediaStateChanged, onVideoEnded, onControlsVisibilityChanged),
            "VeloBridge"
        )

        // Register adblock + GIF comments resolver + Studio CSS/SPA router at DOCUMENT_START
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            val ytOrigins = setOf(
                "https://m.youtube.com",
                "https://www.youtube.com",
                "https://youtube.com",
                "https://music.youtube.com"
            )
            WebViewCompat.addDocumentStartJavaScript(this, adblockScript, ytOrigins)
            WebViewCompat.addDocumentStartJavaScript(this, gifCommentsScript, ytOrigins)
            WebViewCompat.addDocumentStartJavaScript(this, cinematicScript, ytOrigins)
        }

        webViewClient = object : WebViewClient() {

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val req = request ?: return null
                if (req.isForMainFrame) return null

                val cfg = settingsProvider()
                if (!cfg.adBlockEnabled) return null

                val urlStr = req.url?.toString() ?: return null
                if (adblockEngine.shouldBlock(urlStr)) {
                    onAdBlocked(1)
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        ByteArrayInputStream(ByteArray(0))
                    )
                }
                return null
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false

                // Intercept YouTube app intents and keep them inside VeloTube
                if (scheme == "intent" || scheme == "vnd.youtube") {
                    val converted = convertYoutubeIntentToHttps(uri.toString())
                    if (converted != null) {
                        view?.loadUrl(converted)
                    }
                    return true
                }

                if (scheme != "http" && scheme != "https") {
                    openExternally(context, uri)
                    return true
                }

                val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
                if (isInAppHost(host)) {
                    return false
                }

                // External links (e.g., video descriptions) open in the user's default browser
                openExternally(context, uri)
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                onMainFrameError(null)
                onNavigationStateChanged(canGoBack(), url.orEmpty())
                if (isYoutubeUrl(url)) {
                    injectScriptsAndApply(settingsProvider(), adblockEngine.currentSnapshot.cosmeticCss)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                CookieManager.getInstance().flush()
                onNavigationStateChanged(canGoBack(), url.orEmpty())
                if (isYoutubeUrl(url)) {
                    injectScriptsAndApply(settingsProvider(), adblockEngine.currentSnapshot.cosmeticCss)
                }
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                // Keep SPA transitions zero-latency: JS state-navigateend already syncs route styles & quality
                onNavigationStateChanged(canGoBack(), url.orEmpty())
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true && error != null && error.errorCode != ERROR_UNKNOWN) {
                    onMainFrameError(error.description?.toString() ?: "Không thể kết nối tới YouTube")
                }
            }
        }

        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgressChanged(newProgress)
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view != null && callback != null) {
                    onEnterFullscreen(view, callback)
                }
            }

            override fun onHideCustomView() {
                onExitFullscreen()
            }
        }
    }

    fun injectScriptsAndApply(settings: VeloSettings, cosmeticCss: String) {
        backgroundPlayEnabled = settings.backgroundPlay
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            evaluateJavascript(adblockScript, null)
            evaluateJavascript(gifCommentsScript, null)
            evaluateJavascript(cinematicScript, null)
        }
        syncLiveSettings(settings, cosmeticCss)
    }

    fun syncLiveSettings(settings: VeloSettings, cosmeticCss: String) {
        backgroundPlayEnabled = settings.backgroundPlay
        setBackgroundColor(canvasColorFor(settings.themePreset))
        val cssToApply = if (settings.adBlockEnabled) cosmeticCss else ""
        val quotedCosmetic = JSONObject.quote(cssToApply)
        val quotedQuality = JSONObject.quote(settings.videoQuality.jsValue)
        val quotedTheme = JSONObject.quote(settings.themePreset.jsValue)
        val js = """
            (function() {
              if (typeof window.__velotubeUpdateCfg === 'function') {
                window.__velotubeUpdateCfg(${settings.adBlockEnabled}, ${settings.backgroundPlay}, ${settings.playbackSpeed}, $quotedQuality);
              }
              if (typeof window.__velotubeApplyVisuals === 'function') {
                window.__velotubeApplyVisuals(${settings.cinematicGlassTheme}, ${settings.hideShorts}, ${settings.hideBanners}, $quotedCosmetic, $quotedTheme);
              }
            })();
        """.trimIndent()
        evaluateJavascript(js, null)
    }

    private fun canvasColorFor(preset: VeloThemePreset): Int = when (preset) {
        VeloThemePreset.AURORA -> 0xFF060711.toInt()
        VeloThemePreset.CRIMSON -> 0xFF030307.toInt()
        VeloThemePreset.OCEAN -> 0xFF040912.toInt()
    }

    fun setAspectRatio(mode: AspectRatioMode, isFullscreen: Boolean) {
        evaluateJavascript(
            "window.__velotubeSetAspectRatio && window.__velotubeSetAspectRatio(${JSONObject.quote(mode.jsValue)}, $isFullscreen);",
            null
        )
    }

    fun togglePlayback() {
        evaluateJavascript("window.__velotubeTogglePlay && window.__velotubeTogglePlay();", null)
    }

    fun pausePlayback() {
        evaluateJavascript("window.__velotubePause && window.__velotubePause();", null)
    }

    fun navigateTab(tab: NavTab) {
        val js = "window.__velotubeNavTab ? window.__velotubeNavTab(${JSONObject.quote(tab.key)}) : false;"
        evaluateJavascript(js) { routed ->
            if (routed != "true") {
                loadUrl(tab.url)
            }
        }
    }

    fun resetViewportLayout() {
        requestApplyInsets()
        evaluateJavascript("window.__velotubeResetViewport && window.__velotubeResetViewport();", null)
    }

    companion object {
        const val HOME_URL = "https://m.youtube.com"

        private val IN_APP_HOST_SUFFIXES = listOf(
            "youtube.com",
            "youtu.be",
            "google.com",
            "google.com.vn",
            "google.co.uk",
            "gstatic.com",
            "googleapis.com",
            "googleusercontent.com"
        )

        private fun isInAppHost(host: String): Boolean {
            if (host.isEmpty()) return false
            return IN_APP_HOST_SUFFIXES.any { host == it || host.endsWith(".$it") }
        }

        private fun isYoutubeUrl(url: String?): Boolean {
            if (url.isNullOrBlank()) return false
            val host = runCatching { Uri.parse(url).host?.lowercase(Locale.ROOT) }.getOrNull().orEmpty()
            return host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be"
        }

        private fun convertYoutubeIntentToHttps(raw: String): String? {
            if (raw.startsWith("vnd.youtube:")) {
                val id = raw.removePrefix("vnd.youtube:").substringBefore('?').trim('/')
                if (id.isNotEmpty()) return "https://m.youtube.com/watch?v=$id"
            }
            if (raw.startsWith("intent://")) {
                val body = raw.removePrefix("intent://").substringBefore("#Intent")
                if (body.contains("youtube.com") || body.contains("youtu.be")) {
                    return "https://$body"
                }
            }
            return null
        }

        private fun openExternally(context: Context, uri: Uri) {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}

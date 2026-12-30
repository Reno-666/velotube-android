package com.velotube.app

import android.Manifest
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.velotube.app.ui.GlassBottomDock
import com.velotube.app.ui.OfflineErrorOverlay
import com.velotube.app.ui.VeloColors
import com.velotube.app.ui.VeloControlSheet
import com.velotube.app.ui.VeloTubeTheme
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class MainActivity : ComponentActivity() {

    private lateinit var settingsStore: SettingsStore
    private val adblockEngine = AdblockEngine()
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val blockedAtomic = AtomicInteger(0)

    private var webView: VeloWebView? = null
    private var fullscreenView by mutableStateOf<View?>(null)
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null

    private var appSettings by mutableStateOf(VeloSettings())
    private var mediaState by mutableStateOf(MediaPlaybackState())
    private var loadProgress by mutableIntStateOf(0)
    private var activeTab by mutableStateOf<NavTab?>(NavTab.HOME)
    private var blockedCount by mutableIntStateOf(0)
    private var loadedRulesCount by mutableIntStateOf(0)
    private var isInPip by mutableStateOf(false)
    private var showControlSheet by mutableStateOf(false)
    private var isRefreshingFilters by mutableStateOf(false)
    private var filterStatusMessage by mutableStateOf<String?>(null)
    private var mainFrameError by mutableStateOf<String?>(null)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Notification permission is optional; background playback still runs. */ }

    private val mediaControlReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.getStringExtra(MediaPlaybackService.EXTRA_CMD)) {
                MediaPlaybackService.CMD_TOGGLE -> webView?.togglePlayback()
                MediaPlaybackService.CMD_PAUSE -> webView?.pausePlayback()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.P..Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        settingsStore = SettingsStore(this)
        appSettings = settingsStore.load()
        loadInitialFilters()

        registerMediaReceiver()
        setupBackNavigation()

        val initialUrl = extractYoutubeUrlFromIntent(intent) ?: VeloWebView.HOME_URL
        activeTab = NavTab.fromUrl(initialUrl)

        setContent {
            VeloTubeTheme {
                val isFullscreen = fullscreenView != null
                val hideChrome = isFullscreen || isInPip

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(VeloColors.OledBlack)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (hideChrome) Modifier
                                else Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            )
                    ) {
                        AnimatedVisibility(
                            visible = !hideChrome && loadProgress in 1..99,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            LinearProgressIndicator(
                                progress = { loadProgress / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp),
                                color = VeloColors.CrimsonAccent,
                                trackColor = VeloColors.OledBlack
                            )
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    VeloWebView(ctx).apply {
                                        layoutParams = FrameLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        backgroundPlayEnabled = appSettings.backgroundPlay
                                        configure(
                                            adblockEngine = adblockEngine,
                                            settingsProvider = { appSettings },
                                            onAdBlocked = { delta ->
                                                val total = blockedAtomic.addAndGet(delta)
                                                runOnUiThread { blockedCount = total }
                                            },
                                            onMediaStateChanged = { state ->
                                                mediaState = state
                                                updatePipParams()
                                                syncBackgroundService()
                                                if (state.isPlaying) {
                                                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                                                } else {
                                                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                                                }
                                            },
                                            onProgressChanged = { progress -> loadProgress = progress },
                                            onNavigationStateChanged = { _, url ->
                                                activeTab = NavTab.fromUrl(url)
                                            },
                                            onMainFrameError = { err -> mainFrameError = err },
                                            onEnterFullscreen = { view, cb -> enterFullscreen(view, cb) },
                                            onExitFullscreen = { exitFullscreen() }
                                        )
                                        webView = this
                                        loadUrl(initialUrl)
                                    }
                                }
                            )

                            mainFrameError?.let { errText ->
                                OfflineErrorOverlay(
                                    message = errText,
                                    onRetry = {
                                        mainFrameError = null
                                        webView?.reload()
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        if (!hideChrome) {
                            GlassBottomDock(
                                activeTab = activeTab,
                                settings = appSettings,
                                blockedCount = blockedCount,
                                onSelectTab = { tab ->
                                    activeTab = tab
                                    webView?.navigateTab(tab)
                                },
                                onPipClick = { enterPipMode() },
                                onControlsClick = { showControlSheet = true }
                            )
                        }
                    }

                    // Fullscreen HTML5 video container
                    fullscreenView?.let { customVideoView ->
                        AndroidView(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(VeloColors.OledBlack),
                            factory = {
                                (customVideoView.parent as? ViewGroup)?.removeView(customVideoView)
                                customVideoView
                            }
                        )
                    }

                    if (showControlSheet && !hideChrome) {
                        VeloControlSheet(
                            settings = appSettings,
                            blockedCount = blockedCount,
                            loadedRulesCount = loadedRulesCount,
                            isRefreshingFilters = isRefreshingFilters,
                            filterStatusMessage = filterStatusMessage,
                            onDismiss = { showControlSheet = false },
                            onUpdateSettings = { updated -> applySettings(updated) },
                            onRefreshFilters = { refreshFilterLists(appSettings.filterSource) },
                            onEnterPip = { enterPipMode() },
                            onReloadPage = { webView?.reload() }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractYoutubeUrlFromIntent(intent)?.let { url ->
            webView?.loadUrl(url)
        }
    }

    override fun onResume() {
        super.onResume()
        webView?.onResume()
        webView?.resumeTimers()
        updatePipParams()
        syncBackgroundService()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (appSettings.autoPipOnLeave && mediaState.isPlaying && !isInPip) {
            enterPipMode()
        }
    }

    override fun onPause() {
        super.onPause()
        val keepAlive = isInPip || (appSettings.backgroundPlay && !isFinishing)
        if (!keepAlive) {
            webView?.onPause()
        }
    }

    override fun onDestroy() {
        MediaPlaybackService.stop(this)
        runCatching { unregisterReceiver(mediaControlReceiver) }
        webView?.destroy()
        webView = null
        ioExecutor.shutdownNow()
        super.onDestroy()
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPip = isInPictureInPictureMode
        webView?.setPipVisualMode(isInPictureInPictureMode)
        if (!isInPictureInPictureMode && fullscreenView != null) {
            exitFullscreen()
        }
    }

    private fun syncBackgroundService() {
        if (!isFinishing && appSettings.backgroundPlay && mediaState.isPlaying) {
            runCatching {
                MediaPlaybackService.startOrUpdate(this, mediaState.title, true)
            }
        } else {
            MediaPlaybackService.stop(this)
        }
    }

    private fun applySettings(updated: VeloSettings) {
        val sourceChanged = updated.filterSource != appSettings.filterSource
        val enabledBgNow = updated.backgroundPlay && !appSettings.backgroundPlay

        appSettings = updated
        settingsStore.save(updated)
        webView?.syncLiveSettings(updated, adblockEngine.currentSnapshot.cosmeticCss)
        updatePipParams()
        syncBackgroundService()

        if (enabledBgNow && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (sourceChanged) {
            refreshFilterLists(updated.filterSource)
        }
    }

    private fun loadInitialFilters() {
        ioExecutor.execute {
            val streams = mutableListOf(assets.open("filters_builtin.txt"))
            val cache = filterCacheFile(appSettings.filterSource)
            if (cache.exists() && cache.length() > 0) {
                streams.add(cache.inputStream())
            }
            val snap = adblockEngine.loadFromStreams(streams)
            runOnUiThread {
                loadedRulesCount = snap.totalRuleCount
                webView?.syncLiveSettings(appSettings, snap.cosmeticCss)
            }
        }
    }

    private fun refreshFilterLists(source: FilterSource) {
        if (isRefreshingFilters) return
        isRefreshingFilters = true
        filterStatusMessage = "Downloading ${source.label} rules..."

        ioExecutor.execute {
            val result = adblockEngine.refreshFromNetwork(
                source = source,
                builtinStreamProvider = { assets.open("filters_builtin.txt") },
                cacheFile = filterCacheFile(source)
            )
            runOnUiThread {
                isRefreshingFilters = false
                result.onSuccess { snap ->
                    loadedRulesCount = snap.totalRuleCount
                    val updated = appSettings.copy(lastFilterUpdateMs = System.currentTimeMillis())
                    appSettings = updated
                    settingsStore.save(updated)
                    filterStatusMessage = "Updated ${source.label} (${snap.totalRuleCount} active rules)"
                    webView?.syncLiveSettings(updated, snap.cosmeticCss)
                }.onFailure { err ->
                    filterStatusMessage = "Update failed (using built-in rules): ${err.message}"
                }
            }
        }
    }

    private fun filterCacheFile(source: FilterSource): File {
        return File(filesDir, "filters_${source.name.lowercase()}.txt")
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (fullscreenView == null && !isInPip) {
            window.decorView.requestApplyInsets()
            webView?.post { webView?.resetViewportLayout() }
        }
    }

    private fun enterFullscreen(view: View, callback: WebChromeClient.CustomViewCallback) {
        fullscreenCallback?.onCustomViewHidden()
        fullscreenView = view
        fullscreenCallback = callback
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        setSystemBarsVisible(false)
    }

    private fun exitFullscreen() {
        val cb = fullscreenCallback
        fullscreenView = null
        fullscreenCallback = null
        cb?.onCustomViewHidden()
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        setSystemBarsVisible(true)
        window.decorView.requestApplyInsets()
        webView?.post { webView?.resetViewportLayout() }
        webView?.postDelayed({ webView?.resetViewportLayout() }, 150L)
    }

    private fun setSystemBarsVisible(visible: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (visible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun buildPipParams(): PictureInPictureParams {
        val toggleIntent = PendingIntent.getBroadcast(
            this,
            100,
            Intent(MediaPlaybackService.BROADCAST_CONTROL)
                .setPackage(packageName)
                .putExtra(MediaPlaybackService.EXTRA_CMD, MediaPlaybackService.CMD_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val iconRes = if (mediaState.isPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val toggleAction = RemoteAction(
            Icon.createWithResource(this, iconRes),
            getString(R.string.pip_action_toggle),
            getString(R.string.pip_action_toggle),
            toggleIntent
        )

        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .setActions(listOf(toggleAction))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(appSettings.autoPipOnLeave && mediaState.isPlaying)
        }
        return builder.build()
    }

    private fun updatePipParams() {
        if (packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
            runCatching { setPictureInPictureParams(buildPipParams()) }
        }
    }

    private fun enterPipMode() {
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
        showControlSheet = false
        webView?.setPipVisualMode(true)
        runCatching { enterPictureInPictureMode(buildPipParams()) }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    fullscreenView != null -> exitFullscreen()
                    showControlSheet -> showControlSheet = false
                    webView?.canGoBack() == true -> webView?.goBack()
                    else -> {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })
    }

    private fun registerMediaReceiver() {
        val filter = IntentFilter(MediaPlaybackService.BROADCAST_CONTROL)
        ContextCompat.registerReceiver(
            this,
            mediaControlReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private fun extractYoutubeUrlFromIntent(intent: Intent?): String? {
        val uri = intent?.data ?: return null
        val host = uri.host?.lowercase() ?: return null
        return if (host.contains("youtube.com") || host == "youtu.be") {
            uri.toString()
        } else {
            null
        }
    }
}

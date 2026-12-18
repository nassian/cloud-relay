package com.nassian.cloudrelay.ui.session

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Message
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.nassian.cloudrelay.R
import com.nassian.cloudrelay.data.ControllerRumble
import com.nassian.cloudrelay.data.DesktopBrowser
import com.nassian.cloudrelay.data.DisplaySource
import com.nassian.cloudrelay.data.GeForceAuthentication
import com.nassian.cloudrelay.data.PlayerPreferences
import com.nassian.cloudrelay.data.ProviderUiObserver
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.ProviderUiState
import com.nassian.cloudrelay.domain.ResolutionChoice
import com.nassian.cloudrelay.domain.XboxResolution
import com.nassian.cloudrelay.ui.HomeActivity
import com.nassian.cloudrelay.ui.SessionActivity.Companion.EXTRA_SERVICE
import com.nassian.cloudrelay.ui.SessionViewModel

/** Owns browser/platform resources for one activity instance, never a composition. */
class SessionController(
    private val activity: ComponentActivity,
    private val vm: SessionViewModel,
    savedInstanceState: Bundle?,
) : DefaultLifecycleObserver, DisplayManager.DisplayListener {
    private val service = CloudService.fromId(
        id = savedInstanceState?.getString(
            EXTRA_SERVICE,
        )
            ?: activity.intent.getStringExtra(
                EXTRA_SERVICE,
            ),
    ) ?: CloudService.BOOSTEROID
    private val preferences = PlayerPreferences(
        context = activity,
    )
    val controls = PlayerControlsController(
        preferences = preferences,
    )
    val stats = StreamStatsController(
        preferences = preferences,
        read = { consumer ->
            browser.stats(
                consumer = consumer,
            )
        },
    )
    var state by mutableStateOf(
        value = SessionUiState(
            service = service,
            refreshRateMatching = preferences.matchStreamRefreshRate,
            streamStats = preferences.showStreamStats,
            xboxResolution = preferences.xboxResolution,
        ),
    )
        private set
    val session get() = vm.state
    val web = WebView(
        activity,
    ).apply { id = R.id.player_web_view }
    var signIn by mutableStateOf<WebView?>(
        value = null,
    )
        private set
    var fullscreen by mutableStateOf<View?>(
        value = null,
    )
        private set
    private lateinit var browser: DesktopBrowser
    private lateinit var providerUi: ProviderUiObserver
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
    private var deviceVerification: android.net.Uri? = null
    private var deviceAuthentication: GeForceAuthentication.Binding? = null
    private var audioRequest: PermissionRequest? = null
    private val rumble = ControllerRumble(
        context = activity.applicationContext,
    )
    private var active = false
    private var streamRate = 0
    private var dialogRequest = 0
    private val displays = activity.getSystemService(
        DisplayManager::class.java,
    )
    private val microphone = activity.registerForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { allowed ->
        audioRequest?.let {
            if (allowed && service.owns(
                    url = it.origin.toString(),
                ) && service.owns(
                    url = web.url,
                )
            ) {
                it.grant(
                    arrayOf(
                        PermissionRequest.RESOURCE_AUDIO_CAPTURE,
                    ),
                )
            } else {
                it.deny()
            }
        }
        audioRequest = null
    }

    init {
        WebView.setWebContentsDebuggingEnabled(
            activity.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0,
        )
        activity.window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
        )
        activity.window.attributes = activity.window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        web.setBackgroundColor(
            0xFF0A0F11.toInt(),
        )
        immersive()
        browser = DesktopBrowser(
            web = web,
            onFrameRate = ::requestStreamRate,
            service = service,
        ) { request ->
            !active || rumble.receive(
                json = request,
            )
        }
        providerUi = ProviderUiObserver(
            web = web,
            service = service,
            onState = { value ->
                controls.providerChanged(
                    value = value,
                )
                if (value.menuVisible) dismissMenu()
            },
        )
        if (service == CloudService.GEFORCE_NOW) {
            deviceAuthentication = GeForceAuthentication.attach(
                web = web,
                onVerification = { url ->
                    if (deviceVerification != url) {
                        deviceVerification = url
                        if (active) {
                            openBrowserAuthorization(
                                url = url,
                            )
                        }
                    }
                },
                onStatus = { status ->
                    if (activity.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
                        android.util.Log.d(
                            "RelayAuth",
                            status,
                        )
                    }
                    if (status in setOf(
                            "approved",
                            "expired",
                            "denied",
                        )
                    ) {
                        deviceVerification = null
                    }
                    val message = when (status) {
                        "expired" -> "NVIDIA sign-in expired. Cancel and start sign-in again."
                        "denied" -> "NVIDIA sign-in was declined. Start sign-in again to retry."
                        "network_error" -> "NVIDIA sign-in could not connect. Check your connection."
                        "request_failed", "session_failed" -> "NVIDIA sign-in could not finish. Cancel and try again."
                        else -> null
                    }
                    if (active && message != null) {
                        showMessage(
                            message = message,
                        )
                    }
                },
                isForeground = { active },
            )
        }
        vm.select(
            choice = preferences.resolution,
        )
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest,
            ): WebResourceResponse? = if (service == CloudService.GEFORCE_NOW) {
                GeForceAuthentication.configurationResponse(
                    url = request.url,
                    userAgent = browser.authenticationUserAgent,
                )
            } else {
                null
            }
            override fun onPageStarted(
                view: WebView,
                url: String,
                favicon: android.graphics.Bitmap?,
            ) {
                deviceVerification = null
                audioRequest?.deny()
                audioRequest = null
                rumble.stop()
                controls.providerChanged(
                    value = ProviderUiState(),
                )
                dismissMenu()
                requestStreamRate(
                    rate = 0,
                )
                vm.sessionStarted()
            }
            override fun doUpdateVisitedHistory(
                view: WebView,
                url: String,
                isReload: Boolean,
            ) {
                selectBrowserProfile(
                    url = url,
                )
            }
            override fun onPageFinished(
                view: WebView,
                url: String,
            ) {
                providerUi.pageFinished()
                selectBrowserProfile(
                    url = url,
                )
                browser.reportStreamRate()
            }
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest,
            ): Boolean {
                if (!request.isForMainFrame) return false
                if (service == CloudService.GEFORCE_NOW && GeForceAuthentication.isBrowserAuthorization(
                        url = request.url,
                    )
                ) {
                    openBrowserAuthorization(
                        url = request.url,
                    )
                    return true
                }
                return request.url.scheme !in setOf(
                    "https",
                    "http",
                )
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(
                view: WebView,
                progress: Int,
            ) {
                state = state.copy(
                    loadingProgress = progress,
                )
            }
            override fun onCreateWindow(
                view: WebView,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message,
            ): Boolean = isUserGesture && openSignInWindow(
                result = resultMsg,
            )
            override fun onShowCustomView(
                view: View,
                callback: CustomViewCallback,
            ) {
                if (fullscreen != null) {
                    callback.onCustomViewHidden()
                    return
                }
                fullscreen = view
                fullscreenCallback = callback
                immersive()
                applyStreamRefreshRate()
                browser.reportStreamRate()
            }
            override fun onHideCustomView() = leaveFullscreen()
            override fun onPermissionRequest(
                request: PermissionRequest,
            ) {
                if (!service.owns(
                        url = request.origin.toString(),
                    ) ||
                    !service.owns(
                        url = web.url,
                    ) || PermissionRequest.RESOURCE_AUDIO_CAPTURE !in request.resources
                ) {
                    request.deny()
                    return
                }
                if (activity.checkSelfPermission(
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    request.grant(
                        arrayOf(
                            PermissionRequest.RESOURCE_AUDIO_CAPTURE,
                        ),
                    )
                } else if (audioRequest == null) {
                    audioRequest = request
                    microphone.launch(
                        input = Manifest.permission.RECORD_AUDIO,
                    )
                } else {
                    request.deny()
                }
            }
            override fun onPermissionRequestCanceled(
                request: PermissionRequest,
            ) {
                if (audioRequest == request) audioRequest = null
            }
        }
        updateDisplay(
            force = true,
        )
        if (savedInstanceState?.getBoolean(
                "desktopProfile",
            ) == true
        ) {
            vm.state.display?.let {
                browser.setDesktop(
                    enabled = true,
                    size = vm.state.choice.target(
                        display = it,
                    ),
                )
            }
        }
        if (savedInstanceState == null || web.restoreState(
                savedInstanceState,
            ) == null
        ) {
            web.loadUrl(
                service.home,
            )
        }
        activity.lifecycle.addObserver(
            observer = this,
        )
        activity.lifecycle.addObserver(
            observer = controls,
        )
        activity.lifecycle.addObserver(
            observer = stats,
        )
    }

    fun onAction(
        action: PlayerAction,
    ) {
        if (action != PlayerAction.CLEAR_MESSAGE) dialogRequest++
        if (action != PlayerAction.CLEAR_MESSAGE) controls.reveal()
        when (action) {
            PlayerAction.OPEN_CONTROLS -> state = state.copy(
                menuExpanded = true,
            )
            PlayerAction.DISMISS_CONTROLS -> state = state.copy(
                menuExpanded = false,
            )
            PlayerAction.OPEN_PROVIDER_MENU -> {
                dismissMenu()
                openSessionMenu()
            }
            PlayerAction.TEST_RUMBLE -> {
                dismissMenu()
                showMessage(
                    message = rumble.test(),
                )
            }
            PlayerAction.CHOOSE_RESOLUTION -> {
                dismissMenu()
                if (service == CloudService.XBOX_CLOUD_GAMING) {
                    chooseXboxResolution()
                } else if (vm.state.display != null) {
                    state = state.copy(
                        dialog = PlayerDialog.BOOSTEROID_RESOLUTION,
                    )
                }
            }
            PlayerAction.TOGGLE_REFRESH_RATE -> {
                val enabled = !preferences.matchStreamRefreshRate
                preferences.matchStreamRefreshRate = enabled
                state = state.copy(
                    refreshRateMatching = enabled,
                    menuExpanded = false,
                )
                applyStreamRefreshRate()
                if (enabled) browser.reportStreamRate()
            }
            PlayerAction.TOGGLE_STREAM_STATS -> state = state.copy(
                streamStats = stats.toggle(),
                menuExpanded = false,
            )
            PlayerAction.TOGGLE_CONTROLS_CORNER -> {
                dismissMenu()
                controls.place(
                    corner = controls.state.corner.opposite,
                )
            }
            PlayerAction.CHOOSE_SERVICE -> {
                dismissMenu()
                state = state.copy(
                    dialog = PlayerDialog.LEAVE_PLAYER,
                )
            }
            PlayerAction.DISMISS_DIALOG -> state = state.copy(
                dialog = null,
            )
            PlayerAction.SHOW_XBOX_DETAILS -> state = state.copy(
                dialog = PlayerDialog.XBOX_DETAILS,
            )
            PlayerAction.CONFIRM_LEAVE -> {
                activity.startActivity(
                    Intent(
                        activity,
                        HomeActivity::class.java,
                    )
                        .addFlags(
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
                        ),
                )
                activity.finish()
            }
            PlayerAction.CLEAR_MESSAGE -> state = state.copy(
                message = null,
            )
        }
        controls.menuChanged(
            open = state.menuExpanded || state.dialog != null,
        )
    }

    private fun dismissMenu() {
        state = state.copy(
            menuExpanded = false,
        )
        controls.menuChanged(
            open = state.dialog != null,
        )
    }
    private fun showMessage(
        message: String,
    ) {
        state = state.copy(
            message = message,
        )
    }

    private fun chooseXboxResolution() {
        if (!browser.supportsEarlyScript) {
            state = state.copy(
                dialog = PlayerDialog.WEBVIEW_UPDATE,
            )
            return
        }
        val request = ++dialogRequest
        browser.xboxStatus { status ->
            if (activity.isFinishing || activity.isDestroyed || request != dialogRequest) return@xboxStatus
            state = state.copy(
                dialog = PlayerDialog.XBOX_RESOLUTION,
                received = status?.optString(
                    "received",
                ).orEmpty().ifEmpty { "No active video" },
                activeXboxResolution = XboxResolution.entries.firstOrNull {
                    it.id == status?.optString(
                        "active",
                    )
                },
            )
            controls.menuChanged(
                open = true,
            )
        }
    }

    fun selectResolution(
        choice: ResolutionChoice,
    ) {
        val size = vm.state.display ?: return
        preferences.resolution = choice
        vm.select(
            choice = choice,
        )
        browser.configureDisplay(
            size = choice.target(
                display = size,
            ),
        )
        state = state.copy(
            dialog = null,
        )
        controls.menuChanged(
            open = false,
        )
    }

    fun selectXboxResolution(
        choice: XboxResolution,
    ) {
        preferences.xboxResolution = choice
        browser.setXboxResolution(
            resolution = choice,
        )
        state = state.copy(
            xboxResolution = choice,
            dialog = null,
        )
        controls.menuChanged(
            open = false,
        )
        showMessage(
            message = choice.title + " selected. Start a new Xbox stream to apply.",
        )
    }

    fun onBack() {
        val popup = signIn
        when {
            popup != null -> if (popup.canGoBack()) popup.goBack() else closeSignInWindow()
            state.dialog != null -> onAction(
                action = PlayerAction.DISMISS_DIALOG,
            )
            state.menuExpanded -> dismissMenu()
            controls.state.providerMenuVisible -> providerUi.closeMenu()
            fullscreen != null -> openSessionMenu()
            else -> onAction(
                action = PlayerAction.OPEN_CONTROLS,
            )
        }
    }

    fun dispatchKeyEvent(
        event: KeyEvent,
    ): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_BUTTON_MODE || service == CloudService.XBOX_CLOUD_GAMING) return false
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) openSessionMenu()
        return true
    }

    // Authentication uses the unmodified system WebView. Enable the desktop profile
    // only after the service reaches its signed-in library.
    private fun selectBrowserProfile(
        url: String,
    ) {
        if (service != CloudService.BOOSTEROID || !service.owns(
                url = url,
            )
        ) {
            return
        }
        val path = android.net.Uri.parse(
            url,
        ).path.orEmpty()
        val enabled = when {
            path.startsWith(
                prefix = "/auth/",
            ) -> false
            path.trimEnd(
                '/',
            ) == "/dashboard" -> true
            else -> return
        }
        if (browser.desktop == enabled) return
        web.post {
            if (activity.isDestroyed || web.url != url || browser.desktop == enabled) return@post
            val size = vm.state.display ?: return@post
            browser.setDesktop(
                enabled = enabled,
                size = vm.state.choice.target(
                    display = size,
                ),
            )
            web.loadUrl(
                url,
            )
        }
    }

    private fun openSessionMenu() {
        if (fullscreen != null && service == CloudService.BOOSTEROID) {
            web.evaluateJavascript(
                "document.fullscreenElement ? document.exitFullscreen().catch(() => {}) : null",
                null,
            )
        }
        browser.openOverlay()
    }

    private fun openSignInWindow(
        result: Message,
    ): Boolean {
        if (signIn != null) return false
        val transport = result.obj as? WebView.WebViewTransport ?: return false
        val popup = WebView(
            activity,
        ).apply {
            setBackgroundColor(
                0xFF0A0F11.toInt(),
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.userAgentString = browser.authenticationUserAgent
            if (service != CloudService.BOOSTEROID && WebViewFeature.isFeatureSupported(
                    WebViewFeature.USER_AGENT_METADATA,
                )
            ) {
                WebSettingsCompat.setUserAgentMetadata(
                    settings,
                    WebSettingsCompat.getUserAgentMetadata(
                        web.settings,
                    ),
                )
            }
            CookieManager.getInstance().setAcceptThirdPartyCookies(
                this,
                true,
            )
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean {
                    if (!request.isForMainFrame) return false
                    if (service == CloudService.GEFORCE_NOW && GeForceAuthentication.isBrowserAuthorization(
                            url = request.url,
                        )
                    ) {
                        openBrowserAuthorization(
                            url = request.url,
                        )
                        closeSignInWindow()
                        return true
                    }
                    return request.url.scheme !in setOf(
                        "https",
                        "http",
                    )
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onCloseWindow(
                    window: WebView,
                ) { if (window == signIn) closeSignInWindow() }
                override fun onPermissionRequest(
                    request: PermissionRequest,
                ) { request.deny() }
            }
        }
        signIn = popup
        transport.webView = popup
        result.sendToTarget()
        return true
    }

    fun closeSignInWindow() {
        val popup = signIn ?: return
        signIn = null
        (popup.parent as? ViewGroup)?.removeView(
            popup,
        )
        popup.stopLoading()
        popup.destroy()
        web.requestFocus()
        immersive()
    }

    private fun openBrowserAuthorization(
        url: android.net.Uri,
    ) {
        val intent = GeForceAuthentication.browserIntent(
            context = activity,
            url = url,
        )
        try {
            activity.startActivity(
                intent,
            )
        } catch (
            _: android.content.ActivityNotFoundException,
        ) {
            try {
                activity.startActivity(
                    intent.setPackage(
                        null,
                    ),
                )
            } catch (
                _: android.content.ActivityNotFoundException,
            ) {
                showMessage(
                    message = "A browser is needed to complete NVIDIA sign-in",
                )
            }
        }
    }

    private fun updateDisplay(
        force: Boolean = false,
    ) {
        val size = activity.display?.let(
            block = DisplaySource::size,
        ) ?: return
        if (!force && size == vm.state.display) return
        vm.displayChanged(
            size = size,
        )
        browser.configureDisplay(
            size = vm.state.choice.target(
                display = size,
            ),
        )
    }
    private fun requestStreamRate(
        rate: Int,
    ) {
        streamRate = rate
        applyStreamRefreshRate()
    }
    private fun applyStreamRefreshRate() {
        val rate = if (active && preferences.matchStreamRefreshRate) streamRate.toFloat() else 0f
        activity.window.attributes = activity.window.attributes.apply {
            preferredDisplayModeId = 0
            preferredRefreshRate = rate
        }
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            web.requestedFrameRate = rate
            fullscreen?.requestedFrameRate = rate
        }
    }

    private fun immersive() {
        activity.window.setDecorFitsSystemWindows(
            false,
        )
        activity.window.insetsController?.apply {
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(
                WindowInsets.Type.systemBars(),
            )
        }
    }
    private fun leaveFullscreen() {
        fullscreen?.let {
            (it.parent as? ViewGroup)?.removeView(
                it,
            )
        }
        fullscreen = null
        val callback = fullscreenCallback
        fullscreenCallback = null
        callback?.onCustomViewHidden()
        web.requestFocus()
        immersive()
        applyStreamRefreshRate()
        browser.reportStreamRate()
    }

    override fun onDisplayAdded(
        id: Int,
    ) = Unit
    override fun onDisplayRemoved(
        id: Int,
    ) = Unit
    override fun onDisplayChanged(
        id: Int,
    ) { if (id == activity.display?.displayId) updateDisplay() }
    fun onConfigurationChanged() = updateDisplay()

    private val resumePlayer = Runnable {
        if (active && !activity.isDestroyed && activity.window.decorView.hasWindowFocus() && signIn == null) {
            (fullscreen ?: web).requestFocus()
            browser.resumePlayer {
                showMessage(
                    message = "Reconnecting Xbox stream…",
                )
            }
        }
    }

    fun onWindowFocusChanged(
        hasFocus: Boolean,
    ) {
        web.removeCallbacks(
            resumePlayer,
        )
        if (hasFocus && active) {
            immersive()
            web.post(
                resumePlayer,
            )
        }
    }

    override fun onResume(
        owner: LifecycleOwner,
    ) {
        active = true
        displays.registerDisplayListener(
            this,
            null,
        )
        updateDisplay()
        web.onResume()
        web.removeCallbacks(
            resumePlayer,
        )
        web.post(
            resumePlayer,
        )
        deviceAuthentication?.resume()
        signIn?.onResume()
        applyStreamRefreshRate()
        browser.reportStreamRate()
    }

    override fun onPause(
        owner: LifecycleOwner,
    ) {
        dialogRequest++
        active = false
        web.removeCallbacks(
            resumePlayer,
        )
        browser.pausePlayer()
        applyStreamRefreshRate()
        rumble.stop()
        displays.unregisterDisplayListener(
            this,
        )
        web.onPause()
        signIn?.onPause()
    }

    fun saveState(
        out: Bundle,
    ) {
        out.putString(
            EXTRA_SERVICE,
            service.name,
        )
        out.putBoolean(
            "desktopProfile",
            browser.desktop,
        )
        web.saveState(
            out,
        )
    }

    override fun onDestroy(
        owner: LifecycleOwner,
    ) {
        dialogRequest++
        active = false
        audioRequest?.deny()
        audioRequest = null
        rumble.stop()
        displays.unregisterDisplayListener(
            this,
        )
        deviceAuthentication?.close()
        closeSignInWindow()
        web.removeCallbacks(
            resumePlayer,
        )
        web.stopLoading()
        browser.close()
        providerUi.close()
        fullscreen?.let {
            (it.parent as? ViewGroup)?.removeView(
                it,
            )
        }
        fullscreen = null
        val callback = fullscreenCallback
        fullscreenCallback = null
        callback?.onCustomViewHidden()
        (web.parent as? ViewGroup)?.removeView(
            web,
        )
        web.destroy()
    }
}

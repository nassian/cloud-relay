package com.nassian.cloudrelay.data

import android.os.SystemClock
import android.view.KeyEvent
import android.webkit.CookieManager
import android.webkit.WebView
import androidx.webkit.ScriptHandler
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.Pixels
import com.nassian.cloudrelay.domain.StreamSample
import com.nassian.cloudrelay.domain.StreamStats
import com.nassian.cloudrelay.domain.XboxResolution

class DesktopBrowser(
    private val web: WebView,
    onFrameRate: (Int) -> Unit = {},
    val service: CloudService = CloudService.BOOSTEROID,
    private val onRumble: (org.json.JSONObject) -> Boolean = { false },
) {
    companion object {
        const val HOME = "https://cloud.boosteroid.com/"
        fun provider(
            url: String?,
        ): Boolean {
            return CloudService.BOOSTEROID.owns(
                url = url,
            )
        }
    }

    private val xboxResumeSource = web.context.assets.open(
        "xbox-resume.js",
    ).bufferedReader().use { it.readText() }
    private val xboxSource = web.context.assets.open(
        "xbox.js",
    ).bufferedReader().use { it.readText() }
    private var xboxResolution = PlayerPreferences(
        context = web.context,
    ).xboxResolution
    private val source = web.context.assets.open(
        "desktop.js",
    ).bufferedReader().use { it.readText() }
    private val rumbleSource = web.context.assets.open(
        "rumble.js",
    ).bufferedReader().use { it.readText() }
    private val gamepadRumbleSource = web.context.assets.open(
        "gamepad-rumble.js",
    ).bufferedReader().use { it.readText() }
    private val streamVideoSource = web.context.assets.open(
        "stream-video.js",
    ).bufferedReader().use { it.readText() }
    private val videoPresentSource = web.context.assets.open(
        "video-present.js",
    ).bufferedReader().use { it.readText() }
    private val streamStatsSource = web.context.assets.open(
        "stream-stats.js",
    ).bufferedReader().use { it.readText() }
    private val geforceSource = web.context.assets.open(
        "geforce.js",
    ).bufferedReader().use { it.readText() }
    private val geforceAuthSource = web.context.assets.open(
        "geforce-auth.js",
    ).bufferedReader().use { it.readText() }
    private var script: ScriptHandler? = null
    val supportsEarlyScript = WebViewFeature.isFeatureSupported(
        WebViewFeature.DOCUMENT_START_SCRIPT,
    )
    private var escapeDown = 0L
    private var reconnectAfterPause = false
    private var resumeCheck: Runnable? = null
    private val release = Runnable {
        if (escapeDown != 0L) {
            web.dispatchKeyEvent(
                KeyEvent(
                    escapeDown,
                    SystemClock.uptimeMillis(),
                    KeyEvent.ACTION_UP,
                    KeyEvent.KEYCODE_ESCAPE,
                    0,
                ),
            )
            escapeDown = 0L
        }
    }

    init {
        if (WebViewFeature.isFeatureSupported(
                WebViewFeature.WEB_MESSAGE_LISTENER,
            )
        ) {
            val origins = when (service) {
                CloudService.BOOSTEROID -> setOf(
                    element = "https://cloud.boosteroid.com",
                )
                CloudService.GEFORCE_NOW -> setOf(
                    "https://geforcenow.com",
                    "https://*.geforcenow.com",
                )
                CloudService.XBOX_CLOUD_GAMING -> setOf(
                    "https://xbox.com",
                    "https://*.xbox.com",
                )
            }
            WebViewCompat.addWebMessageListener(
                web,
                "relayRumble",
                origins,
            ) {
                    _, message, _, mainFrame, reply ->
                val allowed = if (service == CloudService.BOOSTEROID) {
                    desktop && service.isBoosteroidStream(
                        url = web.url,
                    )
                } else {
                    service.owns(
                        url = web.url,
                    )
                }
                if (!mainFrame || !allowed) return@addWebMessageListener
                val value = message.data?.takeIf { it.length <= 2048 } ?: return@addWebMessageListener
                val request = runCatching {
                    org.json.JSONObject(
                        value,
                    )
                }.getOrNull() ?: return@addWebMessageListener
                val response = org.json.JSONObject().put(
                    "index",
                    request.optInt(
                        "index",
                    ),
                )
                    .put(
                        "serial",
                        request.optLong(
                            "serial",
                        ),
                    ).put(
                        "handled",
                        onRumble(
                            request,
                        ),
                    )
                reply.postMessage(
                    response.toString(),
                )
            }
            WebViewCompat.addWebMessageListener(
                web,
                "relayRefresh",
                origins,
            ) {
                    _, message, _, mainFrame, _ ->
                val allowed = if (service == CloudService.BOOSTEROID) {
                    desktop && service.isBoosteroidStream(
                        url = web.url,
                    )
                } else {
                    service.owns(
                        url = web.url,
                    )
                }
                if (mainFrame && allowed) {
                    val rates = if (service == CloudService.BOOSTEROID) {
                        setOf(
                            60,
                            120,
                        )
                    } else {
                        setOf(
                            0,
                            30,
                            60,
                            120,
                        )
                    }
                    message.data?.toIntOrNull()?.takeIf { it in rates }?.let(
                        block = onFrameRate,
                    )
                }
            }
        }
        with(
            receiver = web.settings,
        ) {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            // Keep the native mobile layout for Xbox and NVIDIA; Boosteroid needs the wide viewport.
            useWideViewPort = service == CloudService.BOOSTEROID
            loadWithOverviewMode = service == CloudService.BOOSTEROID
            // Launch completes after navigation and signaling, outside the Play button's gesture.
            if (service != CloudService.GEFORCE_NOW) mediaPlaybackRequiresUserGesture = false
            setSupportMultipleWindows(
                true,
            )
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(
            web,
            true,
        )
    }

    var desktop = false
        private set
    private val defaultAgent = web.settings.userAgentString
    val authenticationUserAgent: String
        get() = if (service == CloudService.XBOX_CLOUD_GAMING) web.settings.userAgentString else defaultAgent

    private val defaultMetadata = if (WebViewFeature.isFeatureSupported(
            WebViewFeature.USER_AGENT_METADATA,
        )
    ) {
        WebSettingsCompat.getUserAgentMetadata(
            web.settings,
        )
    } else {
        null
    }

    init {
        when (service) {
            CloudService.GEFORCE_NOW -> installPlayerScript(
                providerSource = geforceSource + "\n" + geforceAuthSource,
                origins = setOf(
                    "https://geforcenow.com",
                    "https://*.geforcenow.com",
                ),
            )
            CloudService.XBOX_CLOUD_GAMING -> {
                // Identify the actual Android Chrome engine without WebView's app marker.
                // Keep Android client hints and capabilities, including touch controls.
                web.settings.userAgentString = defaultAgent.replace(
                    oldValue = "; wv",
                    newValue = "",
                ).replace(
                    oldValue = "Version/4.0 ",
                    newValue = "",
                )
                if (defaultMetadata != null) {
                    WebSettingsCompat.setUserAgentMetadata(
                        web.settings,
                        defaultMetadata,
                    )
                }
                installXboxScript()
            }
            CloudService.BOOSTEROID -> Unit
        }
    }

    private fun installXboxScript() {
        installPlayerScript(
            providerSource = xboxSource.replace(
                oldValue = "__RESOLUTION__",
                newValue = xboxResolution.id,
            ) + "\n" + xboxResumeSource,
            origins = setOf(
                "https://xbox.com",
                "https://*.xbox.com",
            ),
        )
    }

    fun pausePlayer() {
        if (service != CloudService.XBOX_CLOUD_GAMING) return
        reconnectAfterPause = true
        resumeCheck?.let(
            block = web::removeCallbacks,
        )
        resumeCheck = null
    }

    fun resumePlayer(
        onReconnect: () -> Unit = {},
    ) {
        if (service != CloudService.XBOX_CLOUD_GAMING || !service.owns(
                url = web.url,
            )
        ) {
            return
        }
        web.evaluateJavascript(
            "window.relayResumeXbox?.()",
            null,
        )
        web.postInvalidateOnAnimation()
        if (!reconnectAfterPause || resumeCheck != null) return
        val resumedUrl = web.url
        var checks = 0
        val check = object : Runnable {
            override fun run() {
                if (resumeCheck !== this || web.url != resumedUrl) return
                web.evaluateJavascript(
                    "window.relayXboxCanReconnect?.() === true",
                ) { disconnected ->
                    if (resumeCheck !== this || web.url != resumedUrl) return@evaluateJavascript
                    if (disconnected == "true" && reconnectAfterPause) {
                        // The SDK has already closed the connection and removed the video.
                        // Reopen the same stream once; never reload an active peer connection.
                        reconnectAfterPause = false
                        resumeCheck = null
                        onReconnect()
                        web.reload()
                    } else if (++checks < 3) {
                        web.postDelayed(
                            this,
                            1500,
                        )
                    } else {
                        reconnectAfterPause = false
                        resumeCheck = null
                    }
                }
            }
        }
        resumeCheck = check
        web.postDelayed(
            check,
            750,
        )
    }

    fun setXboxResolution(
        resolution: XboxResolution,
    ) {
        if (service != CloudService.XBOX_CLOUD_GAMING) return
        xboxResolution = resolution
        script?.remove()
        installXboxScript()
        // The script latches each session's profile. An existing game keeps its profile.
        if (service.owns(
                url = web.url,
            )
        ) {
            web.evaluateJavascript(
                "window.relaySetXboxResolution?.(" + org.json.JSONObject.quote(
                    resolution.id,
                ) + ")",
                null,
            )
        }
    }

    fun xboxStatus(
        consumer: (org.json.JSONObject?) -> Unit,
    ) {
        if (service != CloudService.XBOX_CLOUD_GAMING || !service.owns(
                url = web.url,
            )
        ) {
            consumer(
                null,
            )
            return
        }
        web.evaluateJavascript(
            "JSON.stringify(window.relayXboxResolutionStatus?.() ?? null)",
        ) { encoded ->
            consumer(
                runCatching {
                    val value = org.json.JSONTokener(
                        encoded,
                    ).nextValue() as? String ?: return@runCatching null
                    org.json.JSONObject(
                        value,
                    )
                }.getOrNull(),
            )
        }
    }

    fun setDesktop(
        enabled: Boolean,
        size: Pixels,
    ) {
        if (service != CloudService.BOOSTEROID) return
        if (enabled == desktop) return
        desktop = enabled
        if (!enabled) {
            script?.remove()
            script = null
            web.settings.userAgentString = defaultAgent
            if (defaultMetadata != null) {
                WebSettingsCompat.setUserAgentMetadata(
                    web.settings,
                    defaultMetadata,
                )
            }
            return
        }
        configureDisplay(
            size = size,
        )
        with(
            receiver = web.settings,
        ) {
            val version = Regex(
                pattern = "Chrome/[0-9.]+",
            ).find(
                input = userAgentString,
            )?.value ?: "Chrome/120.0.0.0"
            userAgentString = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) $version Safari/537.36"
            if (WebViewFeature.isFeatureSupported(
                    WebViewFeature.USER_AGENT_METADATA,
                )
            ) {
                val metadata = UserAgentMetadata.Builder().setPlatform(
                    "Linux",
                ).setMobile(
                    false,
                )
                    .setModel(
                        "",
                    ).setArchitecture(
                        "x86",
                    ).setBitness(
                        64,
                    ).build()
                WebSettingsCompat.setUserAgentMetadata(
                    this,
                    metadata,
                )
            }
        }
    }

    fun configureDisplay(
        size: Pixels,
    ) {
        if (service != CloudService.BOOSTEROID) return
        script?.remove()
        if (!desktop || !supportsEarlyScript) return
        val js = source.replace(
            oldValue = "__WIDTH__",
            newValue = size.width.toString(),
        ).replace(
            oldValue = "__HEIGHT__",
            newValue = size.height.toString(),
        )
        script = WebViewCompat.addDocumentStartJavaScript(
            web,
            js + "\n" + rumbleSource + "\n" + videoPresentSource + "\n" + streamStatsSource,
            setOf(
                "https://boosteroid.com",
                "https://*.boosteroid.com",
            ),
        )
        if (provider(
                url = web.url,
            )
        ) {
            web.evaluateJavascript(
                "window.relayDisplay?.(" + size.width + "," + size.height + ")",
                null,
            )
        }
    }

    private fun installPlayerScript(
        providerSource: String,
        origins: Set<String>,
    ) {
        if (!supportsEarlyScript) return
        script = WebViewCompat.addDocumentStartJavaScript(
            web,
            gamepadRumbleSource + "\n" + streamVideoSource + "\n" + videoPresentSource + "\n" +
                streamStatsSource + "\n" + providerSource,
            origins,
        )
    }

    fun openOverlay() {
        web.requestFocus()
        if (!service.owns(
                url = web.url,
            )
        ) {
            return
        }
        if (service == CloudService.GEFORCE_NOW) {
            web.evaluateJavascript(
                "window.relayOpenMenu?.() === true",
            ) { opened ->
                if (opened != "true") {
                    val now = SystemClock.uptimeMillis()
                    web.dispatchKeyEvent(
                        KeyEvent(
                            now,
                            now,
                            KeyEvent.ACTION_DOWN,
                            KeyEvent.KEYCODE_G,
                            0,
                            KeyEvent.META_CTRL_ON,
                        ),
                    )
                    web.dispatchKeyEvent(
                        KeyEvent(
                            now,
                            SystemClock.uptimeMillis(),
                            KeyEvent.ACTION_UP,
                            KeyEvent.KEYCODE_G,
                            0,
                            KeyEvent.META_CTRL_ON,
                        ),
                    )
                }
            }
            return
        }
        web.evaluateJavascript(
            "window.relayOpenMenu?.() === true",
        ) { opened ->
            if (opened != "true") holdEscape()
        }
    }

    private fun holdEscape() {
        if (escapeDown != 0L) return
        escapeDown = SystemClock.uptimeMillis()
        web.dispatchKeyEvent(
            KeyEvent(
                escapeDown,
                escapeDown,
                KeyEvent.ACTION_DOWN,
                KeyEvent.KEYCODE_ESCAPE,
                0,
            ),
        )
        web.postDelayed(
            release,
            1100,
        )
    }

    fun sample(
        consumer: (StreamSample?) -> Unit,
    ) {
        if (!service.owns(
                url = web.url,
            ) || (service == CloudService.BOOSTEROID && !desktop)
        ) {
            consumer(
                null,
            )
            return
        }
        web.evaluateJavascript(
            "window.relayRead?.() ?? null",
        ) {
            consumer(
                StreamSamples.parse(
                    json = it,
                ),
            )
        }
    }

    fun stats(
        consumer: (StreamStats?) -> Unit,
    ) {
        if (!service.owns(
                url = web.url,
            ) || (service == CloudService.BOOSTEROID && !desktop)
        ) {
            consumer(
                null,
            )
            return
        }
        web.evaluateJavascript(
            "window.relayStats?.() ?? null",
        ) {
            consumer(
                StreamStatsParser.parse(
                    json = it,
                ),
            )
        }
    }

    fun reportStreamRate() {
        if (service == CloudService.BOOSTEROID && (
                !desktop || !service.isBoosteroidStream(
                    url = web.url,
                )
                )
        ) {
            return
        }
        if (!service.owns(
                url = web.url,
            )
        ) {
            return
        }
        web.evaluateJavascript(
            "window.relayReportRefresh?.()",
            null,
        )
    }

    fun close() {
        resumeCheck?.let(
            block = web::removeCallbacks,
        )
        resumeCheck = null
        reconnectAfterPause = false
        web.removeCallbacks(
            release,
        )
        release.run()
        script?.remove()
    }
}

package com.nassian.cloudrelay.data

import android.view.KeyEvent
import android.webkit.WebView
import androidx.webkit.ScriptHandler
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.ProviderUiState
import org.json.JSONObject

/** Origin-restricted, main-frame-only reporting of playback and provider menus. */
class ProviderUiObserver(
    private val web: WebView,
    private val service: CloudService,
    onState: (ProviderUiState) -> Unit,
) {
    private val supported = WebViewFeature.isFeatureSupported(
        WebViewFeature.WEB_MESSAGE_LISTENER,
    )
    private val source = web.context.assets.open(
        "provider-ui.js",
    ).bufferedReader().use { it.readText() }.replace(
        oldValue = "__SERVICE__",
        newValue = service.name,
    )
    private var script: ScriptHandler? = null
    private var playing = false
    private var closed = false

    init {
        if (supported) {
            val domain = when (service) {
                CloudService.BOOSTEROID -> "boosteroid.com"
                CloudService.GEFORCE_NOW -> "geforcenow.com"
                CloudService.XBOX_CLOUD_GAMING -> "xbox.com"
            }
            val origins = setOf(
                "https://$domain",
                "https://*.$domain",
            )
            WebViewCompat.addWebMessageListener(
                web,
                "relayPlayerUi",
                origins,
            ) {
                    _, message, origin, mainFrame, _ ->
                if (closed) return@addWebMessageListener
                if (!mainFrame || !service.owns(
                        url = origin.toString(),
                    ) || !service.owns(
                        url = web.url,
                    )
                ) {
                    return@addWebMessageListener
                }
                val data = message.data?.takeIf { it.length <= 128 } ?: return@addWebMessageListener
                val json = runCatching { JSONObject(data) }.getOrNull() ?: return@addWebMessageListener
                val playing = json.opt(
                    "playing",
                ) as? Boolean ?: return@addWebMessageListener
                val menuVisible = json.opt(
                    "menuVisible",
                ) as? Boolean ?: return@addWebMessageListener
                onState(
                    ProviderUiState(
                        playing = playing,
                        menuVisible = menuVisible,
                    ),
                )
                this.playing = playing
            }
            if (WebViewFeature.isFeatureSupported(
                    WebViewFeature.DOCUMENT_START_SCRIPT,
                )
            ) {
                script = WebViewCompat.addDocumentStartJavaScript(
                    web,
                    source,
                    origins,
                )
            }
        }
    }

    fun pageFinished() {
        if (closed) return
        if (supported && service.owns(
                url = web.url,
            )
        ) {
            web.evaluateJavascript(
                source,
                null,
            )
        }
    }

    fun closeMenu() {
        if (closed) return
        if (!service.owns(
                url = web.url,
            )
        ) {
            return
        }
        web.evaluateJavascript(
            "window.relayPlayerSettingsPage?.() === true",
        ) { settingsPage ->
            if (closed) return@evaluateJavascript
            val librarySettings = !playing && settingsPage == "true"
            if (librarySettings && web.canGoBack()) {
                web.goBack()
            } else {
                pressEscape()
            }
        }
    }

    private fun pressEscape() {
        web.requestFocus()
        for (action in intArrayOf(
            KeyEvent.ACTION_DOWN,
            KeyEvent.ACTION_UP,
        )) {
            web.dispatchKeyEvent(
                KeyEvent(
                    action,
                    KeyEvent.KEYCODE_ESCAPE,
                ),
            )
        }
    }

    fun close() {
        closed = true
        script?.remove()
        // WebView.destroy releases the bridge. Keep its registration valid until then
        // so outstanding document messages cannot race registration teardown.
    }
}

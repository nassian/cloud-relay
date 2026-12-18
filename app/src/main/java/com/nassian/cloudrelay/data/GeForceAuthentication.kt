package com.nassian.cloudrelay.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Use NVIDIA's existing device authorization flow; credentials stay in a real browser. */
object GeForceAuthentication {
    fun isConfiguration(
        url: Uri,
    ) = url.scheme == "https" && url.host == "play.geforcenow.com" &&
        url.path == "/mall/shared/assets/config/config.json"

    fun isBrowserAuthorization(
        url: Uri,
    ): Boolean {
        if (url.scheme != "https" || url.userInfo != null || url.port !in setOf(
                -1,
                443,
            )
        ) {
            return false
        }
        val host = url.host.orEmpty().lowercase()
        return (
            host == "gfn.link" && url.path.orEmpty().trimEnd(
                '/',
            ) == "/login"
            ) ||
            host == "nvidia.com" || host.endsWith(
                suffix = ".nvidia.com",
            )
    }

    fun browserIntent(
        context: Context,
        url: Uri,
    ): Intent {
        val intent = Intent(
            Intent.ACTION_VIEW,
            url,
        ).addCategory(
            Intent.CATEGORY_BROWSABLE,
        )
        val browser = context.packageManager.resolveActivity(
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse(
                    "https://example.com/",
                ),
            )
                .addCategory(
                    Intent.CATEGORY_BROWSABLE,
                ),
            PackageManager.MATCH_DEFAULT_ONLY,
        )
        // Resolve a generic web page so an installed NVIDIA app cannot capture
        // the login link instead of the user's chosen browser.
        browser?.activityInfo?.packageName?.takeUnless { it == "android" }?.let(
            block = intent::setPackage,
        )
        return intent
    }

    data class TokenResponse(
        val status: Int,
        val body: String,
    )
    interface Binding : AutoCloseable { fun resume() }

    /** Only the OAuth device grant is accepted. No arbitrary URL, headers, or cookies. */
    fun deviceTokenBody(
        value: String,
    ): String? = runCatching {
        if (value.length > 8192) return null
        val entries = value.split(
            '&',
        ).map { part ->
            val pair = part.split(
                '=',
                limit = 2,
            )
            if (pair.size != 2) return null
            URLDecoder.decode(
                pair[0],
                "UTF-8",
            ) to URLDecoder.decode(
                pair[1],
                "UTF-8",
            )
        }
        if (entries.size != 3 || entries.map {
                it.first
            }.toSet() != setOf(
                "grant_type",
                "client_id",
                "device_code",
            )
        ) {
            return null
        }
        val fields = entries.toMap()
        val clientId = fields.getValue(
            key = "client_id",
        )
        val deviceCode = fields.getValue(
            key = "device_code",
        )
        if (fields["grant_type"] != "urn:ietf:params:oauth:grant-type:device_code" ||
            clientId.isBlank() || clientId.length > 256 ||
            deviceCode.isBlank() || deviceCode.length > 4096
        ) {
            return null
        }
        entries.joinToString(
            separator = "&",
        ) { (key, content) ->
            URLEncoder.encode(
                key,
                "UTF-8",
            ) + "=" + URLEncoder.encode(
                content,
                "UTF-8",
            )
        }
    }.getOrNull()

    fun requestDeviceToken(
        body: String,
    ): TokenResponse {
        val encoded = deviceTokenBody(
            value = body,
        ) ?: return TokenResponse(
            status = 400,
            body = """{"error":"invalid_request"}""",
        )
        val connection = URL(
            "https://login.nvidia.com/token",
        ).openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10000
            connection.readTimeout = 15000
            connection.instanceFollowRedirects = false
            connection.doOutput = true
            connection.setRequestProperty(
                "Content-Type",
                "application/x-www-form-urlencoded; charset=utf-8",
            )
            connection.setRequestProperty(
                "Accept",
                "application/json",
            )
            connection.outputStream.use {
                it.write(
                    encoded.toByteArray(
                        charset = Charsets.UTF_8,
                    ),
                )
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val result = stream?.bufferedReader(
                charset = Charsets.UTF_8,
            )?.use { reader ->
                val chars = CharArray(
                    size = 65537,
                )
                var size = 0
                while (size < chars.size) {
                    val read = reader.read(
                        chars,
                        size,
                        chars.size - size,
                    )
                    if (read < 0) break
                    size += read
                }
                if (size > 65536) {
                    throw java.io.IOException(
                        "Oversized device response",
                    )
                }
                String(
                    chars = chars,
                    offset = 0,
                    length = size,
                )
            }.orEmpty()
            TokenResponse(
                status = status,
                body = result,
            )
        } finally { connection.disconnect() }
    }

    fun attach(
        web: WebView,
        onVerification: (Uri) -> Unit,
        onStatus: (String) -> Unit,
        isForeground: () -> Boolean = { true },
        tokenRequest: (String) -> TokenResponse = ::requestDeviceToken,
    ): Binding {
        if (!WebViewFeature.isFeatureSupported(
                WebViewFeature.WEB_MESSAGE_LISTENER,
            )
        ) {
            return object : Binding {
                override fun resume() = Unit
                override fun close() = Unit
            }
        }
        val closed = AtomicBoolean(
            false,
        )
        val ui = android.os.Handler(
            android.os.Looper.getMainLooper(),
        )
        val network = Executors.newSingleThreadExecutor()
        val pending = mutableMapOf<Int, AtomicBoolean>()
        val waiting = ArrayDeque<() -> Unit>()
        val debug = web.context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
        WebViewCompat.addWebMessageListener(
            web,
            "relayGeForceAuth",
            setOf(
                element = "https://play.geforcenow.com",
            ),
        ) {
                _, message, origin, mainFrame, reply ->
            if (closed.get() || !mainFrame || origin.toString().trimEnd(
                    '/',
                ) != "https://play.geforcenow.com"
            ) {
                return@addWebMessageListener
            }
            val value = message.data?.takeIf { it.length <= 16384 } ?: return@addWebMessageListener
            val event = runCatching {
                JSONObject(
                    value,
                )
            }.getOrNull() ?: return@addWebMessageListener
            when (
                event.optString(
                    "kind",
                )
            ) {
                "device_token" -> {
                    val id = event.optInt(
                        "id",
                        -1,
                    )
                    if (id < 1 || id in pending || pending.size >= 2) return@addWebMessageListener
                    val body = deviceTokenBody(
                        value = event.optString(
                            "body",
                        ),
                    ) ?: return@addWebMessageListener
                    val cancelled = AtomicBoolean(
                        false,
                    )
                    pending[id] = cancelled
                    val start = {
                        if (!closed.get() && !cancelled.get()) {
                            network.execute {
                                val result = runCatching {
                                    tokenRequest(
                                        body,
                                    )
                                }.getOrElse { error ->
                                    if (debug) {
                                        android.util.Log.d(
                                            "RelayAuth",
                                            if (error is java.net.SocketTimeoutException) {
                                                "device_exchange_timeout"
                                            } else {
                                                "device_exchange_network_error"
                                            },
                                        )
                                    }
                                    TokenResponse(
                                        status = 0,
                                        body = "",
                                    )
                                }
                                ui.post {
                                    val deliver = {
                                        pending.remove(
                                            key = id,
                                        )
                                        if (!closed.get() && !cancelled.get()) {
                                            // Reply only to the requesting trusted frame.
                                            runCatching {
                                                reply.postMessage(
                                                    JSONObject().put(
                                                        "id",
                                                        id,
                                                    ).put(
                                                        "status",
                                                        result.status,
                                                    )
                                                        .put(
                                                            "body",
                                                            result.body,
                                                        ).toString(),
                                                )
                                            }
                                        }
                                        Unit
                                    }
                                    if (!closed.get() && !cancelled.get()) {
                                        if (isForeground()) {
                                            deliver()
                                        } else {
                                            waiting.addLast(
                                                element = deliver,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Unit
                    }
                    if (isForeground()) {
                        start()
                    } else {
                        waiting.addLast(
                            element = start,
                        )
                    }
                }
                "cancel_device_token" -> pending.remove(
                    key = event.optInt(
                        "id",
                        -1,
                    ),
                )?.set(
                    true,
                )
                "verification" -> {
                    val url = Uri.parse(
                        event.optString(
                            "url",
                        ),
                    )
                    if (isBrowserAuthorization(
                            url = url,
                        )
                    ) {
                        onVerification(
                            url,
                        )
                    }
                }
                "status" -> event.optString(
                    "value",
                ).takeIf {
                    it in setOf(
                        "waiting",
                        "approved",
                        "client_ready",
                        "session_ready",
                        "session_saved",
                        "network_error",
                        "expired",
                        "denied",
                        "request_failed",
                        "session_failed",
                    )
                }?.let(
                    block = onStatus,
                )
            }
        }
        return object : Binding {
            override fun resume() {
                if (!closed.get() && isForeground()) {
                    while (waiting.isNotEmpty()) waiting.removeFirst().invoke()
                }
            }
            override fun close() {
                closed.set(
                    true,
                )
                pending.values.forEach {
                    it.set(
                        true,
                    )
                }
                waiting.clear()
                network.shutdownNow()
                WebViewCompat.removeWebMessageListener(
                    web,
                    "relayGeForceAuth",
                )
            }
        }
    }

    fun deviceAuthorizationConfig(
        source: String,
    ): String {
        val config = JSONObject(
            source,
        )
        // browserConfig is merged over the common settings by NVIDIA's client.
        // These are the same auth options used by its off-device clients.
        for (branch in listOf(
            config,
            config.optJSONObject(
                "browserConfig",
            ),
        )) {
            if (branch == null) continue
            val auth = branch.optJSONObject(
                "starfleet",
            ) ?: JSONObject().also {
                branch.put(
                    "starfleet",
                    it,
                )
            }
            auth.put(
                "useDeviceAuthLogin",
                true,
            )
            auth.put(
                "sameTabLogin",
                false,
            )
            auth.put(
                "ssoEnabled",
                false,
            )
            // A phone can spend several minutes in its browser. The device
            // prompt has a ten-minute lifetime; its pending exchange must survive it.
            val retry = auth.optJSONObject(
                "retryConfig",
            ) ?: JSONObject().also {
                auth.put(
                    "retryConfig",
                    it,
                )
            }
            retry.put(
                "defaultTimeout",
                600000,
            )
            val features = branch.optJSONObject(
                "featureEnablement",
            ) ?: JSONObject().also {
                branch.put(
                    "featureEnablement",
                    it,
                )
            }
            features.put(
                "preferBottomSheetForLogin",
                true,
            )
            features.put(
                "loginPopupBlockerWorkaround",
                false,
            )
        }
        return config.toString()
    }

    fun configurationResponse(
        url: Uri,
        userAgent: String,
    ): WebResourceResponse? {
        if (!isConfiguration(
                url = url,
            )
        ) {
            return null
        }
        return runCatching {
            val connection = URL(
                url.toString(),
            ).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 10000
                connection.readTimeout = 10000
                connection.instanceFollowRedirects = false
                connection.setRequestProperty(
                    "User-Agent",
                    userAgent,
                )
                if (connection.responseCode != 200) return null
                val source = connection.inputStream.bufferedReader().use { it.readText() }
                WebResourceResponse(
                    "application/json",
                    "UTF-8",
                    200,
                    "OK",
                    mapOf(
                        pair = "Cache-Control" to "no-store",
                    ),
                    deviceAuthorizationConfig(
                        source = source,
                    ).byteInputStream(),
                )
            } finally { connection.disconnect() }
        }.getOrNull()
    }
}

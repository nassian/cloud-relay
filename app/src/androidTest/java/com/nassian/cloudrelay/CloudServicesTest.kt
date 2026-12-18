package com.nassian.cloudrelay

import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.webkit.WebViewFeature
import com.nassian.cloudrelay.data.DesktopBrowser
import com.nassian.cloudrelay.data.GeForceAuthentication
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.Pixels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

@RunWith(
    value = AndroidJUnit4::class,
)
class CloudServicesTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test fun deviceAuthorizationPreservesProviderAndStreamingConfiguration() {
        val original = """{"starfleet":{"clientId":"existing-client","scope":"existing-scope","sameTabLogin":true},
            "browserConfig":{"starfleet":{"sameTabLogin":true}},"streamer":{"maxFps":120}}"""
        val updated = org.json.JSONObject(
            GeForceAuthentication.deviceAuthorizationConfig(
                source = original,
            ),
        )
        assertTrue(
            updated.getJSONObject(
                "starfleet",
            ).getBoolean(
                "useDeviceAuthLogin",
            ),
        )
        assertFalse(
            updated.getJSONObject(
                "browserConfig",
            ).getJSONObject(
                "starfleet",
            ).getBoolean(
                "sameTabLogin",
            ),
        )
        assertFalse(
            updated.getJSONObject(
                "browserConfig",
            ).getJSONObject(
                "starfleet",
            ).getBoolean(
                "ssoEnabled",
            ),
        )
        assertEquals(
            600000,
            updated.getJSONObject(
                "browserConfig",
            ).getJSONObject(
                "starfleet",
            )
                .getJSONObject(
                    "retryConfig",
                ).getInt(
                    "defaultTimeout",
                ),
        )
        assertEquals(
            "existing-client",
            updated.getJSONObject(
                "starfleet",
            ).getString(
                "clientId",
            ),
        )
        assertEquals(
            "existing-scope",
            updated.getJSONObject(
                "starfleet",
            ).getString(
                "scope",
            ),
        )
        assertEquals(
            120,
            updated.getJSONObject(
                "streamer",
            ).getInt(
                "maxFps",
            ),
        )
        assertTrue(
            GeForceAuthentication.isBrowserAuthorization(
                url = android.net.Uri.parse(
                    "https://gfn.link/login",
                ),
            ),
        )
        assertFalse(
            GeForceAuthentication.isBrowserAuthorization(
                url = android.net.Uri.parse(
                    "https://nvidia.com.evil.com/login",
                ),
            ),
        )
        assertFalse(
            GeForceAuthentication.isBrowserAuthorization(
                url = android.net.Uri.parse(
                    "https://login.nvidia.com@evil.com/login",
                ),
            ),
        )
        assertFalse(
            GeForceAuthentication.isBrowserAuthorization(
                url = android.net.Uri.parse(
                    "https://login.nvidia.com:8443/login",
                ),
            ),
        )
        assertFalse(
            GeForceAuthentication.isConfiguration(
                url = android.net.Uri.parse(
                    "https://evil.com/mall/shared/assets/config/config.json",
                ),
            ),
        )
        val intent = GeForceAuthentication.browserIntent(
            context = instrumentation.targetContext,
            url = android.net.Uri.parse(
                "https://login.nvidia.com/activate?user_code=fixture",
            ),
        )
        assertEquals(
            android.content.Intent.ACTION_VIEW,
            intent.action,
        )
        val expected = instrumentation.targetContext.packageManager.resolveActivity(
            android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse(
                    "https://example.com/",
                ),
            )
                .addCategory(
                    android.content.Intent.CATEGORY_BROWSABLE,
                ),
            android.content.pm.PackageManager.MATCH_DEFAULT_ONLY,
        )
            ?.activityInfo?.packageName?.takeUnless { it == "android" }
        assertEquals(
            expected,
            intent.`package`,
        )
    }

    @Test fun deviceLoginHandsOffOnlyVerificationLinkAndPreservesProviderResponses() {
        for (transport in listOf(
            "fetch",
            "xhr",
        )) {
            val links = LinkedBlockingQueue<android.net.Uri>()
            val statuses = LinkedBlockingQueue<String>()
            val finished = CountDownLatch(
                1,
            )
            var originalResponses = ""
            lateinit var web: WebView
            lateinit var browser: DesktopBrowser
            lateinit var authentication: AutoCloseable
            try {
                instrumentation.runOnMainSync {
                    web = WebView(
                        instrumentation.targetContext,
                    )
                    browser = DesktopBrowser(
                        web = web,
                        service = CloudService.GEFORCE_NOW,
                    )
                    authentication = GeForceAuthentication.attach(
                        web = web,
                        onVerification = {
                            links.offer(
                                it,
                            )
                        },
                        onStatus = {
                            statuses.offer(
                                it,
                            )
                        },
                    )
                    web.webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(
                            message: ConsoleMessage,
                        ): Boolean {
                            val value = message.message()
                            if (value.startsWith(
                                    prefix = "RELAY_AUTH_RESPONSES:",
                                )
                            ) {
                                originalResponses = value.substringAfter(
                                    delimiter = "RELAY_AUTH_RESPONSES:",
                                )
                                finished.countDown()
                            }
                            return true
                        }
                    }
                    web.webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView,
                            request: WebResourceRequest,
                        ): WebResourceResponse {
                            val (type, response) = when (request.url.path) {
                                "/device/authorize" -> "application/json" to (
                                    "{\"verification_uri_complete\":\"https://login.nvidia.com/activ" +
                                        "ate?user_code=fixture\",\"device_code\":\"private-device-fixture" +
                                        "\"}"
                                    )
                                "/token" -> "application/json" to """{"access_token":"private-token-fixture"}"""
                                else -> "text/html" to """<!doctype html><html><head></head><body><script>
                                    window.fixtureDone = false;
                                    async function request(path) {
                                      if ('$transport' === 'fetch') return (await fetch('https://login.nvidia.com'+path)).json();
                                      return new Promise((resolve,reject)=>{
                                        const x=new XMLHttpRequest(); x.open('GET','https://login.nvidia.com'+path);
                                        x.onload=()=>resolve(JSON.parse(x.responseText)); x.onerror=reject; x.send();
                                      });
                                    }
                                    (async()=>{
                                      const device=await request('/device/authorize');
                                      const token=await request('/token');
                                      window.fixtureDone = device.device_code === 'private-device-fixture' &&
                                          token.access_token === 'private-token-fixture';
                                      console.log('RELAY_AUTH_RESPONSES:'+window.fixtureDone);
                                    })();
                                </script></body></html>
                                """.trimIndent()
                            }
                            return WebResourceResponse(
                                type,
                                "UTF-8",
                                200,
                                "OK",
                                mapOf(
                                    pair = "Access-Control-Allow-Origin" to "*",
                                ),
                                response.byteInputStream(),
                            )
                        }
                    }
                    web.loadUrl(
                        "https://play.geforcenow.com/relay-auth-fixture",
                    )
                }
                assertEquals(
                    "https://login.nvidia.com/activate?user_code=fixture",
                    links.poll(
                        5,
                        TimeUnit.SECONDS,
                    )?.toString(),
                )
                assertEquals(
                    "waiting",
                    statuses.poll(
                        5,
                        TimeUnit.SECONDS,
                    ),
                )
                assertEquals(
                    "approved",
                    statuses.poll(
                        5,
                        TimeUnit.SECONDS,
                    ),
                )
                // Native approval can arrive before the page consumes the token response.
                assertTrue(
                    "Provider JavaScript should finish reading both responses for $transport",
                    finished.await(
                        3,
                        TimeUnit.SECONDS,
                    ),
                )
                assertEquals(
                    "true",
                    originalResponses,
                )
                assertTrue(
                    links.isEmpty(),
                )
                assertTrue(
                    statuses.isEmpty(),
                )
            } finally {
                instrumentation.runOnMainSync {
                    authentication.close()
                    browser.close()
                    web.destroy()
                }
            }
        }
    }

    @Test fun nativeDeviceGrantReturnsPendingThenApprovedToTheProviderForBothTransports() {
        for (transport in listOf(
            "fetch",
            "xhr",
        )) {
            val statuses = LinkedBlockingQueue<String>()
            val calls = java.util.concurrent.atomic.AtomicInteger()
            val done = CountDownLatch(
                1,
            )
            lateinit var web: WebView
            lateinit var browser: DesktopBrowser
            lateinit var authentication: AutoCloseable
            try {
                instrumentation.runOnMainSync {
                    web = WebView(
                        instrumentation.targetContext,
                    )
                    browser = DesktopBrowser(
                        web = web,
                        service = CloudService.GEFORCE_NOW,
                    )
                    authentication = GeForceAuthentication.attach(
                        web = web,
                        onVerification = {},
                        onStatus = {
                            statuses.offer(
                                it,
                            )
                        },
                    ) { body ->
                        assertNotNull(
                            GeForceAuthentication.deviceTokenBody(
                                value = body,
                            ),
                        )
                        if (calls.incrementAndGet() == 1) {
                            GeForceAuthentication.TokenResponse(
                                status = 400,
                                body = """{"error":"authorization_pending"}""",
                            )
                        } else {
                            GeForceAuthentication.TokenResponse(
                                status = 200,
                                body = """{"access_token":"private-token-fixture"}""",
                            )
                        }
                    }
                    web.webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(
                            message: ConsoleMessage,
                        ): Boolean {
                            if (message.message() == "RELAY_FIXTURE_DONE") done.countDown()
                            return true
                        }
                    }
                    web.webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView,
                            request: WebResourceRequest,
                        ): WebResourceResponse {
                            val (type, response) = if (request.url.path == "/device/authorize") {
                                "application/json" to (
                                    "{\"verification_uri_complete\":\"https://login.nvidia.com/activ" +
                                        "ate?user_code=fixture\"}"
                                    )
                            } else {
                                "text/html" to """<!doctype html><html><head></head><body><script>
                                window.fixtureDone=false;
                                const body='grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Adevice_code&client_id=fixture-client&device_code=fixture-device';
                                async function token() {
                                  if ('$transport'==='fetch') {
                                    const r=await fetch('https://login.nvidia.com/token',{method:'POST',body});
                                    return {status:r.status,body:await r.json()};
                                  }
                                  return new Promise((resolve,reject)=>{
                                    const x=new XMLHttpRequest();x.open('POST','https://login.nvidia.com/token');
                                    x.responseType='json';x.onload=()=>resolve({status:x.status,body:x.response});x.onerror=reject;x.send(body);
                                  });
                                }
                                (async()=>{
                                  await fetch('https://login.nvidia.com/device/authorize');
                                  const pending=await token(), approved=await token();
                                  window.fixtureDone=pending.status===400 && pending.body.error==='authorization_pending' &&
                                    approved.status===200 && approved.body.access_token==='private-token-fixture';
                                  console.log('RELAY_FIXTURE_DONE');
                                })();
                            </script></body></html>
                                """.trimIndent()
                            }
                            return WebResourceResponse(
                                type,
                                "UTF-8",
                                200,
                                "OK",
                                mapOf(
                                    pair = "Access-Control-Allow-Origin" to "*",
                                ),
                                response.byteInputStream(),
                            )
                        }
                    }
                    web.loadUrl(
                        "https://play.geforcenow.com/relay-native-auth-fixture",
                    )
                }
                assertTrue(
                    "Native device grant should complete for $transport",
                    done.await(
                        8,
                        TimeUnit.SECONDS,
                    ),
                )
                assertEquals(
                    "waiting",
                    statuses.poll(
                        2,
                        TimeUnit.SECONDS,
                    ),
                )
                assertEquals(
                    "approved",
                    statuses.poll(
                        2,
                        TimeUnit.SECONDS,
                    ),
                )
                assertEquals(
                    2,
                    calls.get(),
                )
                val read = CountDownLatch(
                    1,
                )
                var result = ""
                instrumentation.runOnMainSync {
                    web.evaluateJavascript(
                        "fixtureDone",
                    ) {
                        result = it
                        read.countDown()
                    }
                }
                assertTrue(
                    read.await(
                        3,
                        TimeUnit.SECONDS,
                    ),
                )
                assertEquals(
                    "true",
                    result,
                )
            } finally {
                instrumentation.runOnMainSync {
                    authentication.close()
                    browser.close()
                    web.destroy()
                }
            }
        }
    }

    @Test fun deviceGrantWaitsInBrowserAndCompletesOnceAfterReturning() {
        val queued = CountDownLatch(
            1,
        )
        val done = CountDownLatch(
            1,
        )
        val calls = java.util.concurrent.atomic.AtomicInteger()
        var foreground = false
        lateinit var web: WebView
        lateinit var browser: DesktopBrowser
        lateinit var authentication: GeForceAuthentication.Binding
        try {
            instrumentation.runOnMainSync {
                web = WebView(
                    instrumentation.targetContext,
                )
                browser = DesktopBrowser(
                    web = web,
                    service = CloudService.GEFORCE_NOW,
                )
                authentication = GeForceAuthentication.attach(
                    web = web,
                    onVerification = {},
                    onStatus = {},
                    isForeground = { foreground },
                ) {
                    calls.incrementAndGet()
                    GeForceAuthentication.TokenResponse(
                        status = 200,
                        body = """{"access_token":"approved-fixture"}""",
                    )
                }
                web.webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(
                        message: ConsoleMessage,
                    ): Boolean {
                        if (message.message() == "RELAY_FIXTURE_QUEUED") queued.countDown()
                        if (message.message() == "RELAY_FIXTURE_DONE") done.countDown()
                        return true
                    }
                }
                web.webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest,
                    ) = WebResourceResponse(
                        "text/html",
                        "UTF-8",
"""<!doctype html><html><head></head><body><script>
                            window.fixtureHidden=true;window.fixtureDone=false;
                            Object.defineProperty(document,'hidden',{configurable:true,get:()=>fixtureHidden});
                            const body='grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Adevice_code&client_id=fixture-client&device_code=fixture-device';
                            const grant=fetch('https://login.nvidia.com/token',{method:'POST',body});
                            console.log('RELAY_FIXTURE_QUEUED');
                            grant.then(r=>r.json()).then(value=>{
                                fixtureDone=value.access_token==='approved-fixture';console.log('RELAY_FIXTURE_DONE');
                            },()=>{fixtureDone='failed';console.log('RELAY_FIXTURE_DONE');});
                        </script></body></html>
""".trimIndent().byteInputStream(),
                    )
                }
                web.loadUrl(
                    "https://play.geforcenow.com/relay-auth-return-fixture",
                )
            }
            assertTrue(
                queued.await(
                    3,
                    TimeUnit.SECONDS,
                ),
            )
            // Longer than the old RPC timeout: a successful browser login may
            // take this long, and must not terminate the player's pending grant.
            assertFalse(
                done.await(
                    32,
                    TimeUnit.SECONDS,
                ),
            )
            assertEquals(
                0,
                calls.get(),
            )
            instrumentation.runOnMainSync {
                foreground = true
                web.evaluateJavascript(
                    "fixtureHidden=false;document.dispatchEvent(new Event('visibilitychange'))",
                    null,
                )
                authentication.resume()
            }
            assertTrue(
                done.await(
                    4,
                    TimeUnit.SECONDS,
                ),
            )
            val read = CountDownLatch(
                1,
            )
            var result = ""
            instrumentation.runOnMainSync {
                authentication.resume()
                web.evaluateJavascript(
                    "fixtureDone",
                ) {
                    result = it
                    read.countDown()
                }
            }
            assertTrue(
                read.await(
                    3,
                    TimeUnit.SECONDS,
                ),
            )
            assertEquals(
                "true",
                result,
            )
            assertEquals(
                1,
                calls.get(),
            )
        } finally {
            instrumentation.runOnMainSync {
                authentication.close()
                browser.close()
                web.destroy()
            }
        }
    }

    @Test fun committedDeviceSessionReopensLibraryAndSettingsOpensGameplay() {
        val library = CountDownLatch(
            1,
        )
        val settings = CountDownLatch(
            1,
        )
        val loads = java.util.concurrent.atomic.AtomicInteger()
        lateinit var web: WebView
        lateinit var browser: DesktopBrowser
        lateinit var authentication: GeForceAuthentication.Binding
        try {
            instrumentation.runOnMainSync {
                web = WebView(
                    instrumentation.targetContext,
                )
                browser = DesktopBrowser(
                    web = web,
                    service = CloudService.GEFORCE_NOW,
                )
                authentication = GeForceAuthentication.attach(
                    web = web,
                    onVerification = {},
                    onStatus = {},
                ) {
                    GeForceAuthentication.TokenResponse(
                        status = 200,
                        body = """{"access_token":"approved-fixture"}""",
                    )
                }
                web.webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(
                        message: ConsoleMessage,
                    ): Boolean {
                        if (message.message() == "RELAY_LIBRARY_READY") library.countDown()
                        if (message.message() == "RELAY_SETTINGS_READY") settings.countDown()
                        return true
                    }
                }
                web.webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest,
                    ): WebResourceResponse {
                        val (type, response) = when (request.url.path) {
                            "/device/authorize" -> "application/json" to (
                                "{\"verification_uri_complete\":\"https://login.nvidia.com/activ" +
                                    "ate?user_code=fixture\"}"
                                )
                            "/userinfo" -> "application/json" to "{}"
                            "/relay-auth-commit-fixture" -> "text/html" to if (loads.incrementAndGet() == 1) {
                                """<!doctype html><html><head></head><body>
                                <div>gfn.link/login</div><script>
                                (async()=>{
                                    await fetch('https://login.nvidia.com/device/authorize');
                                    await fetch('https://login.nvidia.com/token',{method:'POST',body:'grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Adevice_code&client_id=fixture-client&device_code=fixture-device'});
                                    await fetch('https://login.nvidia.com/userinfo');
                                    const db=await new Promise((resolve,reject)=>{
                                        const request=indexedDB.open('relay-auth-transition-fixture',1);
                                        request.onupgradeneeded=()=>request.result.createObjectStore('sharedStore');
                                        request.onsuccess=()=>resolve(request.result);request.onerror=reject;
                                    });
                                    const transaction=db.transaction('sharedStore','readwrite');
                                    transaction.objectStore('sharedStore').put({fixture:true},'starfleetSession');
                                    transaction.oncomplete=()=>db.close();
                                })();
                                </script></body></html>
                                """.trimIndent()
                            } else {
                                """<!doctype html><html><head></head><body>
                                <script>console.log('RELAY_LIBRARY_READY')</script></body></html>
                                """.trimIndent()
                            }
                            "/mall/" -> "text/html" to """<!doctype html><html><head></head><body><script>
                                if (location.hash === '#/layout/settings/gameplay') console.log('RELAY_SETTINGS_READY')
                                </script></body></html>
                            """.trimIndent()
                            else -> "application/json" to "{}"
                        }
                        return WebResourceResponse(
                            type,
                            "UTF-8",
                            200,
                            "OK",
                            mapOf(
                                pair = "Access-Control-Allow-Origin" to "*",
                            ),
                            response.byteInputStream(),
                        )
                    }
                }
                web.loadUrl(
                    "https://play.geforcenow.com/relay-auth-commit-fixture",
                )
            }
            assertTrue(
                "Committed login should reopen the library",
                library.await(
                    6,
                    TimeUnit.SECONDS,
                ),
            )
            instrumentation.runOnMainSync { browser.openOverlay() }
            assertTrue(
                "Settings should open the Gameplay tab",
                settings.await(
                    3,
                    TimeUnit.SECONDS,
                ),
            )
            assertEquals(
                2,
                loads.get(),
            )
        } finally {
            instrumentation.runOnMainSync {
                authentication.close()
                browser.close()
                web.destroy()
            }
        }
    }

    @Test fun playersKeepAndroidLayoutAndForwardGamepadRumble() {
        for (service in listOf(
            CloudService.GEFORCE_NOW,
            CloudService.XBOX_CLOUD_GAMING,
        )) {
            checkPlayer(
                service = service,
            )
        }
    }

    private fun checkPlayer(
        service: CloudService,
    ) {
        val loaded = CountDownLatch(
            1,
        )
        val rates = LinkedBlockingQueue<Int>()
        val rumbles = LinkedBlockingQueue<org.json.JSONObject>()
        lateinit var web: WebView
        lateinit var browser: DesktopBrowser
        try {
            instrumentation.runOnMainSync {
                web = WebView(
                    instrumentation.targetContext,
                )
                web.webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest,
                    ) = WebResourceResponse(
                        "text/html",
                        "utf-8",
                        "<html><head></head><body>Fixture</body></html>".byteInputStream(),
                    )
                    override fun onPageFinished(
                        view: WebView,
                        url: String,
                    ) { loaded.countDown() }
                }
                browser = DesktopBrowser(
                    web = web,
                    onFrameRate = {
                        rates.offer(
                            it,
                        )
                    },
                    service = service,
                ) {
                    rumbles.offer(
                        it,
                    )
                    true
                }
                browser.configureDisplay(
                    size = Pixels(
                        width = 2400,
                        height = 1080,
                    ),
                )
                assertFalse(
                    browser.desktop,
                )
                assertFalse(
                    web.settings.useWideViewPort,
                )
                val defaultAgent = WebSettings.getDefaultUserAgent(
                    instrumentation.targetContext,
                )
                val expectedAgent = if (service == CloudService.XBOX_CLOUD_GAMING) {
                    defaultAgent.replace(
                        oldValue = "; wv",
                        newValue = "",
                    ).replace(
                        oldValue = "Version/4.0 ",
                        newValue = "",
                    )
                } else {
                    defaultAgent
                }
                assertEquals(
                    expectedAgent,
                    web.settings.userAgentString,
                )
                val origin = if (service == CloudService.XBOX_CLOUD_GAMING) {
                    "https://relay-fixture.xbox.com"
                } else {
                    "https://relay-fixture.geforcenow.com"
                }
                web.loadUrl(
                    origin + "/fixture",
                )
            }
            assertTrue(
                loaded.await(
                    15,
                    TimeUnit.SECONDS,
                ),
            )
            val read = CountDownLatch(
                1,
            )
            var result = ""
            instrumentation.runOnMainSync {
                web.evaluateJavascript(
                    "[navigator.platform === 'Win32', navigator.userAgentData?.mobile ?? null, " +
                        "navigator.userAgentData?.platform ?? null, typeof relayDisplay, typeof relayRumble, " +
                        "typeof relayReportRefresh, document.querySelector('meta[name=viewport]') === null]",
                ) {
                    result = it
                    read.countDown()
                }
            }
            assertTrue(
                read.await(
                    3,
                    TimeUnit.SECONDS,
                ),
            )
            assertEquals(
                if (WebViewFeature.isFeatureSupported(
                        WebViewFeature.USER_AGENT_METADATA,
                    )
                ) {
                    "[false,true,\"Android\",\"undefined\",\"object\",\"function\",true]"
                } else {
                    "[false,null,null,\"undefined\",\"object\",\"function\",true]"
                },
                result,
            )
            // Both players call the Gamepad API; the shim forwards effects to Android.
            instrumentation.runOnMainSync {
                web.evaluateJavascript(
"""Object.getOwnPropertyDescriptor(Gamepad.prototype, 'vibrationActuator').get
                    .call({ index: 0, id: 'Fixture (Vendor: 045e Product: 0b13)' })
                    .playEffect('dual-rumble', {
                        startDelay: 0, duration: 1000, strongMagnitude: 1, weakMagnitude: 0.5
                    })""",
                    null,
                )
            }
            val rumble = rumbles.poll(
                3,
                TimeUnit.SECONDS,
            )
            assertNotNull(
                rumble,
            )
            assertEquals(
                0,
                rumble!!.getInt(
                    "index",
                ),
            )
            assertEquals(
                65535,
                rumble.getInt(
                    "left",
                ),
            )
            assertEquals(
                32768,
                rumble.getInt(
                    "right",
                ),
            )
            assertEquals(
                1000,
                rumble.getInt(
                    "duration",
                ),
            )
            instrumentation.runOnMainSync {
                web.evaluateJavascript(
                    "Object.getOwnPropertyDescriptor(Gamepad.prototype, 'vibrationActuator').get" +
                        ".call({index:0,id:'Fixture (Vendor: 045e Product: 0b13)'}).reset()",
                    null,
                )
            }
            val stopped = rumbles.poll(
                3,
                TimeUnit.SECONDS,
            )
            assertNotNull(
                stopped,
            )
            assertEquals(
                0,
                stopped!!.getInt(
                    "left",
                ),
            )
            assertEquals(
                0,
                stopped.getInt(
                    "right",
                ),
            )
            instrumentation.runOnMainSync {
                web.evaluateJavascript(
                    "relayRefresh.postMessage('120')",
                    null,
                )
            }
            // The media observer can send an initial zero before the explicit report.
            var reported = rates.poll(
                3,
                TimeUnit.SECONDS,
            )
            if (reported == 0) {
                reported = rates.poll(
                    3,
                    TimeUnit.SECONDS,
                )
            }
            assertEquals(
                120,
                reported,
            )
        } finally {
            instrumentation.runOnMainSync {
                browser.close()
                web.destroy()
            }
        }
    }
}

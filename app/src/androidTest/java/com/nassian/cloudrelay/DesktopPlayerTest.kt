package com.nassian.cloudrelay

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.webkit.WebViewFeature
import com.nassian.cloudrelay.data.DesktopBrowser
import com.nassian.cloudrelay.domain.Pixels
import com.nassian.cloudrelay.domain.StreamSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(
    value = AndroidJUnit4::class,
)
class DesktopPlayerTest {
    @Test fun desktopPageSeesPhysicalPixelsAndReportsDecodedVideo() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val loaded = CountDownLatch(
            1,
        )
        lateinit var web: WebView
        lateinit var browser: DesktopBrowser
        var supportsClientHints = false
        val fixture = """<video autoplay playsinline></video><canvas width="640" height="360"></canvas>
            <script>
            const canvas = document.querySelector('canvas'), ctx = canvas.getContext('2d');
            document.querySelector('video').srcObject = canvas.captureStream(30);
            setInterval(() => { ctx.fillStyle = Date.now()%2 ? 'red' : 'blue'; ctx.fillRect(0,0,640,360) }, 32);
            </script>"""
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
                        fixture.byteInputStream(),
                    )
                    override fun onPageFinished(
                        view: WebView,
                        url: String,
                    ) { loaded.countDown() }
                }
                browser = DesktopBrowser(
                    web = web,
                )
                supportsClientHints = WebViewFeature.isFeatureSupported(
                    WebViewFeature.USER_AGENT_METADATA,
                )
                browser.setDesktop(
                    enabled = true,
                    size = Pixels(
                        width = 2340,
                        height = 1080,
                    ),
                )
                web.loadUrl(
                    "https://relay-fixture.boosteroid.com/relay-test",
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
            var screen = ""
            instrumentation.runOnMainSync {
                web.evaluateJavascript(
                    "[screen.width, screen.height, navigator.userAgent.includes('Linux x86_64'), " +
                        "navigator.userAgentData?.mobile ?? null]",
                ) {
                    screen = it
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
                "[2340,1080,true,${if (supportsClientHints) "false" else "null"}]",
                screen,
            )
            var sample: StreamSample? = null
            val deadline = android.os.SystemClock.elapsedRealtime() + 5000
            while (sample == null && android.os.SystemClock.elapsedRealtime() < deadline) {
                val sampled = CountDownLatch(
                    1,
                )
                instrumentation.runOnMainSync {
                    browser.sample {
                        sample = it
                        sampled.countDown()
                    }
                }
                sampled.await(
                    1,
                    TimeUnit.SECONDS,
                )
                if (sample == null) {
                    Thread.sleep(
                        100,
                    )
                }
            }
            assertEquals(
                Pixels(
                    width = 640,
                    height = 360,
                ),
                sample?.received,
            )
        } finally {
            instrumentation.runOnMainSync {
                browser.close()
                web.destroy()
            }
        }
    }
}

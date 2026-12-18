package com.nassian.cloudrelay

import android.webkit.ServiceWorkerClient
import android.webkit.ServiceWorkerController
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nassian.cloudrelay.data.DesktopBrowser
import com.nassian.cloudrelay.domain.Pixels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

@RunWith(
    value = AndroidJUnit4::class,
)
class RefreshRateTest {
    @Test fun reportsSelectionChangesAndExplicitRefreshOnlyOnStreamPages() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val loaded = LinkedBlockingQueue<String>()
        val rates = LinkedBlockingQueue<Int>()
        lateinit var web: WebView
        lateinit var browser: DesktopBrowser
        val streamUrl = "https://cloud.boosteroid.com/static/streaming/relay-test.html"
        val otherUrl = "https://example.com/relay-test"
        val fixture = """<div class="wrap-fps">
            <button class="fps fps-active" data-fps="60">60</button>
            <button class="fps" data-fps="120">120</button>
            </div>"""
        fun evaluate(
            script: String,
        ): String {
            val done = CountDownLatch(
                1,
            )
            var value = ""
            instrumentation.runOnMainSync {
                web.evaluateJavascript(
                    script,
                ) {
                    value = it
                    done.countDown()
                }
            }
            assertTrue(
                "JavaScript should finish",
                done.await(
                    3,
                    TimeUnit.SECONDS,
                ),
            )
            return value
        }
        try {
            instrumentation.runOnMainSync {
                web = WebView(
                    instrumentation.targetContext,
                )
                // The live provider may have registered a service worker in an
                // earlier activity test. Its requests bypass WebViewClient.
                ServiceWorkerController.getInstance().setServiceWorkerClient(
                    object : ServiceWorkerClient() {
                        override fun shouldInterceptRequest(
                            request: WebResourceRequest,
                        ): WebResourceResponse? = if (request.url.toString() == streamUrl) {
                            WebResourceResponse(
                                "text/html",
                                "utf-8",
                                fixture.byteInputStream(),
                            )
                        } else {
                            null
                        }
                    },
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
                    ) {
                        loaded.offer(
                            url,
                        )
                    }
                }
                browser = DesktopBrowser(
                    web = web,
                    onFrameRate = {
                        rates.offer(
                            it,
                        )
                    },
                )
                browser.setDesktop(
                    enabled = true,
                    size = Pixels(
                        width = 2340,
                        height = 1080,
                    ),
                )
                web.loadUrl(
                    streamUrl,
                )
            }
            assertEquals(
                streamUrl,
                loaded.poll(
                    15,
                    TimeUnit.SECONDS,
                ),
            )
            assertEquals(
                "Fixture should expose its initial FPS",
                "\"60\"",
                evaluate(
                    script = "document.querySelector('.wrap-fps .fps-active')?.dataset.fps ?? null",
                ),
            )
            // SessionActivity explicitly re-reads on page finish because the
            // document-start message can arrive before WebView commits its URL.
            evaluate(
                script = "window.relayReportRefresh()",
            )
            assertEquals(
                60,
                rates.poll(
                    3,
                    TimeUnit.SECONDS,
                ),
            )
            instrumentation.waitForIdleSync()
            rates.clear()

            // Resuming playback or enabling matching must report an unchanged selection again.
            instrumentation.runOnMainSync { browser.reportStreamRate() }
            assertEquals(
                60,
                rates.poll(
                    3,
                    TimeUnit.SECONDS,
                ),
            )

            evaluate(
                script = """document.querySelector('[data-fps="60"]').classList.remove('fps-active');
                document.querySelector('[data-fps="120"]').classList.add('fps-active')""",
            )
            assertEquals(
                120,
                rates.poll(
                    3,
                    TimeUnit.SECONDS,
                ),
            )
            instrumentation.runOnMainSync { browser.reportStreamRate() }
            assertEquals(
                120,
                rates.poll(
                    3,
                    TimeUnit.SECONDS,
                ),
            )

            evaluate(
                script = "document.querySelector('.fps-active').dataset.fps = '90'",
            )
            instrumentation.runOnMainSync { browser.reportStreamRate() }
            assertNull(
                "Unsupported FPS should not be reported",
                rates.poll(
                    300,
                    TimeUnit.MILLISECONDS,
                ),
            )

            instrumentation.runOnMainSync {
                web.loadUrl(
                    otherUrl,
                )
            }
            assertEquals(
                otherUrl,
                loaded.poll(
                    15,
                    TimeUnit.SECONDS,
                ),
            )
            instrumentation.runOnMainSync { browser.reportStreamRate() }
            assertNull(
                "Other pages should not report stream FPS",
                rates.poll(
                    300,
                    TimeUnit.MILLISECONDS,
                ),
            )
        } finally {
            instrumentation.runOnMainSync {
                ServiceWorkerController.getInstance().setServiceWorkerClient(
                    null,
                )
                browser.close()
                web.destroy()
            }
        }
    }
}

package com.nassian.cloudrelay

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nassian.cloudrelay.data.ProviderUiObserver
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.ProviderUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

@RunWith(
    value = AndroidJUnit4::class,
)
class ProviderUiObserverTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test fun backLeavesProviderSettingsAndRestoresControls() {
        Fixture().use { fixture ->
            fixture.load(
                url = "https://relay-ui-fixture.boosteroid.com/fixture",
            )
            fixture.load(
                url = "https://relay-ui-fixture.boosteroid.com/profile/account/main",
            )
            fixture.awaitMenu(
                visible = true,
            )
            fixture.back()
            fixture.awaitMenu(
                visible = false,
            )
            assertEquals(
                "\"/fixture\"",
                fixture.evaluate(
                    script = "location.pathname",
                ),
            )
        }
    }

    @Test fun providerMenusReportOpeningAndClosingThroughTheRealBridge() {
        Fixture().use { fixture ->
            fixture.load(
                url = "https://relay-ui-fixture.boosteroid.com/fixture",
            )
            fixture.evaluate(
                script = "window.menu={isVisible:true};relayReportPlayerUi()",
            )
            fixture.awaitMenu(
                visible = true,
            )
            fixture.evaluate(
                script = "menu.isVisible=false;relayReportPlayerUi()",
            )
            fixture.awaitMenu(
                visible = false,
            )
        }
    }

    @Test fun framesMalformedMessagesAndUnrelatedOriginsCannotHideControls() {
        Fixture().use { fixture ->
            fixture.load(
                url = "https://relay-ui-fixture.boosteroid.com/fixture",
            )
            fixture.states.clear()
            fixture.evaluate(
                script = "relayPlayerUi.postMessage(JSON.stringify({playing:'true',menuVisible:true}));" +
                    "const frame=document.createElement('iframe');frame.src='/frame';document.body.appendChild(frame)",
            )
            val deadline = android.os.SystemClock.elapsedRealtime() + 5000
            while (fixture.evaluate(
                    script = "window.framePosted === true",
                ) != "true" && android.os.SystemClock.elapsedRealtime() < deadline
            ) {
                Thread.sleep(
                    25,
                )
            }
            assertEquals(
                "true",
                fixture.evaluate(
                    script = "window.framePosted === true",
                ),
            )
            assertFalse(
                fixture.states.any { it.menuVisible || it.playing },
            )
            fixture.load(
                url = "https://boosteroid.com.example.invalid/fixture",
            )
            assertEquals(
                "\"undefined\"",
                fixture.evaluate(
                    script = "typeof relayPlayerUi",
                ),
            )
        }
    }

    private inner class Fixture : AutoCloseable {
        val states = LinkedBlockingQueue<ProviderUiState>()
        private lateinit var web: WebView
        private lateinit var observer: ProviderUiObserver
        private var loaded = CountDownLatch(
            1,
        )
        private var target = ""

        init {
            instrumentation.runOnMainSync {
                web = WebView(
                    instrumentation.targetContext,
                )
                web.settings.javaScriptEnabled = true
                observer = ProviderUiObserver(
                    web = web,
                    service = CloudService.BOOSTEROID,
                    onState = { states.offer(it) },
                )
                web.webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest,
                    ): WebResourceResponse {
                        val body = if (request.url.path == "/frame") {
                            "<script>relayPlayerUi.postMessage(JSON.stringify({playing:true,menuVisible:true}));" +
                                "parent.framePosted=true;</script>"
                        } else {
                            "Fixture"
                        }
                        return WebResourceResponse(
                            "text/html",
                            "UTF-8",
                            "<!doctype html><html><body>$body</body></html>".byteInputStream(),
                        )
                    }
                    override fun onPageFinished(
                        view: WebView,
                        url: String,
                    ) {
                        observer.pageFinished()
                        if (url == target) loaded.countDown()
                    }
                }
            }
        }

        fun load(
            url: String,
        ) {
            instrumentation.runOnMainSync {
                target = url
                loaded = CountDownLatch(
                    1,
                )
                web.loadUrl(
                    url,
                )
            }
            assertTrue(
                loaded.await(
                    15,
                    TimeUnit.SECONDS,
                ),
            )
        }

        fun evaluate(
            script: String,
        ): String {
            val done = CountDownLatch(
                1,
            )
            var result = ""
            instrumentation.runOnMainSync {
                web.evaluateJavascript(
                    script,
                ) {
                    result = it
                    done.countDown()
                }
            }
            assertTrue(
                done.await(
                    3,
                    TimeUnit.SECONDS,
                ),
            )
            return result
        }

        fun back() {
            instrumentation.runOnMainSync { observer.closeMenu() }
        }

        fun awaitMenu(
            visible: Boolean,
        ) {
            val deadline = android.os.SystemClock.elapsedRealtime() + 5000
            while (android.os.SystemClock.elapsedRealtime() < deadline) {
                if (states.poll(
                        100,
                        TimeUnit.MILLISECONDS,
                    )?.menuVisible == visible
                ) {
                    return
                }
            }
            fail(
                "Provider did not report menuVisible=$visible",
            )
        }

        override fun close() {
            instrumentation.runOnMainSync {
                web.stopLoading()
                observer.close()
                web.destroy()
            }
        }
    }
}

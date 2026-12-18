package com.nassian.cloudrelay

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nassian.cloudrelay.data.DesktopBrowser
import com.nassian.cloudrelay.data.StreamSamples
import com.nassian.cloudrelay.domain.Pixels
import com.nassian.cloudrelay.ui.SessionActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(
    value = AndroidJUnit4::class,
)
class PlayerTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun controlsAndConfigurationChangesKeepTheSameBrowser() {
        ActivityScenario.launch(
            SessionActivity::class.java,
        ).use { scenario ->
            compose.waitForIdle()
            lateinit var web: WebView
            scenario.onActivity { activity ->
                web = activity.findViewById(
                    R.id.player_web_view,
                )
                assertEquals(
                    android.webkit.WebSettings.getDefaultUserAgent(
                        activity,
                    ),
                    web.settings.userAgentString,
                )
                activity.onConfigurationChanged(
                    newConfig = activity.resources.configuration,
                )
            }
            compose.onNodeWithContentDescription(
                label = "Player controls",
            ).performClick()
            compose.onNodeWithText(
                text = "Choose cloud service",
            ).performClick()
            compose.onNodeWithText(
                text = "Keep playing",
            ).performClick()
            scenario.onActivity { activity ->
                assertSame(
                    web,
                    activity.findViewById(
                        R.id.player_web_view,
                    ),
                )
                assertFalse(
                    activity.isFinishing,
                )
            }
            scenario.recreate()
            compose.waitForIdle()
            scenario.onActivity { activity ->
                val restored = activity.findViewById<WebView>(
                    R.id.player_web_view,
                )
                assertNotSame(
                    web,
                    restored,
                )
                assertFalse(
                    activity.isFinishing,
                )
                assertEquals(
                    android.webkit.WebSettings.getDefaultUserAgent(
                        activity,
                    ),
                    restored.settings.userAgentString,
                )
            }
        }
    }

    @Test fun viewportUnitsFillTheBrowserSurface() {
        ActivityScenario.launch(
            SessionActivity::class.java,
        ).use { scenario ->
            val loaded = CountDownLatch(
                1,
            )
            scenario.onActivity { activity ->
                val web = activity.findViewById<WebView>(
                    R.id.player_web_view,
                )
                web.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(
                        view: WebView,
                        url: String,
                    ) { loaded.countDown() }
                }
                web.loadDataWithBaseURL(
                    "https://cloud.boosteroid.com/static/streaming/fixture.html",
                    """<meta name="viewport" content="width=device-width, initial-scale=1">
                        <style>html { height: 100dvh } body { margin: 0; height: 100% }
                        #stream { height: 100% }</style><div id="stream"></div>""",
                    "text/html",
                    "utf-8",
                    null,
                )
            }
            assertTrue(
                loaded.await(
                    15,
                    TimeUnit.SECONDS,
                ),
            )
            compose.waitForIdle()
            val measured = CountDownLatch(
                1,
            )
            var fillsViewport = ""
            scenario.onActivity { activity ->
                activity.findViewById<WebView>(
                    R.id.player_web_view,
                ).evaluateJavascript(
                    "innerHeight > 0 && Math.abs(document.getElementById('stream').clientHeight - innerHeight) <= 1",
                ) {
                    fillsViewport = it
                    measured.countDown()
                }
            }
            assertTrue(
                measured.await(
                    3,
                    TimeUnit.SECONDS,
                ),
            )
            assertEquals(
                "true",
                fillsViewport,
            )
        }
    }

    @Test fun samplesValidateMeasurements() {
        assertNull(
            StreamSamples.parse(
                json = "null",
            ),
        )
        assertNull(
            StreamSamples.parse(
                json = """{"width":2340}""",
            ),
        )
        val sample = StreamSamples.parse(
            json = """{"width":2340,"height":1080,"fps":60}""",
        )
        assertEquals(
            Pixels(
                width = 2340,
                height = 1080,
            ),
            sample?.received,
        )
        assertEquals(
            60.0,
            sample?.fps,
        )
    }

    @Test fun scopesProviderIntegration() {
        assertTrue(
            DesktopBrowser.provider(
                url = "https://cloud.boosteroid.com/",
            ),
        )
        assertFalse(
            DesktopBrowser.provider(
                url = "https://boosteroid.com.example.org/",
            ),
        )
        assertFalse(
            DesktopBrowser.provider(
                url = "http://cloud.boosteroid.com/",
            ),
        )
    }
}

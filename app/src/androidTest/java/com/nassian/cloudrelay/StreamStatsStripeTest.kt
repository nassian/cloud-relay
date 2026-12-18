package com.nassian.cloudrelay

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nassian.cloudrelay.data.StreamStatsParser
import com.nassian.cloudrelay.domain.Pixels
import com.nassian.cloudrelay.domain.StreamStats
import com.nassian.cloudrelay.ui.session.StreamStatsStripe
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(
    value = AndroidJUnit4::class,
)
class StreamStatsStripeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun stripeShowsStatsAndLetsTouchesReachTheGame() {
        var taps = 0
        compose.setContent {
            CloudRelayTheme {
                Box(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize().clickable {
                            taps++
                        },
                    )
                    StreamStatsStripe(
                        stats = StreamStats(
                            resolution = Pixels(
                                width = 1920,
                                height = 1080,
                            ),
                            fps = 60.0,
                        ),
                    )
                }
            }
        }
        val stripe = compose.onNodeWithTag(
            testTag = "stream-stats",
        )
        stripe.assertIsDisplayed().assertTextEquals(
            "1920×1080 · 60 fps",
        )
        stripe.performTouchInput {
            click(
                position = center,
            )
        }
        compose.runOnIdle {
            assertEquals(
                1,
                taps,
            )
        }
    }

    @Test fun parserKeepsValidMetricsAndRejectsMissingVideo() {
        assertEquals(
            StreamStats(
                resolution = Pixels(
                    width = 1280,
                    height = 720,
                ),
                fps = 30.0,
                bitrateKbps = 8000.0,
                rttMs = 20.0,
                packetLossPercent = 100.0,
                codec = "VP9",
            ),
            StreamStatsParser.parse(
                json = """{"width":1280,"height":720,"fps":30,"bitrateKbps":8000,"rttMs":20,""" +
                    """"packetLoss":140,"codec":"VP9"}""",
            ),
        )
        assertEquals(
            StreamStats(
                resolution = Pixels(
                    width = 1280,
                    height = 720,
                ),
            ),
            StreamStatsParser.parse(
                json = """{"width":1280,"height":720,"fps":null,"rttMs":-1,"codec":null}""",
            ),
        )
        assertNull(
            StreamStatsParser.parse(
                json = "null",
            ),
        )
    }
}

package com.nassian.cloudrelay

import android.content.Intent
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.ui.SessionActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

@RunWith(
    value = AndroidJUnit4::class,
)
class XboxResumeTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun resumesLiveVideoAfterBackgroundWithoutReloadingOrReplacingTheStream() {
        val loads = AtomicInteger()
        fixture(
            loads = loads,
            script = """
            const canvas=document.createElement('canvas');canvas.width=160;canvas.height=90;
            const drawing=canvas.getContext('2d');let frame=0;
            setInterval(()=>{drawing.fillStyle=++frame%2?'red':'blue';drawing.fillRect(0,0,160,90);},50);
            window.fixtureStream=canvas.captureStream(20);
            window.fixtureVideo=document.createElement('video');
            fixtureVideo.autoplay=true;fixtureVideo.muted=true;fixtureVideo.playsInline=true;
            document.body.appendChild(fixtureVideo);fixtureVideo.srcObject=fixtureStream;
            fixtureVideo.play().catch(()=>{});
            document.addEventListener('visibilitychange',()=>{
                if(document.hidden){fixtureStream.getVideoTracks()[0].enabled=false;fixtureVideo.pause();}
            });
            """.trimIndent(),
        ).use { scenario ->
            waitFor(
                scenario = scenario,
                condition = "window.fixtureVideo?.getVideoPlaybackQuality().totalVideoFrames > 3",
            )
            assertEquals(
                1,
                loads.get(),
            )
            scenario.moveToState(
                Lifecycle.State.CREATED,
            )
            Thread.sleep(
                2000,
            )
            scenario.moveToState(
                Lifecycle.State.RESUMED,
            )
            waitFor(
                scenario = scenario,
                condition = "!fixtureVideo.paused && fixtureStream.getVideoTracks()[0].enabled && " +
                    "window.relayXboxResumeStatus?.().result === 'playing'",
            )
            assertEquals(
                "The cloud player must retain its document",
                1,
                loads.get(),
            )
            assertEquals(
                "true",
                evaluate(
                    scenario = scenario,
                    expression = "fixtureVideo.srcObject === fixtureStream",
                ),
            )
        }
    }

    @Test fun reopensTheSameStreamOnceOnlyWhenXboxClosedTheConnectionAndRemovedVideo() {
        val loads = AtomicInteger()
        fixture(
            loads = loads,
            script = disconnectedPlayerFixture(),
        ).use { scenario ->
            waitFor(
                scenario = scenario,
                condition = "window.fixtureReady === true && relayXboxCanReconnect()",
            )
            scenario.moveToState(
                Lifecycle.State.CREATED,
            )
            Thread.sleep(
                2000,
            )
            scenario.moveToState(
                Lifecycle.State.RESUMED,
            )
            waitFor(
                scenario = scenario,
                condition = "window.fixtureReady === true",
            )
            val deadline = System.currentTimeMillis() + 7000
            while (loads.get() < 2 && System.currentTimeMillis() < deadline) Thread.sleep(
                100,
            )
            assertEquals(
                "A lost Xbox connection should reopen its existing stream URL",
                2,
                loads.get(),
            )
            Thread.sleep(
                4000,
            )
            assertEquals(
                "Recovery must not cause a reload loop",
                2,
                loads.get(),
            )
        }
    }

    private fun disconnectedPlayerFixture(): String = """
    (async()=>{
        window.fixtureStage='fetch';
        await fetch('https://westeurope.core.gssv-play-prod.xboxlive.com/v5/sessions/cloud/play',{
            method:'POST',headers:{'content-type':'application/json','x-ms-device-info':'{"dev":{}}'},
            body:'{"settings":{"osName":"android"}}'
        });
        const pc=new RTCPeerConnection({iceServers:[]}),peer=new RTCPeerConnection({iceServers:[]});
        const gather=connection=>connection.iceGatheringState==='complete'?Promise.resolve():new Promise(resolve=>
            connection.addEventListener('icegatheringstatechange',()=>{
                if(connection.iceGatheringState==='complete')resolve();
            }));
        const control=pc.createDataChannel('control');
        window.fixtureStage='connecting';
        const opened=new Promise(resolve=>control.onopen=resolve);
        peer.ondatachannel=event=>{window.fixturePeerChannel=event.channel;};
        await pc.setLocalDescription(await pc.createOffer());await gather(pc);
        await peer.setRemoteDescription(pc.localDescription);
        await peer.setLocalDescription(await peer.createAnswer());await gather(peer);
        await pc.setRemoteDescription(peer.localDescription);await opened;
        window.fixtureStage='closing';
        const closed=new Promise(resolve=>control.onclose=resolve);
        pc.close();peer.close();await closed;
        window.fixtureStage='closed';
        window.fixtureReady=true;
    })().catch(error=>{window.fixtureError=String(error);});
    """.trimIndent()

    private fun fixture(
        loads: AtomicInteger,
        script: String,
    ): ActivityScenario<SessionActivity> {
        val scenario = ActivityScenario.launch<SessionActivity>(
            Intent(
                context,
                SessionActivity::class.java,
            )
                .putExtra(
                    SessionActivity.EXTRA_SERVICE,
                    CloudService.XBOX_CLOUD_GAMING.name,
                ),
        )
        compose.waitForIdle()
        scenario.onActivity { activity ->
            val web = web(
                activity = activity,
            )
            assertFalse(
                web.settings.mediaPlaybackRequiresUserGesture,
            )
            web.stopLoading()
            web.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest,
                ): WebResourceResponse {
                    if (request.url.host?.endsWith(
                            suffix = "xboxlive.com",
                        ) == true
                    ) {
                        return WebResourceResponse(
                            "application/json",
                            "UTF-8",
                            200,
                            "OK",
                            mapOf(
                                "Access-Control-Allow-Origin" to "https://relay-resume-fixture.xbox.com",
                                "Access-Control-Allow-Methods" to "POST, OPTIONS",
                                "Access-Control-Allow-Headers" to "content-type, x-ms-device-info",
                            ),
                            "{}".byteInputStream(),
                        )
                    }
                    if (request.isForMainFrame) loads.incrementAndGet()
                    return WebResourceResponse(
                        "text/html",
                        "UTF-8",
                        (
                            "<!doctype html><html><head></head><body><script>" +
                                "$script</script></body></html>"
                            ).byteInputStream(),
                    )
                }
            }
            web.loadUrl(
                "https://relay-resume-fixture.xbox.com/stream/fixture",
            )
        }
        return scenario
    }

    private fun web(
        activity: SessionActivity,
    ): WebView = activity.findViewById(
        R.id.player_web_view,
    )

    private fun evaluate(
        scenario: ActivityScenario<SessionActivity>,
        expression: String,
    ): String {
        val done = CountDownLatch(
            1,
        )
        var result = ""
        scenario.onActivity { activity ->
            web(
                activity = activity,
            ).evaluateJavascript(
                expression,
            ) {
                result = it
                done.countDown()
            }
        }
        assertTrue(
            "JavaScript should respond",
            done.await(
                3,
                TimeUnit.SECONDS,
            ),
        )
        return result
    }

    private fun waitFor(
        scenario: ActivityScenario<SessionActivity>,
        condition: String,
    ) {
        val deadline = System.currentTimeMillis() + 10000
        while (System.currentTimeMillis() < deadline) {
            if (evaluate(
                    scenario = scenario,
                    expression = condition,
                ) == "true"
            ) {
                return
            }
            Thread.sleep(
                100,
            )
        }
        fail(
            "Condition did not become true: $condition; fixture state: " + evaluate(
                scenario = scenario,
                expression = "JSON.stringify({url:location.href,stage:window.fixtureStage,error:window.fixtureError," +
                    "ready:window.fixtureReady,status:window.relayXboxResolutionStatus?.()," +
                    "reconnect:window.relayXboxCanReconnect?.()})",
            ),
        )
    }
}

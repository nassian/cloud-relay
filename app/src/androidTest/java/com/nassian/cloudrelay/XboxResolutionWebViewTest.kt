package com.nassian.cloudrelay

import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nassian.cloudrelay.data.DesktopBrowser
import com.nassian.cloudrelay.data.PlayerPreferences
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.XboxResolution
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

@RunWith(
    value = AndroidJUnit4::class,
)
class XboxResolutionWebViewTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test fun fixedProfilesPatchActualWebViewFetchAndRtcChannels() {
        val preferences = PlayerPreferences(
            context = instrumentation.targetContext,
        )
        val original = preferences.xboxResolution
        try {
            for ((profile, os, alias) in listOf(
                Triple(
                    first = XboxResolution.HD,
                    second = "android",
                    third = "720",
                ),
                Triple(
                    first = XboxResolution.FULL_HD,
                    second = "windows",
                    third = "1080",
                ),
                Triple(
                    first = XboxResolution.FULL_HD_HQ,
                    second = "tizen",
                    third = "1080HQ",
                ),
            )) {
                preferences.xboxResolution = profile
                // Separate origins keep the production Xbox service worker out of the fixture.
                val origin = "https://relay-fixture-${profile.id}.xbox.com"
                val done = CountDownLatch(
                    1,
                )
                val results = LinkedBlockingQueue<JSONObject>()
                val headers = LinkedBlockingQueue<JSONObject>()
                lateinit var web: WebView
                lateinit var browser: DesktopBrowser
                try {
                    instrumentation.runOnMainSync {
                        web = WebView(
                            instrumentation.targetContext,
                        )
                        browser = DesktopBrowser(
                            web = web,
                            service = CloudService.XBOX_CLOUD_GAMING,
                        )
                        web.webChromeClient = object : WebChromeClient() {
                            override fun onConsoleMessage(
                                message: ConsoleMessage,
                            ): Boolean {
                                if (message.message().startsWith(
                                        prefix = "RELAY_XBOX_FIXTURE:",
                                    )
                                ) {
                                    results.offer(
                                        JSONObject(
                                            message.message().substringAfter(
                                                delimiter = "RELAY_XBOX_FIXTURE:",
                                            ),
                                        ),
                                    )
                                    done.countDown()
                                }
                                return true
                            }
                        }
                        web.webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView,
                                request: WebResourceRequest,
                            ): WebResourceResponse {
                                val cors = mapOf(
                                    "Access-Control-Allow-Origin" to origin,
                                    "Access-Control-Allow-Methods" to "POST, OPTIONS",
                                    "Access-Control-Allow-Headers" to "authorization, content-type, x-ms-device-info",
                                )
                                if (request.url.host?.endsWith(
                                        suffix = "xboxlive.com",
                                    ) == true
                                ) {
                                    if (request.method == "POST") {
                                        val info = request.requestHeaders.entries.firstOrNull {
                                            it.key.equals(
                                                other = "x-ms-device-info",
                                                ignoreCase = true,
                                            )
                                        }?.value
                                        headers.offer(
                                            JSONObject(
                                                info ?: "{}",
                                            ),
                                        )
                                    }
                                    return WebResourceResponse(
                                        "application/json",
                                        "UTF-8",
                                        200,
                                        "OK",
                                        cors,
                                        "{}".byteInputStream(),
                                    )
                                }
                                val html = """<!doctype html><html><head></head><body><script>
                                    (async()=>{
                                      let a,b,stage='fetch';
                                      const timeout=setTimeout(()=>console.log('RELAY_XBOX_FIXTURE:'+JSON.stringify({error:'Timeout at '+stage})),10000);
                                      try {
                                        await fetch(new Request('https://westeurope.core.gssv-play-prod.xboxlive.com/v5/sessions/cloud/play',{
                                          method:'POST',headers:{'content-type':'application/json','authorization':'Bearer fixture',
                                            'x-ms-device-info':JSON.stringify({appInfo:{fixture:true},dev:{os:{name:'android'}}})},
                                          body:JSON.stringify({settings:{osName:'android',locale:'en-US'}})
                                        }));
                                        stage='peer connection';
                                        a=new RTCPeerConnection({iceServers:[]});b=new RTCPeerConnection({iceServers:[]});
                                        const gather=pc=>pc.iceGatheringState==='complete'?Promise.resolve():new Promise(r=>
                                          pc.addEventListener('icegatheringstatechange',()=>{if(pc.iceGatheringState==='complete')r();}));
                                        const received=[];
                                        b.ondatachannel=e=>{e.channel.onmessage=m=>received.push({label:e.channel.label,value:JSON.parse(m.data)});};
                                        const control=a.createDataChannel('control'),message=a.createDataChannel('message');
                                        const opened=Promise.all([control,message].map(c=>new Promise(r=>c.onopen=r)));
                                        await a.setLocalDescription(await a.createOffer());
                                        await gather(a);
                                        await b.setRemoteDescription(a.localDescription);
                                        await b.setLocalDescription(await b.createAnswer());
                                        await gather(b);
                                        await a.setRemoteDescription(b.localDescription);
                                        stage='channel open';
                                        await opened;
                                        stage='send dimensions';
                                        message.send(JSON.stringify({type:'Message',target:'/streaming/characteristics/dimensionschanged',content:'{}'}));
                                        for(let i=0;i<100 && received.length<2;i++)await new Promise(r=>setTimeout(r,25));
                                        console.log('RELAY_XBOX_FIXTURE:'+JSON.stringify({received,status:relayXboxResolutionStatus()}));
                                      } catch(e) {console.log('RELAY_XBOX_FIXTURE:'+JSON.stringify({error:e.message}));}
                                      finally {clearTimeout(timeout);a?.close();b?.close();}
                                    })();
                                </script></body></html>
                                """.trimIndent()
                                return WebResourceResponse(
                                    "text/html",
                                    "UTF-8",
                                    html.byteInputStream(),
                                )
                            }
                        }
                        web.onResume()
                        web.resumeTimers()
                        web.loadUrl(
                            origin + "/relay-resolution-fixture",
                        )
                    }
                    assertTrue(
                        "WebRTC fixture should finish for $profile",
                        done.await(
                            20,
                            TimeUnit.SECONDS,
                        ),
                    )
                    val result = results.poll(
                        1,
                        TimeUnit.SECONDS,
                    )!!
                    assertFalse(
                        result.toString(),
                        result.has(
                            "error",
                        ),
                    )
                    val info = headers.poll(
                        1,
                        TimeUnit.SECONDS,
                    )!!
                    assertTrue(
                        info.getJSONObject(
                            "appInfo",
                        ).getBoolean(
                            "fixture",
                        ),
                    )
                    assertEquals(
                        os,
                        info.getJSONObject(
                            "dev",
                        ).getJSONObject(
                            "os",
                        ).getString(
                            "name",
                        ),
                    )
                    assertEquals(
                        profile.pixels!!.width,
                        info.getJSONObject(
                            "dev",
                        ).getJSONObject(
                            "displayInfo",
                        )
                            .getJSONObject(
                                "dimensions",
                            ).getInt(
                                "widthInPixels",
                            ),
                    )
                    val received = result.getJSONArray(
                        "received",
                    )
                    assertEquals(
                        2,
                        received.length(),
                    )
                    val messages = (0 until received.length()).map {
                        received.getJSONObject(
                            it,
                        )
                    }
                    val dimensions = JSONObject(
                        messages.single {
                            it.getString(
                                "label",
                            ) == "message"
                        }
                            .getJSONObject(
                                "value",
                            ).getString(
                                "content",
                            ),
                    )
                    assertEquals(
                        profile.pixels!!.height,
                        dimensions.getInt(
                            "preferredHeight",
                        ),
                    )
                    assertEquals(
                        alias,
                        messages.single {
                            it.getString(
                                "label",
                            ) == "control"
                        }
                            .getJSONObject(
                                "value",
                            ).getString(
                                "resolutionAlias",
                            ),
                    )
                    assertTrue(
                        result.getJSONObject(
                            "status",
                        ).getBoolean(
                            "requestPatched",
                        ),
                    )
                } finally {
                    instrumentation.runOnMainSync {
                        browser.close()
                        web.destroy()
                    }
                }
            }
        } finally { preferences.xboxResolution = original }
    }
}

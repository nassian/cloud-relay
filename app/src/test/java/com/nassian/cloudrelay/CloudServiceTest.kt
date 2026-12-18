package com.nassian.cloudrelay

import com.nassian.cloudrelay.domain.CloudService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudServiceTest {
    @Test fun recognizesEachServiceWithoutCrossingProviderBoundaries() {
        for (service in CloudService.entries) assertTrue(
            service.owns(
                url = service.home,
            ),
        )
        assertTrue(
            CloudService.GEFORCE_NOW.owns(
                url = "https://PLAY.GEFORCENOW.COM/mall/",
            ),
        )
        assertFalse(
            CloudService.BOOSTEROID.owns(
                url = CloudService.GEFORCE_NOW.home,
            ),
        )
        assertFalse(
            CloudService.GEFORCE_NOW.owns(
                url = CloudService.BOOSTEROID.home,
            ),
        )
        assertFalse(
            CloudService.GEFORCE_NOW.owns(
                url = "https://login.nvidia.com/",
            ),
        )
    }

    @Test fun rejectsInsecureMalformedAndLookalikeOrigins() {
        for ((service, domain) in listOf(
            CloudService.BOOSTEROID to "boosteroid.com",
            CloudService.GEFORCE_NOW to "geforcenow.com",
            CloudService.XBOX_CLOUD_GAMING to "xbox.com",
        )) {
            for (url in listOf(
                null,
                "",
                "not a URL",
                "http://$domain/",
                "https://$domain.evil.com/",
                "https://$domain@evil.com/",
                "javascript:alert(1)",
                "file:///$domain",
            )) {
                assertFalse(
                    "$service must reject $url",
                    service.owns(
                        url = url,
                    ),
                )
            }
        }
    }

    @Test fun boosteroidPatchesOnlyApplyToItsStreamingPath() {
        val stream = "https://cloud.boosteroid.com/static/streaming/streaming.html"
        assertTrue(
            CloudService.BOOSTEROID.isBoosteroidStream(
                url = stream,
            ),
        )
        assertFalse(
            CloudService.BOOSTEROID.isBoosteroidStream(
                url = "https://cloud.boosteroid.com/auth/start",
            ),
        )
        assertFalse(
            CloudService.GEFORCE_NOW.isBoosteroidStream(
                url = stream,
            ),
        )
    }

    @Test fun xboxAcceptsCurrentAndLegacyPlayerHostsButRejectsAuthenticationHosts() {
        val xbox = CloudService.XBOX_CLOUD_GAMING
        assertTrue(
            xbox.owns(
                url = "https://play.xbox.com/",
            ),
        )
        assertTrue(
            xbox.owns(
                url = "https://www.xbox.com/en-US/play",
            ),
        )
        assertFalse(
            xbox.owns(
                url = "https://login.live.com/",
            ),
        )
        assertFalse(
            xbox.owns(
                url = "https://login.microsoftonline.com/",
            ),
        )
        assertFalse(
            xbox.owns(
                url = CloudService.GEFORCE_NOW.home,
            ),
        )
        assertFalse(
            xbox.owns(
                url = CloudService.BOOSTEROID.home,
            ),
        )
        assertFalse(
            CloudService.GEFORCE_NOW.owns(
                url = xbox.home,
            ),
        )
        assertFalse(
            CloudService.BOOSTEROID.owns(
                url = xbox.home,
            ),
        )
        assertFalse(
            xbox.isBoosteroidStream(
                url = "https://play.xbox.com/static/streaming/",
            ),
        )
        assertEquals(
            xbox,
            CloudService.fromId(
                id = xbox.name,
            ),
        )
    }

    @Test fun restoresOnlyKnownServiceIds() {
        assertEquals(
            CloudService.GEFORCE_NOW,
            CloudService.fromId(
                id = "GEFORCE_NOW",
            ),
        )
        assertNull(
            CloudService.fromId(
                id = "unknown",
            ),
        )
        assertNull(
            CloudService.fromId(
                id = null,
            ),
        )
    }
}

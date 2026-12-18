package com.nassian.cloudrelay

import com.nassian.cloudrelay.domain.Pixels
import com.nassian.cloudrelay.domain.XboxResolution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class XboxResolutionTest {
    @Test fun defaultsToFullHdAndRestoresOnlySupportedProfiles() {
        assertEquals(
            XboxResolution.FULL_HD,
            XboxResolution.fromId(
                id = null,
            ),
        )
        assertEquals(
            XboxResolution.FULL_HD,
            XboxResolution.fromId(
                id = "unknown",
            ),
        )
        for (profile in XboxResolution.entries) assertEquals(
            profile,
            XboxResolution.fromId(
                id = profile.id,
            ),
        )
    }

    @Test fun profilesUseSupportedSixteenByNineDimensions() {
        assertNull(
            XboxResolution.AUTOMATIC.pixels,
        )
        assertEquals(
            Pixels(
                width = 1280,
                height = 720,
            ),
            XboxResolution.HD.pixels,
        )
        assertEquals(
            Pixels(
                width = 1920,
                height = 1080,
            ),
            XboxResolution.FULL_HD.pixels,
        )
        assertEquals(
            XboxResolution.FULL_HD.pixels,
            XboxResolution.FULL_HD_HQ.pixels,
        )
    }
}

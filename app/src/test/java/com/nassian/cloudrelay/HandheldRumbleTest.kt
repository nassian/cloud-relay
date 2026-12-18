package com.nassian.cloudrelay

import com.nassian.cloudrelay.domain.HandheldRumble
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HandheldRumbleTest {
    @Test fun odinAndXboxControlModesUseTheHandheldMotor() {
        for (productId in listOf(
            0x0111,
            0x0112,
        )) {
            assertTrue(
                HandheldRumble.usesSystemVibrator(
                    manufacturer = "AYN",
                    model = "Odin2 Portal",
                    vendorId = 0x2020,
                    productId = productId,
                ),
            )
        }
    }

    @Test fun externalXboxControllersDoNotVibrateTheHandheld() {
        assertFalse(
            HandheldRumble.usesSystemVibrator(
                manufacturer = "AYN",
                model = "Odin2 Portal",
                vendorId = 0x045e,
                productId = 0x0b13,
            ),
        )
    }

    @Test fun matchingControllerIdsDoNotEnablePhoneVibration() {
        assertFalse(
            HandheldRumble.usesSystemVibrator(
                manufacturer = "Example",
                model = "Phone",
                vendorId = 0x2020,
                productId = 0x0112,
            ),
        )
    }

    @Test fun unrelatedAynControllersDoNotUseTheSystemMotor() {
        assertFalse(
            HandheldRumble.usesSystemVibrator(
                manufacturer = "AYN",
                model = "Odin2 Portal",
                vendorId = 0x2020,
                productId = 0x0001,
            ),
        )
        assertFalse(
            HandheldRumble.usesSystemVibrator(
                manufacturer = "AYN",
                model = "Other device",
                vendorId = 0x2020,
                productId = 0x0112,
            ),
        )
    }
}

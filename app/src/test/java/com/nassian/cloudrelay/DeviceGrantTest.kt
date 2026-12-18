package com.nassian.cloudrelay

import com.nassian.cloudrelay.data.GeForceAuthentication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceGrantTest {
    private val valid = "grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Adevice_code" +
        "&client_id=client&device_code=opaque%2Bcode%3D"

    @Test fun preservesOpaqueCodeAndAcceptsOnlyDeviceGrant() {
        assertEquals(
            valid,
            GeForceAuthentication.deviceTokenBody(
                value = valid,
            ),
        )
        assertNull(
            GeForceAuthentication.deviceTokenBody(
                value = valid.replace(
                    oldValue = "device_code&client_id",
                    newValue = "refresh_token&client_id",
                ),
            ),
        )
        assertNull(
            GeForceAuthentication.deviceTokenBody(
                value = "grant_type=authorization_code&client_id=client&device_code=code",
            ),
        )
    }

    @Test fun rejectsExtraMissingAndDuplicateFields() {
        assertNull(
            GeForceAuthentication.deviceTokenBody(
                value = "$valid&url=https%3A%2F%2Fexample.com",
            ),
        )
        assertNull(
            GeForceAuthentication.deviceTokenBody(
                value = "grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Adevice_code" +
                    "&client_id=client&client_id=other",
            ),
        )
        assertNull(
            GeForceAuthentication.deviceTokenBody(
                value = "grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Adevice_code" +
                    "&client_id=client&device_code=",
            ),
        )
        assertNull(
            GeForceAuthentication.deviceTokenBody(
                value = "$valid&client_secret=secret",
            ),
        )
    }

    @Test fun rejectsMalformedAndOversizedInput() {
        assertNull(
            GeForceAuthentication.deviceTokenBody(
                value = valid.replace(
                    oldValue = "opaque%2Bcode%3D",
                    newValue = "%GG",
                ),
            ),
        )
        assertNull(
            GeForceAuthentication.deviceTokenBody(
                value = valid + "x".repeat(
                    n = 8192,
                ),
            ),
        )
    }
}

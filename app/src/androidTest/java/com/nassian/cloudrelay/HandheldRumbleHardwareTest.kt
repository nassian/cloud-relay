package com.nassian.cloudrelay

import android.os.Build
import android.os.ParcelFileDescriptor
import android.view.InputDevice
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nassian.cloudrelay.data.ControllerRumble
import com.nassian.cloudrelay.domain.HandheldRumble
import com.nassian.cloudrelay.ui.HomeActivity
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(
    value = AndroidJUnit4::class,
)
class HandheldRumbleHardwareTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test fun integratedControllerStartsTimesOutAndCancelsTheSystemMotor() {
        assumeTrue(
            InstrumentationRegistry.getArguments().getString(
                "hardwareRumble",
            ) == "true",
        )
        val pad = InputDevice.getDeviceIds().asList().mapNotNull(
            transform = InputDevice::getDevice,
        ).firstOrNull {
            it.supportsSource(
                InputDevice.SOURCE_GAMEPAD,
            ) && HandheldRumble.usesSystemVibrator(
                manufacturer = Build.MANUFACTURER,
                model = Build.MODEL,
                vendorId = it.vendorId,
                productId = it.productId,
            )
        }
        assumeTrue(
            "No supported integrated handheld gamepad is connected",
            pad != null,
        )
        ActivityScenario.launch(
            HomeActivity::class.java,
        ).use {
            val controller = ControllerRumble(
                context = instrumentation.targetContext,
            )
            try {
                pulse(
                    controller = controller,
                    pad = pad!!,
                    duration = 800,
                )
                awaitMotor(
                    vibrating = true,
                )
                awaitMotor(
                    vibrating = false,
                )
                checkCancellation(
                    controller = controller,
                    pad = pad,
                )
            } finally {
                instrumentation.runOnMainSync { controller.stop() }
            }
        }
    }

    private fun checkCancellation(
        controller: ControllerRumble,
        pad: InputDevice,
    ) {
        pulse(
            controller = controller,
            pad = pad,
            duration = 5000,
        )
        awaitMotor(
            vibrating = true,
        )
        pulse(
            controller = controller,
            pad = pad,
            duration = 5000,
            level = 0,
        )
        awaitMotor(
            vibrating = false,
        )
        pulse(
            controller = controller,
            pad = pad,
            duration = 5000,
        )
        awaitMotor(
            vibrating = true,
        )
        instrumentation.runOnMainSync { controller.stop() }
        awaitMotor(
            vibrating = false,
        )
    }

    private fun pulse(
        controller: ControllerRumble,
        pad: InputDevice,
        duration: Long,
        level: Int = 65535,
    ) {
        val effect = JSONObject().put(
            "index",
            pad.controllerNumber - 1,
        ).put(
            "name",
            "Fixture (Vendor: %04x Product: %04x)".format(
                pad.vendorId,
                pad.productId,
            ),
        ).put(
            "left",
            level,
        ).put(
            "right",
            level,
        ).put(
            "duration",
            duration,
        )
        instrumentation.runOnMainSync {
            assertTrue(
                "The integrated controller's rumble request must reach its motor",
                controller.receive(
                    json = effect,
                ),
            )
        }
    }

    private fun awaitMotor(
        vibrating: Boolean,
    ) {
        val deadline = android.os.SystemClock.elapsedRealtime() + 2500
        var state = ""
        while (android.os.SystemClock.elapsedRealtime() < deadline) {
            state = ParcelFileDescriptor.AutoCloseInputStream(
                instrumentation.uiAutomation.executeShellCommand(
                    "dumpsys vibrator_manager",
                ),
            ).bufferedReader().use { it.readText() }
            val active = state.substringBefore(
                delimiter = "Previous vibrations",
            )
            val owned = active.contains(
                other = "opPkg: ${instrumentation.targetContext.packageName}",
            )
            if (state.contains(
                    other = "mIsVibrating=$vibrating",
                ) && (!vibrating || owned)
            ) {
                return
            }
            Thread.sleep(
                25,
            )
        }
        fail(
            "Expected handheld motor vibrating=$vibrating: $state",
        )
    }
}

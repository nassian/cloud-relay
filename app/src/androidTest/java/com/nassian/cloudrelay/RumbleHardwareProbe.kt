package com.nassian.cloudrelay

import android.os.Build
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.util.Log
import android.view.InputDevice
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(
    value = AndroidJUnit4::class,
)
class RumbleHardwareProbe {
    @Test fun compareControllerOutput() {
        // Explicit opt-in because this test physically activates connected hardware.
        assumeTrue(
            androidx.test.platform.app.InstrumentationRegistry.getArguments().getString(
                "hardwareRumble",
            ) == "true",
        )
        assumeTrue(
            Build.VERSION.SDK_INT >= 31,
        )
        val pad = InputDevice.getDeviceIds().asList().mapNotNull(
            transform = InputDevice::getDevice,
        )
            .firstOrNull {
                it.supportsSource(
                    InputDevice.SOURCE_GAMEPAD,
                ) && it.vibratorManager.vibratorIds.isNotEmpty()
            }
        assumeTrue(
            "No controller-attached vibration motor is connected",
            pad != null,
        )
        val manager = pad!!.vibratorManager
        Log.i(
            "RelayRumbleTest",
            "Controller motor IDs: " + manager.vibratorIds.contentToString(),
        )
        val effect = VibrationEffect.createOneShot(
            1000,
            255,
        )
        try {
            manager.vibrate(
                CombinedVibration.createParallel(
                    effect,
                ),
            )
            Thread.sleep(
                2000,
            )
            for (id in manager.vibratorIds) {
                manager.getVibrator(
                    id,
                ).vibrate(
                    effect,
                )
                Thread.sleep(
                    1500,
                )
            }
        } finally { manager.cancel() }
    }
}

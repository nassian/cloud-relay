package com.nassian.cloudrelay.data

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.InputDevice
import com.nassian.cloudrelay.domain.HandheldRumble
import com.nassian.cloudrelay.domain.Rumble
import org.json.JSONObject

class ControllerRumble(
    context: Context,
) {
    private class Motor(
        val vibrator: Vibrator,
        val timeout: Runnable,
    ) {
        var amplitude = 0
        var lastUpdate = 0L
    }

    private val handler = Handler(
        Looper.getMainLooper(),
    )
    private val vibrating = mutableMapOf<Int, Motor>()
    private val systemVibrator = if (Build.VERSION.SDK_INT >= 31) {
        context.getSystemService(
            VibratorManager::class.java,
        )?.defaultVibrator
    } else {
        context.getSystemService(
            Vibrator::class.java,
        )
    }
    private val identity = Regex(
        pattern = """Vendor:\s*([0-9a-f]{4})\s+Product:\s*([0-9a-f]{4})""",
        option = RegexOption.IGNORE_CASE,
    )

    private fun controllers() = InputDevice.getDeviceIds().asList().mapNotNull(
        transform = InputDevice::getDevice,
    )
        .filter {
            it.supportsSource(
                InputDevice.SOURCE_GAMEPAD,
            ) || it.supportsSource(
                InputDevice.SOURCE_JOYSTICK,
            )
        }

    fun receive(
        json: JSONObject,
    ): Boolean {
        val effect = Rumble.fromStream(
            left = json.optInt(
                "left",
                -1,
            ),
            right = json.optInt(
                "right",
                -1,
            ),
        ) ?: return false
        val index = json.optInt(
            "index",
            -1,
        )
        if (index !in 0..31) return false
        val name = json.optString(
            "name",
        )
        val ids = identity.find(
            input = name,
        )
        val candidates = controllers().filter {
            ids == null || (
                it.vendorId == ids.groupValues[1].toInt(
                    radix = 16,
                ) && it.productId == ids.groupValues[2].toInt(
                    radix = 16,
                )
                )
        }
        val device = candidates.singleOrNull()
            ?: candidates.singleOrNull { it.controllerNumber == index + 1 }
            ?: return false
        // Boosteroid sends no duration and refreshes active rumble; GeForce NOW
        // and Xbox send Gamepad API effects with durations renewed while active.
        val duration = if (json.has(
                "duration",
            )
        ) {
            json.optLong(
                "duration",
                5000,
            ).coerceIn(
                minimumValue = 1,
                maximumValue = 5000,
            )
        } else {
            5000
        }
        return apply(
            device = device,
            rumble = effect,
            timeoutMs = duration,
        )
    }

    fun test(): String {
        val device = controllers().firstOrNull {
            apply(
                device = it,
                rumble = Rumble(
                    strong = 255,
                    weak = 255,
                ),
                timeoutMs = 900,
            )
        }
        return device?.let { "Test pulse sent to " + it.name } ?: "No controller vibration motor available"
    }

    @Suppress(
        "DEPRECATION",
    )
    private fun vibrator(
        device: InputDevice,
    ): Vibrator? {
        val controllerVibrator = device.vibrator
        // Prefer a controller's own motor, including external controllers on a handheld.
        return if (controllerVibrator.hasVibrator()) {
            controllerVibrator
        } else if (HandheldRumble.usesSystemVibrator(
                manufacturer = Build.MANUFACTURER,
                model = Build.MODEL,
                vendorId = device.vendorId,
                productId = device.productId,
            )
        ) {
            systemVibrator?.takeIf { it.hasVibrator() }
        } else {
            null
        }
    }

    // Keep the vibrator handle so later packets, lifecycle cleanup and the watchdog
    // cancel the same token, including when using the handheld's system motor.
    private fun apply(
        device: InputDevice,
        rumble: Rumble,
        timeoutMs: Long = 5000,
    ): Boolean {
        if (rumble.stopped) {
            stop(
                id = device.id,
            )
            return true
        }
        val vibrator = vibrator(
            device = device,
        ) ?: return false
        val motor = vibrating.getOrPut(
            key = device.id,
        ) {
            Motor(
                vibrator = vibrator,
                timeout = Runnable {
                    stop(
                        id = device.id,
                    )
                },
            )
        }
        val amplitude = maxOf(
            a = 16,
            b = rumble.strong,
            c = rumble.weak,
        )
        val now = SystemClock.elapsedRealtime()
        if (motor.amplitude != amplitude || now - motor.lastUpdate >= 1000) {
            vibrate(
                vibrator = motor.vibrator,
                amplitude = amplitude,
            )
            motor.amplitude = amplitude
            motor.lastUpdate = now
        }
        handler.removeCallbacks(
            motor.timeout,
        )
        handler.postDelayed(
            motor.timeout,
            timeoutMs,
        )
        return true
    }

    private fun vibrate(
        vibrator: Vibrator,
        amplitude: Int,
    ) {
        val effect = VibrationEffect.createWaveform(
            longArrayOf(
                0,
                100,
            ),
            intArrayOf(
                0,
                amplitude,
            ),
            1,
        )
        if (Build.VERSION.SDK_INT >= 33) {
            vibrator.vibrate(
                effect,
                VibrationAttributes.createForUsage(
                    VibrationAttributes.USAGE_MEDIA,
                ),
            )
        } else {
            vibrator.vibrate(
                effect,
                AudioAttributes.Builder().setUsage(
                    AudioAttributes.USAGE_MEDIA,
                ).build(),
            )
        }
    }

    private fun stop(
        id: Int,
    ) {
        val motor = vibrating.remove(
            key = id,
        ) ?: return
        handler.removeCallbacks(
            motor.timeout,
        )
        motor.vibrator.cancel()
    }

    fun stop() = vibrating.keys.toList().forEach(
        ::stop,
    )
}

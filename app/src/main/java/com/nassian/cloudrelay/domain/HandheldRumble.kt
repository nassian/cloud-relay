package com.nassian.cloudrelay.domain

/** Odin 2's integrated gamepad has no InputDevice motor; its motors use the system vibrator. */
object HandheldRumble {
    fun usesSystemVibrator(
        manufacturer: String,
        model: String,
        vendorId: Int,
        productId: Int,
    ): Boolean = manufacturer.equals(
        other = "AYN",
        ignoreCase = true,
    ) && model.startsWith(
        prefix = "Odin2",
        ignoreCase = true,
    ) && vendorId == 0x2020 && productId in setOf(
        0x0111,
        0x0112,
    )
}

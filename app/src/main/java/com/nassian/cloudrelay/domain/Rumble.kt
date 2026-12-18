package com.nassian.cloudrelay.domain

import kotlin.math.roundToInt

/** Boosteroid sends unsigned 16-bit motor levels. Android effects use 0..255. */
data class Rumble(
    val strong: Int,
    val weak: Int,
) {
    val stopped get() = strong == 0 && weak == 0
    companion object {
        fun fromStream(
            left: Int,
            right: Int,
        ): Rumble? {
            if (left !in 0..65535 || right !in 0..65535) return null
            fun amplitude(
                value: Int,
            ) = if (value == 0) {
                0
            } else {
                (value / 257.0).roundToInt().coerceAtLeast(
                    minimumValue = 1,
                )
            }
            return Rumble(
                strong = amplitude(
                    value = left,
                ),
                weak = amplitude(
                    value = right,
                ),
            )
        }
    }
}

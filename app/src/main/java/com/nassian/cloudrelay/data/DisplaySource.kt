package com.nassian.cloudrelay.data

import android.view.Display
import android.view.Surface
import com.nassian.cloudrelay.domain.Pixels

object DisplaySource {
    fun size(
        display: Display,
    ): Pixels {
        val mode = display.mode
        val rotated = display.rotation == Surface.ROTATION_90 || display.rotation == Surface.ROTATION_270
        return if (rotated) {
            Pixels(
                width = mode.physicalHeight,
                height = mode.physicalWidth,
            )
        } else {
            Pixels(
                width = mode.physicalWidth,
                height = mode.physicalHeight,
            )
        }
    }
}

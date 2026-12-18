package com.nassian.cloudrelay.data

import com.nassian.cloudrelay.domain.Pixels
import com.nassian.cloudrelay.domain.StreamSample
import org.json.JSONObject

object StreamSamples {
    fun parse(
        json: String?,
    ): StreamSample? {
        val obj = runCatching {
            JSONObject(
                json.orEmpty(),
            )
        }.getOrNull() ?: return null
        val w = obj.optInt(
            "width",
        )
        val h = obj.optInt(
            "height",
        )
        if (w <= 0 || h <= 0) return null
        return StreamSample(
            received = Pixels(
                width = w,
                height = h,
            ),
            fps = obj.optDouble(
                "fps",
            ).takeIf { it.isFinite() && it >= 0 },
        )
    }
}

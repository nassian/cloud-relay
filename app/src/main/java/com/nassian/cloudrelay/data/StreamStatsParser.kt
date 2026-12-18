package com.nassian.cloudrelay.data

import com.nassian.cloudrelay.domain.Pixels
import com.nassian.cloudrelay.domain.StreamStats
import org.json.JSONObject

object StreamStatsParser {
    fun parse(
        json: String?,
    ): StreamStats? {
        val obj = runCatching {
            JSONObject(
                json.orEmpty(),
            )
        }.getOrNull() ?: return null
        val width = obj.optInt(
            "width",
        )
        val height = obj.optInt(
            "height",
        )
        if (width <= 0 || height <= 0) return null
        return StreamStats(
            resolution = Pixels(
                width = width,
                height = height,
            ),
            fps = obj.metric(
                key = "fps",
            ),
            bitrateKbps = obj.metric(
                key = "bitrateKbps",
            ),
            rttMs = obj.metric(
                key = "rttMs",
            ),
            packetLossPercent = obj.metric(
                key = "packetLoss",
            )?.coerceAtMost(
                maximumValue = 100.0,
            ),
            codec = obj.optString(
                "codec",
            ).takeIf { it.isNotBlank() && it != "null" && it.length <= 16 },
        )
    }

    private fun JSONObject.metric(
        key: String,
    ): Double? = optDouble(
        key,
    ).takeIf { it.isFinite() && it >= 0 }
}

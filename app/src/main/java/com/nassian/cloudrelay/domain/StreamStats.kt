package com.nassian.cloudrelay.domain

/** One reading of the live stream; any metric the provider's WebRTC stack does not report is null. */
data class StreamStats(
    val resolution: Pixels,
    val fps: Double? = null,
    val bitrateKbps: Double? = null,
    val rttMs: Double? = null,
    val packetLossPercent: Double? = null,
    val codec: String? = null,
)

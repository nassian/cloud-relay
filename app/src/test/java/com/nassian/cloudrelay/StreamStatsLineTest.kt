package com.nassian.cloudrelay

import com.nassian.cloudrelay.domain.Pixels
import com.nassian.cloudrelay.domain.StreamStats
import com.nassian.cloudrelay.ui.session.streamStatsLine
import org.junit.Assert.assertEquals
import org.junit.Test

class StreamStatsLineTest {
    private val hd = Pixels(
        width = 1920,
        height = 1080,
    )

    @Test fun formatsEveryReportedMetric() {
        assertEquals(
            "1920×1080 · 60 fps · 24.3 Mbps · 31 ms · 0.2% loss · H264",
            streamStatsLine(
                stats = StreamStats(
                    resolution = hd,
                    fps = 59.8,
                    bitrateKbps = 24_300.0,
                    rttMs = 31.2,
                    packetLossPercent = .2,
                    codec = "h264",
                ),
            ),
        )
    }

    @Test fun omitsMissingMetricsAndUsesKbpsForLowBitrates() {
        assertEquals(
            "1920×1080 · 850 kbps",
            streamStatsLine(
                stats = StreamStats(
                    resolution = hd,
                    bitrateKbps = 850.0,
                ),
            ),
        )
        assertEquals(
            "No active video",
            streamStatsLine(
                stats = null,
            ),
        )
    }
}

package com.nassian.cloudrelay.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nassian.cloudrelay.domain.Pixels
import com.nassian.cloudrelay.domain.StreamStats
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme
import java.util.Locale
import kotlin.math.roundToInt

/** A one-line, non-interactive stats readout near the top-left corner; touches pass through. */
@Composable
fun StreamStatsStripe(
    stats: StreamStats?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize().windowInsetsPadding(
            insets = WindowInsets.systemBars.union(
                insets = WindowInsets.displayCutout.only(
                    sides = WindowInsetsSides.Top,
                ),
            ),
        ),
    ) {
        Text(
            text = streamStatsLine(
                stats = stats,
            ),
            color = Color.White.copy(
                alpha = .9f,
            ),
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                lineHeight = 12.sp,
            ),
            maxLines = 1,
            modifier = Modifier.align(
                alignment = AbsoluteAlignment.TopLeft,
            ).padding(
                // Clear the rounded display corner; the menu tab sits below this line.
                start = 28.dp,
                top = 4.dp,
            ).background(
                color = Color.Black.copy(
                    alpha = .45f,
                ),
                shape = RoundedCornerShape(
                    size = 4.dp,
                ),
            ).padding(
                horizontal = 6.dp,
                vertical = 1.dp,
            ).testTag(
                tag = "stream-stats",
            ),
        )
    }
}

fun streamStatsLine(
    stats: StreamStats?,
): String {
    if (stats == null) return "No active video"
    val parts = mutableListOf(
        "${stats.resolution.width}×${stats.resolution.height}",
    )
    stats.fps?.let {
        parts.add(
            element = "${it.roundToInt()} fps",
        )
    }
    stats.bitrateKbps?.let {
        parts.add(
            element = if (it >= 1000) {
                String.format(
                    Locale.US,
                    "%.1f Mbps",
                    it / 1000,
                )
            } else {
                "${it.roundToInt()} kbps"
            },
        )
    }
    stats.rttMs?.let {
        parts.add(
            element = "${it.roundToInt()} ms",
        )
    }
    stats.packetLossPercent?.let {
        parts.add(
            element = String.format(
                Locale.US,
                "%.1f%% loss",
                it,
            ),
        )
    }
    stats.codec?.let {
        parts.add(
            element = it.uppercase(
                locale = Locale.US,
            ),
        )
    }
    return parts.joinToString(
        separator = " · ",
    )
}

@Preview(
    name = "Full stream stats",
    showBackground = true,
    backgroundColor = 0xFF2A4A3A,
    widthDp = 800,
    heightDp = 120,
)
@Composable
private fun StreamStatsStripePreview() {
    CloudRelayTheme {
        StreamStatsStripe(
            stats = StreamStats(
                resolution = Pixels(
                    width = 1920,
                    height = 1080,
                ),
                fps = 59.8,
                bitrateKbps = 24_300.0,
                rttMs = 31.0,
                packetLossPercent = .2,
                codec = "H264",
            ),
        )
    }
}

@Preview(
    name = "Video only stats",
    showBackground = true,
    backgroundColor = 0xFF2A4A3A,
    widthDp = 393,
    heightDp = 120,
)
@Composable
private fun VideoOnlyStreamStatsPreview() {
    CloudRelayTheme {
        StreamStatsStripe(
            stats = StreamStats(
                resolution = Pixels(
                    width = 1280,
                    height = 720,
                ),
                fps = 30.0,
            ),
        )
    }
}

@Preview(
    name = "No video stats",
    showBackground = true,
    backgroundColor = 0xFF2A4A3A,
    widthDp = 393,
    heightDp = 120,
)
@Composable
private fun NoVideoStreamStatsPreview() {
    CloudRelayTheme {
        StreamStatsStripe(
            stats = null,
        )
    }
}

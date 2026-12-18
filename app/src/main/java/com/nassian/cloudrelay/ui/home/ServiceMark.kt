package com.nassian.cloudrelay.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nassian.cloudrelay.domain.CloudService

@Composable
fun ServiceMark(
    service: CloudService,
    modifier: Modifier = Modifier,
) {
    val accent = service.accent
    Canvas(
        modifier = modifier.size(
            size = 36.dp,
        ),
    ) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(
            width = w * .055f,
        )
        drawRoundRect(
            color = accent.copy(
                alpha = .1f,
            ),
            cornerRadius = CornerRadius(
                x = w * .3f,
            ),
        )
        when (service) {
            CloudService.XBOX_CLOUD_GAMING -> {
                drawCircle(
                    color = accent,
                    radius = w * .3f,
                    center = Offset(
                        x = w * .5f,
                        y = h * .5f,
                    ),
                    style = stroke,
                )
                drawLine(
                    color = accent,
                    start = Offset(
                        x = w * .3f,
                        y = h * .28f,
                    ),
                    end = Offset(
                        x = w * .7f,
                        y = h * .72f,
                    ),
                    strokeWidth = stroke.width,
                )
                drawLine(
                    color = accent,
                    start = Offset(
                        x = w * .7f,
                        y = h * .28f,
                    ),
                    end = Offset(
                        x = w * .3f,
                        y = h * .72f,
                    ),
                    strokeWidth = stroke.width,
                )
            }
            CloudService.GEFORCE_NOW -> {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(
                        x = w * .23f,
                        y = h * .27f,
                    ),
                    size = androidx.compose.ui.geometry.Size(
                        width = w * .54f,
                        height = h * .41f,
                    ),
                    cornerRadius = CornerRadius(
                        x = w * .07f,
                    ),
                    style = stroke,
                )
                drawLine(
                    color = accent,
                    start = Offset(
                        x = w * .4f,
                        y = h * .78f,
                    ),
                    end = Offset(
                        x = w * .6f,
                        y = h * .78f,
                    ),
                    strokeWidth = stroke.width,
                )
                drawLine(
                    color = accent,
                    start = Offset(
                        x = w * .5f,
                        y = h * .68f,
                    ),
                    end = Offset(
                        x = w * .5f,
                        y = h * .78f,
                    ),
                    strokeWidth = stroke.width,
                )
            }
            CloudService.BOOSTEROID -> {
                val pad = Path().apply {
                    moveTo(
                        x = w * .29f,
                        y = h * .31f,
                    )
                    lineTo(
                        x = w * .71f,
                        y = h * .31f,
                    )
                    cubicTo(
                        x1 = w * .82f,
                        y1 = h * .31f,
                        x2 = w * .85f,
                        y2 = h * .73f,
                        x3 = w * .73f,
                        y3 = h * .73f,
                    )
                    lineTo(
                        x = w * .6f,
                        y = h * .6f,
                    )
                    lineTo(
                        x = w * .4f,
                        y = h * .6f,
                    )
                    lineTo(
                        x = w * .27f,
                        y = h * .73f,
                    )
                    cubicTo(
                        x1 = w * .15f,
                        y1 = h * .73f,
                        x2 = w * .18f,
                        y2 = h * .31f,
                        x3 = w * .29f,
                        y3 = h * .31f,
                    )
                    close()
                }
                drawPath(
                    path = pad,
                    color = accent,
                    style = stroke,
                )
                drawLine(
                    color = accent,
                    start = Offset(
                        x = w * .27f,
                        y = h * .45f,
                    ),
                    end = Offset(
                        x = w * .43f,
                        y = h * .45f,
                    ),
                    strokeWidth = stroke.width,
                )
                drawLine(
                    color = accent,
                    start = Offset(
                        x = w * .35f,
                        y = h * .37f,
                    ),
                    end = Offset(
                        x = w * .35f,
                        y = h * .53f,
                    ),
                    strokeWidth = stroke.width,
                )
                drawCircle(
                    color = accent,
                    radius = w * .035f,
                    center = Offset(
                        x = w * .64f,
                        y = h * .42f,
                    ),
                )
                drawCircle(
                    color = accent,
                    radius = w * .035f,
                    center = Offset(
                        x = w * .73f,
                        y = h * .5f,
                    ),
                )
            }
        }
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFF0A0F11,
)
@Composable
private fun ServiceMarksPreview() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(
            space = 12.dp,
        ),
    ) {
        CloudService.entries.forEach {
            ServiceMark(
                service = it,
            )
        }
    }
}

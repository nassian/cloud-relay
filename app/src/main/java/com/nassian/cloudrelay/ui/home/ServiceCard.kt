package com.nassian.cloudrelay.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.ui.onControllerClick
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme
import com.nassian.cloudrelay.ui.theme.RelayBlue
import com.nassian.cloudrelay.ui.theme.RelayGreen
import com.nassian.cloudrelay.ui.theme.RelayInk
import com.nassian.cloudrelay.ui.theme.RelayMuted

internal val CloudService.accent: Color get() = when (this) {
    CloudService.GEFORCE_NOW -> RelayGreen
    CloudService.BOOSTEROID -> RelayBlue
    CloudService.XBOX_CLOUD_GAMING -> Color(
        color = 0xFF87DE97,
    )
}

@Composable
fun ServiceCard(
    service: CloudService,
    recent: Boolean,
    wide: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = service.accent
    var focused by remember {
        mutableStateOf(
            value = false,
        )
    }
    val brand = when (service) {
        CloudService.GEFORCE_NOW -> "NVIDIA"
        CloudService.BOOSTEROID -> "BOOSTEROID"
        CloudService.XBOX_CLOUD_GAMING -> "XBOX"
    }
    val account = when (service) {
        CloudService.GEFORCE_NOW -> "NVIDIA"
        CloudService.BOOSTEROID -> "Boosteroid"
        CloudService.XBOX_CLOUD_GAMING -> "Microsoft"
    }
    Card(
        onClick = onClick,
        modifier = modifier
            .testTag(
                tag = service.name,
            )
            .semantics(
                mergeDescendants = true,
            ) {
                role = Role.Button
                contentDescription = "Open ${service.title}" + if (recent) ". Recently used" else ""
            }
            .onFocusChanged { focused = it.isFocused }
            .onControllerClick(
                onClick = onClick,
            ),
        shape = RoundedCornerShape(
            size = 26.dp,
        ),
        colors = CardDefaults.cardColors(
            containerColor = Color(
                color = 0xFF141C20,
            ),
        ),
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = accent.copy(
                alpha = if (focused) 1f else .22f,
            ),
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().then(
                other = if (wide) Modifier.fillMaxHeight() else Modifier,
            ).heightIn(
                min = if (wide) 226.dp else 188.dp,
            )
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(
                                    alpha = .27f,
                                ),
                                Color.Transparent,
                            ),
                            center = Offset(
                                x = size.width,
                                y = 0f,
                            ),
                            radius = size.height * 1.15f,
                        ),
                    )
                    repeat(
                        times = 4,
                    ) { i ->
                        drawCircle(
                            color = accent.copy(
                                alpha = .06f,
                            ),
                            radius = (64 + i * 30).dp.toPx(),
                            center = Offset(
                                x = size.width + 15.dp.toPx(),
                                y = 25.dp.toPx(),
                            ),
                            style = Stroke(
                                width = 1.dp.toPx(),
                            ),
                        )
                    }
                }.padding(
                    horizontal = 24.dp,
                    vertical = if (wide) 16.dp else 22.dp,
                ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = brand,
                    modifier = Modifier.weight(
                        weight = 1f,
                    ),
                    color = accent,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                )
                if (recent) {
                    Text(
                        text = "RECENT",
                        modifier = Modifier.background(
                            color = Color.White.copy(
                                alpha = .12f,
                            ),
                            shape = RoundedCornerShape(
                                size = 20.dp,
                            ),
                        ).padding(
                            horizontal = 8.dp,
                            vertical = 5.dp,
                        ),
                        fontSize = 8.sp,
                        letterSpacing = .7.sp,
                    )
                }
            }
            if (wide) {
                Spacer(
                    modifier = Modifier.height(
                        height = 14.dp,
                    ),
                )
                ServiceMark(
                    service = service,
                )
            }
            Spacer(
                modifier = Modifier.height(
                    height = 20.dp,
                ),
            )
            Text(
                text = service.title,
                color = RelayInk,
                fontSize = if (wide) 25.sp else 29.sp,
                letterSpacing = (-.8).sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(
                modifier = Modifier.height(
                    height = 6.dp,
                ),
            )
            Text(
                text = "Sign in with your $account account",
                color = RelayMuted,
                fontSize = 11.sp,
            )
            Spacer(
                modifier = Modifier.weight(
                    weight = 1f,
                ).heightIn(
                    min = 12.dp,
                ),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Let's play",
                    modifier = Modifier.weight(
                        weight = 1f,
                    ),
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "→",
                    color = accent,
                    fontSize = 23.sp,
                )
            }
        }
    }
}

@Preview(
    showBackground = true,
    widthDp = 360,
)
@Composable
private fun RecentServiceCardPreview() {
    CloudRelayTheme {
        ServiceCard(
            service = CloudService.GEFORCE_NOW,
            recent = true,
            wide = false,
            onClick = {},
        )
    }
}

@Preview(
    showBackground = true,
    widthDp = 290,
)
@Composable
private fun WideServiceCardPreview() {
    CloudRelayTheme {
        ServiceCard(
            service = CloudService.XBOX_CLOUD_GAMING,
            recent = false,
            wide = true,
            onClick = {},
        )
    }
}

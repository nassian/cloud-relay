package com.nassian.cloudrelay.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.nassian.cloudrelay.data.PlayerPreferences
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.ui.onControllerClick
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme
import com.nassian.cloudrelay.ui.theme.RelayBackground
import com.nassian.cloudrelay.ui.theme.RelayGreen
import com.nassian.cloudrelay.ui.theme.RelayInk
import com.nassian.cloudrelay.ui.theme.RelayMuted

@Composable
fun HomeRoute(
    onServiceSelected: (CloudService) -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val preferences = remember(
        key1 = context,
    ) {
        PlayerPreferences(
            context = context,
        )
    }
    var recent by remember {
        mutableStateOf(
            value = preferences.lastService,
        )
    }
    var privacyVisible by remember {
        mutableStateOf(
            value = false,
        )
    }
    LifecycleEventEffect(
        event = Lifecycle.Event.ON_RESUME,
    ) { recent = preferences.lastService }
    HomeScreen(
        recent = recent,
        onPrivacySelected = { privacyVisible = true },
        onSourceSelected = {
            // A device without a browser cannot open the link; there is nothing else to do.
            runCatching {
                uriHandler.openUri(
                    uri = SourceCodeUrl,
                )
            }
        },
        onServiceSelected = {
            preferences.lastService = it
            recent = it
            onServiceSelected(
                it,
            )
        },
    )
    if (privacyVisible) {
        PrivacyPolicyDialog(
            onDismiss = { privacyVisible = false },
        )
    }
}

@Composable
fun HomeScreen(
    recent: CloudService?,
    onServiceSelected: (CloudService) -> Unit,
    modifier: Modifier = Modifier,
    onPrivacySelected: () -> Unit = {},
    onSourceSelected: () -> Unit = {},
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize().background(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(
                        color = 0xFF182A28,
                    ),
                    RelayBackground,
                    Color(
                        color = 0xFF162027,
                    ),
                ),
            ),
        )
            .safeDrawingPadding(),
    ) {
        HomeContent(
            recent = recent,
            onServiceSelected = onServiceSelected,
            onPrivacySelected = onPrivacySelected,
            onSourceSelected = onSourceSelected,
            wide = maxWidth >= 1000.dp,
        )
    }
}

/** Test tag of the home footer privacy policy button. */
const val PrivacyLinkTag = "privacy"

/** Test tag of the home footer open-source repository button. */
const val SourceLinkTag = "source"

/** Public repository opened by the home footer's open-source link. */
const val SourceCodeUrl = "https://github.com/nassian/cloud-relay"

private val HomeServices = listOf(
    CloudService.GEFORCE_NOW,
    CloudService.BOOSTEROID,
    CloudService.XBOX_CLOUD_GAMING,
)

@Composable
private fun HomeContent(
    recent: CloudService?,
    onServiceSelected: (CloudService) -> Unit,
    onPrivacySelected: () -> Unit,
    onSourceSelected: () -> Unit,
    wide: Boolean,
) {
    Column(
        modifier = Modifier.fillMaxSize().then(
            other = if (wide) {
                Modifier
            } else {
                Modifier.verticalScroll(
                    state = rememberScrollState(),
                )
            },
        ).padding(
            horizontal = 28.dp,
            vertical = if (wide) 16.dp else 24.dp,
        ),
        verticalArrangement = Arrangement.Center,
    ) {
        HomeHeader()
        Spacer(
            modifier = Modifier.height(
                height = if (wide) 20.dp else 32.dp,
            ),
        )
        if (wide) {
            WideServices(
                recent = recent,
                onServiceSelected = onServiceSelected,
                modifier = Modifier.weight(
                    weight = 1f,
                ).fillMaxWidth(),
            )
        } else {
            PortraitServices(
                recent = recent,
                onServiceSelected = onServiceSelected,
            )
        }
        Spacer(
            modifier = Modifier.height(
                height = if (wide) 18.dp else 20.dp,
            ),
        )
        HomeFooter(
            onPrivacySelected = onPrivacySelected,
            onSourceSelected = onSourceSelected,
        )
    }
}

@Composable
private fun WideServices(
    recent: CloudService?,
    onServiceSelected: (CloudService) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.verticalScroll(
                state = rememberScrollState(),
            ).heightIn(
                min = maxHeight,
            ).height(
                intrinsicSize = IntrinsicSize.Min,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(
                space = 24.dp,
            ),
        ) {
            HomeHero(
                wide = true,
                modifier = Modifier.weight(
                    weight = .85f,
                ),
            )
            Row(
                modifier = Modifier.weight(
                    weight = 2f,
                ).fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(
                    space = 16.dp,
                ),
            ) {
                HomeServices.forEach { service ->
                    ServiceCard(
                        service = service,
                        recent = recent == service,
                        wide = true,
                        onClick = {
                            onServiceSelected(
                                service,
                            )
                        },
                        modifier = Modifier.weight(
                            weight = 1f,
                        ).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitServices(
    recent: CloudService?,
    onServiceSelected: (CloudService) -> Unit,
) {
    HomeHero(
        wide = false,
    )
    Spacer(
        modifier = Modifier.height(
            height = 24.dp,
        ),
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(
            space = 16.dp,
        ),
    ) {
        HomeServices.forEach { service ->
            ServiceCard(
                service = service,
                recent = recent == service,
                wide = false,
                onClick = {
                    onServiceSelected(
                        service,
                    )
                },
            )
        }
    }
}

@Composable
private fun HomeHeader(
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(
            space = 10.dp,
        ),
    ) {
        RelayMark()
        Text(
            text = "Cloud Relay",
            modifier = Modifier.weight(
                weight = 1f,
            ),
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "CLOUD GAMING",
            color = RelayMuted,
            fontSize = 10.sp,
            letterSpacing = 1.5.sp,
        )
    }
}

@Composable
private fun RelayMark(
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier.size(
            size = 34.dp,
        ),
    ) {
        rotate(
            degrees = -25f,
        ) {
            drawRoundRect(
                color = RelayGreen,
                topLeft = Offset(
                    x = size.width * .14f,
                    y = size.height * .1f,
                ),
                size = Size(
                    width = size.width * .32f,
                    height = size.height * .62f,
                ),
                cornerRadius = CornerRadius(
                    x = size.width * .12f,
                ),
            )
            drawRoundRect(
                color = RelayGreen,
                topLeft = Offset(
                    x = size.width * .54f,
                    y = size.height * .28f,
                ),
                size = Size(
                    width = size.width * .32f,
                    height = size.height * .62f,
                ),
                cornerRadius = CornerRadius(
                    x = size.width * .12f,
                ),
            )
        }
    }
}

@Composable
private fun HomeHero(
    wide: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
    ) {
        Text(
            text = "MAKE YOURSELF AT HOME",
            color = RelayGreen,
            fontSize = 10.sp,
            letterSpacing = 1.3.sp,
        )
        Spacer(
            modifier = Modifier.height(
                height = 14.dp,
            ),
        )
        Text(
            text = "Your games.\nYour cloud.",
            color = RelayInk,
            fontSize = if (wide) 35.sp else 38.sp,
            lineHeight = 38.sp,
            letterSpacing = (-1.5).sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(
            modifier = Modifier.height(
                height = 16.dp,
            ),
        )
        Text(
            text = "Choose a service.\nPick up where you left off.",
            color = RelayMuted,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
    }
}

@Composable
private fun HomeFooter(
    onPrivacySelected: () -> Unit,
    onSourceSelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(
            space = 8.dp,
        ),
    ) {
        Text(
            text = "◈",
            color = RelayMuted,
            fontSize = 15.sp,
        )
        Text(
            text = "Your accounts. Your libraries. One place to play.",
            modifier = Modifier.weight(
                weight = 1f,
            ),
            color = RelayMuted,
            fontSize = 11.sp,
        )
        Row(
            modifier = Modifier.padding(
                start = 8.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(
                space = 20.dp,
            ),
        ) {
            Text(
                text = "Open source",
                color = RelayGreen,
                fontSize = 12.sp,
                modifier = Modifier.testTag(
                    tag = SourceLinkTag,
                ).clickable(
                    role = Role.Button,
                    onClick = onSourceSelected,
                ).onControllerClick(
                    onClick = onSourceSelected,
                ),
            )
            Text(
                text = "Privacy",
                color = RelayGreen,
                fontSize = 12.sp,
                modifier = Modifier.testTag(
                    tag = PrivacyLinkTag,
                ).clickable(
                    role = Role.Button,
                    onClick = onPrivacySelected,
                ).onControllerClick(
                    onClick = onPrivacySelected,
                ),
            )
        }
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFF0A0F11,
)
@Composable
private fun RelayMarkPreview() { RelayMark() }

@Preview(
    name = "Phone",
    showBackground = true,
    widthDp = 393,
    heightDp = 852,
)
@Preview(
    name = "Landscape",
    showBackground = true,
    widthDp = 1100,
    heightDp = 500,
)
@Preview(
    name = "Short landscape",
    showBackground = true,
    widthDp = 1100,
    heightDp = 320,
)
@Preview(
    name = "Landscape large text",
    showBackground = true,
    widthDp = 1100,
    heightDp = 500,
    fontScale = 1.5f,
)
@Preview(
    name = "Large text",
    showBackground = true,
    widthDp = 393,
    heightDp = 852,
    fontScale = 1.5f,
)
@Composable
private fun HomeScreenPreview() {
    CloudRelayTheme {
        HomeScreen(
            recent = CloudService.GEFORCE_NOW,
            onServiceSelected = {},
        )
    }
}

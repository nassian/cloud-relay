package com.nassian.cloudrelay.ui.session

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.EdgeControlsState
import com.nassian.cloudrelay.domain.Pixels
import com.nassian.cloudrelay.domain.ResolutionChoice
import com.nassian.cloudrelay.domain.SessionState
import com.nassian.cloudrelay.domain.StreamStats
import com.nassian.cloudrelay.domain.XboxResolution
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme
import com.nassian.cloudrelay.ui.theme.RelayBackground
import com.nassian.cloudrelay.ui.theme.RelayBlue
import com.nassian.cloudrelay.ui.theme.RelayGreen

@Composable
fun SessionRoute(
    controller: SessionController,
) {
    BackHandler { controller.onBack() }
    SessionScreen(
        state = controller.state,
        session = controller.session,
        onAction = controller::onAction,
        onResolution = controller::selectResolution,
        onXboxResolution = controller::selectXboxResolution,
        controls = controller.controls.state,
        onControlsRevealed = controller.controls::reveal,
        stats = controller.stats.state,
        browserContent = {
            BrowserSurface(
                view = controller.web,
                modifier = it,
            )
        },
        fullscreenContent = controller.fullscreen?.let { view ->
            {
                    modifier ->
                BrowserSurface(
                    view = view,
                    modifier = modifier,
                )
            }
        },
        signInContent = controller.signIn?.let { popup ->
            {
                    modifier ->
                SignInPanel(
                    onClose = controller::closeSignInWindow,
                    modifier = modifier,
                ) {
                    BrowserSurface(
                        view = popup,
                        modifier = it,
                    )
                }
            }
        },
    )
}

/** Previewable UI; provider views and all platform effects are supplied by the route. */
@Composable
fun SessionScreen(
    state: SessionUiState,
    session: SessionState,
    onAction: (PlayerAction) -> Unit,
    onResolution: (ResolutionChoice) -> Unit,
    onXboxResolution: (XboxResolution) -> Unit,
    modifier: Modifier = Modifier,
    browserContent: @Composable (Modifier) -> Unit,
    fullscreenContent: (
        @Composable (Modifier) -> Unit
    )? = null,
    signInContent: (
        @Composable (Modifier) -> Unit
    )? = null,
    controls: EdgeControlsState = EdgeControlsState(),
    onControlsRevealed: () -> Unit = {},
    stats: StreamStatsState = StreamStatsState(),
) {
    val snackbar = playerSnackbar(
        message = state.message,
        onAction = onAction,
    )
    Box(
        modifier = modifier.fillMaxSize().background(
            color = RelayBackground,
        ).revealOnTouch(
            onTouch = onControlsRevealed,
        ),
    ) {
        browserContent(
            Modifier.fillMaxSize(),
        )
        fullscreenContent?.invoke(
            Modifier.fillMaxSize(),
        )
        if (state.loadingProgress in 1..99) {
            LinearProgressIndicator(
                progress = { state.loadingProgress / 100f },
                color = if (state.service == CloudService.GEFORCE_NOW) RelayGreen else RelayBlue,
                modifier = Modifier.fillMaxWidth().height(
                    height = 3.dp,
                ).align(
                    alignment = Alignment.TopCenter,
                ),
            )
        }
        if (signInContent == null) {
            PlayerOverlays(
                state = state,
                controls = controls,
                stats = stats,
                onAction = onAction,
                onControlsRevealed = onControlsRevealed,
            )
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(
                alignment = Alignment.BottomCenter,
            ).safeDrawingPadding(),
        )
        signInContent?.invoke(
            Modifier.fillMaxSize(),
        )
    }
    SessionDialogs(
        state = state,
        session = session,
        onAction = onAction,
        onResolution = onResolution,
        onXboxResolution = onXboxResolution,
    )
}

@Composable
private fun PlayerOverlays(
    state: SessionUiState,
    controls: EdgeControlsState,
    stats: StreamStatsState,
    onAction: (PlayerAction) -> Unit,
    onControlsRevealed: () -> Unit,
) {
    if (stats.visible) {
        StreamStatsStripe(
            stats = stats.stats,
        )
    }
    CornerPlayerControls(
        state = state,
        controls = controls,
        onAction = onAction,
        onReveal = onControlsRevealed,
    )
}

@Composable
private fun playerSnackbar(
    message: String?,
    onAction: (PlayerAction) -> Unit,
): SnackbarHostState {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(
        key1 = message,
    ) {
        message?.let {
            snackbar.showSnackbar(
                message = it,
            )
            onAction(
                PlayerAction.CLEAR_MESSAGE,
            )
        }
    }
    return snackbar
}

@Preview(
    name = "Landscape player",
    showBackground = true,
    widthDp = 800,
    heightDp = 400,
)
@Preview(
    name = "Portrait player",
    showBackground = true,
    widthDp = 393,
    heightDp = 852,
)
@Composable
private fun SessionScreenPreview() {
    CloudRelayTheme {
        SessionScreen(
            state = SessionUiState(
                service = CloudService.XBOX_CLOUD_GAMING,
                loadingProgress = 40,
            ),
            session = SessionState(
                display = Pixels(
                    width = 2340,
                    height = 1080,
                ),
            ),
            onAction = {},
            onResolution = {},
            onXboxResolution = {},
            browserContent = {
                BrowserSurface(
                    view = null,
                    modifier = it,
                )
            },
        )
    }
}

@Preview(
    name = "Player with stream stats",
    showBackground = true,
    widthDp = 800,
    heightDp = 400,
)
@Composable
private fun SessionStatsPreview() {
    CloudRelayTheme {
        SessionScreen(
            state = SessionUiState(
                service = CloudService.GEFORCE_NOW,
                streamStats = true,
            ),
            session = SessionState(),
            onAction = {},
            onResolution = {},
            onXboxResolution = {},
            browserContent = {
                BrowserSurface(
                    view = null,
                    modifier = it,
                )
            },
            stats = StreamStatsState(
                visible = true,
                stats = StreamStats(
                    resolution = Pixels(
                        width = 2560,
                        height = 1440,
                    ),
                    fps = 120.0,
                    bitrateKbps = 48_000.0,
                    rttMs = 18.0,
                    codec = "AV1",
                ),
            ),
        )
    }
}

@Preview(
    name = "Xbox stream details",
    showBackground = true,
    widthDp = 420,
    heightDp = 700,
)
@Composable
private fun SessionDetailsPreview() {
    CloudRelayTheme {
        SessionScreen(
            state = SessionUiState(
                service = CloudService.XBOX_CLOUD_GAMING,
                dialog = PlayerDialog.XBOX_DETAILS,
                received = "1920 × 1080",
                activeXboxResolution = XboxResolution.FULL_HD,
            ),
            session = SessionState(),
            onAction = {},
            onResolution = {},
            onXboxResolution = {},
            browserContent = {
                BrowserSurface(
                    view = null,
                    modifier = it,
                )
            },
        )
    }
}

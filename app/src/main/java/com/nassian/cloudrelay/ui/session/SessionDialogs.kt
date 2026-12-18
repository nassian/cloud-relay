package com.nassian.cloudrelay.ui.session

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.ResolutionChoice
import com.nassian.cloudrelay.domain.SessionState
import com.nassian.cloudrelay.domain.XboxResolution
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme

@Composable
fun SessionDialogs(
    state: SessionUiState,
    session: SessionState,
    onAction: (PlayerAction) -> Unit,
    onResolution: (ResolutionChoice) -> Unit,
    onXboxResolution: (XboxResolution) -> Unit,
) {
    val dismiss = { onAction(PlayerAction.DISMISS_DIALOG) }
    when (state.dialog) {
        PlayerDialog.BOOSTEROID_RESOLUTION -> session.display?.let {
            BoosteroidResolutionDialog(
                display = it,
                choice = session.choice,
                onSelect = onResolution,
                onDismiss = dismiss,
            )
        }
        PlayerDialog.XBOX_RESOLUTION -> XboxResolutionDialog(
            received = state.received,
            choice = state.xboxResolution,
            onSelect = onXboxResolution,
            onDismiss = dismiss,
            onDetails = { onAction(PlayerAction.SHOW_XBOX_DETAILS) },
        )
        PlayerDialog.XBOX_DETAILS -> PlayerInformationDialog(
            title = "Xbox stream resolution",
            message = xboxDetails(
                state = state,
            ),
            onDismiss = dismiss,
        )
        PlayerDialog.WEBVIEW_UPDATE -> PlayerInformationDialog(
            title = "WebView update required",
            message = "Update Android System WebView to enforce Xbox stream resolution.",
            onDismiss = dismiss,
        )
        PlayerDialog.LEAVE_PLAYER -> LeavePlayerDialog(
            onConfirm = { onAction(PlayerAction.CONFIRM_LEAVE) },
            onDismiss = dismiss,
        )
        null -> Unit
    }
}

private fun xboxDetails(
    state: SessionUiState,
) = buildString {
    append(
        "Received: " + state.received,
    )
    state.activeXboxResolution?.let {
        append(
            "\nCurrent session: " + it.title,
        )
    }
    append(
        "\n\nFixed resolutions prevent automatic quality drops and can increase latency " +
            "if your device or network struggles. HQ requests higher visual quality.",
    )
    append(
        "\n\nChanges apply when you start a new Xbox stream. Xbox account and server limits still apply.",
    )
}

@Preview(
    name = "Session confirmation",
    showBackground = true,
    widthDp = 420,
    heightDp = 640,
)
@Composable
private fun SessionDialogsPreview() {
    CloudRelayTheme {
        SessionDialogs(
            state = SessionUiState(
                service = CloudService.BOOSTEROID,
                dialog = PlayerDialog.LEAVE_PLAYER,
            ),
            session = SessionState(),
            onAction = {},
            onResolution = {},
            onXboxResolution = {},
        )
    }
}

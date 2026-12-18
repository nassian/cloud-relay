package com.nassian.cloudrelay.ui.session

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.Preview
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.ControlsCorner
import com.nassian.cloudrelay.ui.onControllerClick
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme

@Composable
fun PlayerControls(
    state: SessionUiState,
    onAction: (PlayerAction) -> Unit,
    modifier: Modifier = Modifier,
    revealed: Boolean = true,
    corner: ControlsCorner = ControlsCorner.TOP_LEFT,
    onReveal: () -> Unit = {},
) {
    Box(
        modifier = modifier,
    ) {
        PlayerEdgeHandle(
            corner = corner,
            revealed = revealed,
            onClick = {
                if (revealed) {
                    onAction(
                        PlayerAction.OPEN_CONTROLS,
                    )
                } else {
                    onReveal()
                }
            },
            onReveal = onReveal,
        )
        DropdownMenu(
            expanded = state.menuExpanded,
            onDismissRequest = {
                onAction(
                    PlayerAction.DISMISS_CONTROLS,
                )
            },
        ) {
            PlayerMenuItems(
                state = state,
                corner = corner,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun PlayerMenuItems(
    state: SessionUiState,
    corner: ControlsCorner,
    onAction: (PlayerAction) -> Unit,
) {
    if (state.service != CloudService.XBOX_CLOUD_GAMING) {
        PlayerMenuItem(
            text = if (state.service == CloudService.GEFORCE_NOW) {
                "GeForce NOW settings"
            } else {
                "Boosteroid session menu"
            },
            action = PlayerAction.OPEN_PROVIDER_MENU,
            onAction = onAction,
        )
    }
    PlayerMenuItem(
        text = "Test controller rumble",
        action = PlayerAction.TEST_RUMBLE,
        onAction = onAction,
    )
    if (state.service != CloudService.GEFORCE_NOW) {
        PlayerMenuItem(
            text = if (state.service == CloudService.XBOX_CLOUD_GAMING) {
                "Xbox stream resolution · " + state.xboxResolution.title.substringBefore(
                    delimiter = " ·",
                )
            } else {
                "Stream resolution"
            },
            action = PlayerAction.CHOOSE_RESOLUTION,
            onAction = onAction,
        )
    }
    PlayerMenuItem(
        text = "Match stream refresh rate",
        action = PlayerAction.TOGGLE_REFRESH_RATE,
        onAction = onAction,
        checked = state.refreshRateMatching,
    )
    PlayerMenuItem(
        text = "Show stream stats",
        action = PlayerAction.TOGGLE_STREAM_STATS,
        onAction = onAction,
        checked = state.streamStats,
    )
    PlayerMenuItem(
        text = "Menu button · " + corner.title,
        action = PlayerAction.TOGGLE_CONTROLS_CORNER,
        onAction = onAction,
    )
    PlayerMenuItem(
        text = "Choose cloud service",
        action = PlayerAction.CHOOSE_SERVICE,
        onAction = onAction,
    )
}

@Composable
private fun PlayerMenuItem(
    text: String,
    action: PlayerAction,
    onAction: (PlayerAction) -> Unit,
    checked: Boolean? = null,
) {
    val controller = Modifier.onControllerClick {
        onAction(
            action,
        )
    }
    DropdownMenuItem(
        text = {
            Text(
                text = text,
            )
        },
        leadingIcon = checked?.let {
            {
                Checkbox(
                    checked = it,
                    onCheckedChange = null,
                )
            }
        },
        onClick = {
            onAction(
                action,
            )
        },
        modifier = if (checked == null) {
            controller
        } else {
            controller.semantics {
                role = Role.Checkbox
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
        },
    )
}

@Preview(
    showBackground = true,
)
@Composable
private fun PlayerControlsPreview() {
    CloudRelayTheme {
        PlayerControls(
            state = SessionUiState(
                service = CloudService.BOOSTEROID,
            ),
            onAction = {},
        )
    }
}

@Preview(
    showBackground = true,
    widthDp = 320,
)
@Composable
private fun XboxPlayerMenuPreview() {
    CloudRelayTheme {
        Surface {
            Column {
                PlayerMenuItems(
                    state = SessionUiState(
                        service = CloudService.XBOX_CLOUD_GAMING,
                    ),
                    corner = ControlsCorner.TOP_RIGHT,
                    onAction = {},
                )
            }
        }
    }
}

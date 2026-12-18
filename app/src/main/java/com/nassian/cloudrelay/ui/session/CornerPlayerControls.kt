package com.nassian.cloudrelay.ui.session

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
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.ControlsCorner
import com.nassian.cloudrelay.domain.EdgeControlsState
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme

/**
 * Pins the player handle to the chosen top corner, flush with the screen side.
 *
 * Side cutout insets are ignored on purpose: with LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS a
 * punch-hole camera insets its whole edge, which kept the handle off that side. Only the top
 * cutout band (portrait punch holes) and visible system bars push the handle inwards.
 */
@Composable
fun CornerPlayerControls(
    state: SessionUiState,
    controls: EdgeControlsState,
    onAction: (PlayerAction) -> Unit,
    onReveal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (controls.providerMenuVisible) return
    Box(
        modifier = modifier.fillMaxSize().windowInsetsPadding(
            insets = WindowInsets.systemBars.union(
                insets = WindowInsets.displayCutout.only(
                    sides = WindowInsetsSides.Top,
                ),
            ),
        ).padding(
            // Clears rounded display corners so the handle sits on the straight side edge.
            top = 24.dp,
        ),
    ) {
        PlayerControls(
            state = state,
            onAction = onAction,
            revealed = controls.revealed || state.menuExpanded,
            corner = controls.corner,
            onReveal = onReveal,
            modifier = Modifier.align(
                alignment = if (controls.corner == ControlsCorner.TOP_LEFT) {
                    AbsoluteAlignment.TopLeft
                } else {
                    AbsoluteAlignment.TopRight
                },
            ),
        )
    }
}

/** Observes every screen press, including ones the provider browser handles, without consuming it. */
fun Modifier.revealOnTouch(
    onTouch: () -> Unit,
): Modifier = pointerInput(
    key1 = onTouch,
) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(
                pass = PointerEventPass.Initial,
            )
            if (event.type == PointerEventType.Press) onTouch()
        }
    }
}

@Preview(
    name = "Landscape top-left controls",
    showBackground = true,
    widthDp = 800,
    heightDp = 400,
)
@Preview(
    name = "Portrait top-left controls",
    showBackground = true,
    widthDp = 393,
    heightDp = 852,
)
@Composable
private fun CornerPlayerControlsPreview() {
    CloudRelayTheme {
        CornerPlayerControls(
            state = SessionUiState(
                service = CloudService.BOOSTEROID,
            ),
            controls = EdgeControlsState(),
            onAction = {},
            onReveal = {},
        )
    }
}

@Preview(
    name = "Hidden top-right controls",
    showBackground = true,
    widthDp = 800,
    heightDp = 400,
)
@Composable
private fun HiddenTopRightControlsPreview() {
    CloudRelayTheme {
        CornerPlayerControls(
            state = SessionUiState(
                service = CloudService.XBOX_CLOUD_GAMING,
            ),
            controls = EdgeControlsState(
                corner = ControlsCorner.TOP_RIGHT,
                revealed = false,
            ),
            onAction = {},
            onReveal = {},
        )
    }
}

package com.nassian.cloudrelay.ui.session

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nassian.cloudrelay.domain.ControlsCorner
import com.nassian.cloudrelay.ui.onControllerClick
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme

/**
 * A slim tab drawn on the screen side inside a larger touch box. Only that box takes touches;
 * nothing around it intercepts game input.
 */
@Composable
fun PlayerEdgeHandle(
    corner: ControlsCorner,
    revealed: Boolean,
    onClick: () -> Unit,
    onReveal: () -> Unit,
) {
    val alpha by animateFloatAsState(
        targetValue = if (revealed) .3f else .15f,
        label = "Handle visibility",
    )
    val touchWidth by animateDpAsState(
        targetValue = if (revealed) 32.dp else 6.dp,
        label = "Handle touch width",
    )
    val tabWidth by animateDpAsState(
        targetValue = if (revealed) 14.dp else 3.dp,
        label = "Handle tab width",
    )
    // The touch box handles input; its ripple and focus highlight are drawn on the tab only.
    val interactions = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier.size(
            width = touchWidth,
            height = 56.dp,
        ).handleInput(
            interactions = interactions,
            revealed = revealed,
            onClick = onClick,
            onReveal = onReveal,
        ),
    ) {
        Box(
            modifier = Modifier.align(
                alignment = if (corner == ControlsCorner.TOP_LEFT) {
                    AbsoluteAlignment.CenterLeft
                } else {
                    AbsoluteAlignment.CenterRight
                },
            ).handleTab(
                corner = corner,
                width = tabWidth,
                alpha = alpha,
                interactions = interactions,
            ),
            contentAlignment = Alignment.Center,
        ) {
            if (revealed) {
                Text(
                    text = "⋮",
                    color = Color.Black.copy(
                        alpha = .7f,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
        }
    }
}

private fun Modifier.handleTab(
    corner: ControlsCorner,
    width: Dp,
    alpha: Float,
    interactions: MutableInteractionSource,
): Modifier = size(
    width = width,
    height = 36.dp,
).clip(
    shape = handleShape(
        corner = corner,
    ),
).background(
    color = Color.White.copy(
        alpha = alpha,
    ),
).indication(
    interactionSource = interactions,
    indication = ripple(),
)

/** Square on the screen side so the tab reads as attached to the edge. */
private fun handleShape(
    corner: ControlsCorner,
) = if (corner == ControlsCorner.TOP_LEFT) {
    RoundedCornerShape(
        topEnd = 8.dp,
        bottomEnd = 8.dp,
    )
} else {
    RoundedCornerShape(
        topStart = 8.dp,
        bottomStart = 8.dp,
    )
}

private fun Modifier.handleInput(
    interactions: MutableInteractionSource,
    revealed: Boolean,
    onClick: () -> Unit,
    onReveal: () -> Unit,
): Modifier = onFocusChanged {
    if (it.isFocused) onReveal()
}.onControllerClick(
    onClick = onClick,
).then(
    other = if (revealed) {
        Modifier.clickable(
            interactionSource = interactions,
            indication = null,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        // Hidden: touches fall through to the game; any screen press reveals the handle.
        Modifier.focusable(
            interactionSource = interactions,
        ).semantics {
            role = Role.Button
            onClick(
                label = "Reveal",
                action = {
                    onReveal()
                    true
                },
            )
        }
    },
).semantics {
    contentDescription = "Player controls"
    stateDescription = if (revealed) "Open player menu" else "Hidden. Tap the screen to reveal"
}

@Preview(
    name = "Revealed top-left handle",
    showBackground = true,
)
@Composable
private fun PlayerEdgeHandlePreview() {
    CloudRelayTheme {
        PlayerEdgeHandle(
            corner = ControlsCorner.TOP_LEFT,
            revealed = true,
            onClick = {},
            onReveal = {},
        )
    }
}

@Preview(
    name = "Hidden top-right handle",
    showBackground = true,
)
@Composable
private fun RetractedPlayerEdgeHandlePreview() {
    CloudRelayTheme {
        PlayerEdgeHandle(
            corner = ControlsCorner.TOP_RIGHT,
            revealed = false,
            onClick = {},
            onReveal = {},
        )
    }
}

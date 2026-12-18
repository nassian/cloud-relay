package com.nassian.cloudrelay.ui.session

import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nassian.cloudrelay.R
import com.nassian.cloudrelay.ui.onControllerClick
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme
import kotlinx.coroutines.launch

@OptIn(
    ExperimentalMaterial3Api::class,
)
@Composable
fun MatchDisplayInfoButton() {
    val state = rememberTooltipState(
        isPersistent = true,
    )
    val scope = rememberCoroutineScope()
    MatchDisplayInfoButtonContent(
        state = state,
        onClick = {
            if (state.isVisible) {
                state.dismiss()
            } else {
                scope.launch { state.show() }
            }
        },
    )
}

@OptIn(
    ExperimentalMaterial3Api::class,
)
@Composable
private fun MatchDisplayInfoButtonContent(
    state: TooltipState,
    onClick: () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip {
                Text(
                    text = "Boosteroid may not support your display resolution. " +
                        "If it isn't supported, you'll receive a lower resolution.",
                )
            }
        },
        state = state,
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.onControllerClick(
                onClick = onClick,
            ),
        ) {
            Icon(
                painter = painterResource(
                    id = R.drawable.ic_info,
                ),
                contentDescription = "About matching display resolution",
                modifier = Modifier.size(
                    size = 18.dp,
                ),
            )
        }
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
)
@Preview(
    name = "Display resolution tooltip",
    showBackground = true,
    widthDp = 320,
    heightDp = 240,
)
@Composable
private fun MatchDisplayInfoButtonPreview() {
    CloudRelayTheme {
        MatchDisplayInfoButtonContent(
            state = rememberTooltipState(
                initialIsVisible = true,
                isPersistent = true,
            ),
            onClick = {},
        )
    }
}

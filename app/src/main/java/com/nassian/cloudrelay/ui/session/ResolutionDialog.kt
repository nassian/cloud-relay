package com.nassian.cloudrelay.ui.session

import android.view.KeyEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nassian.cloudrelay.domain.Pixels
import com.nassian.cloudrelay.domain.ResolutionChoice
import com.nassian.cloudrelay.ui.onControllerClick
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme

@Composable
fun ResolutionDialog(
    title: String,
    choices: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    onDetails: (() -> Unit)? = null,
    choiceInfo: @Composable (Int) -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
            )
        },
        text = {
            Column(
                modifier = Modifier.selectableGroup().verticalScroll(
                    state = rememberScrollState(),
                ),
            ) {
                choices.forEachIndexed { index, label ->
                    ResolutionOption(
                        label = label,
                        selected = selected == index,
                        onSelect = {
                            onSelect(
                                index,
                            )
                        },
                    ) {
                        choiceInfo(
                            index,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.onControllerClick(
                    onClick = onDismiss,
                ),
            ) {
                Text(
                    text = "Close",
                )
            }
        },
        dismissButton = {
            if (onDetails != null) {
                TextButton(
                    onClick = onDetails,
                    modifier = Modifier.onControllerClick(
                        onClick = onDetails,
                    ),
                ) {
                    Text(
                        text = "Stream details",
                    )
                }
            }
        },
    )
}

@Composable
private fun ResolutionOption(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    info: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().selectable(
            selected = selected,
            role = Role.RadioButton,
            onClick = onSelect,
        ).onKeyEvent { event ->
            // Let the nested info button handle its own controller input first.
            if (event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_BUTTON_A) {
                if (event.nativeKeyEvent.action == KeyEvent.ACTION_UP) onSelect()
                true
            } else {
                false
            }
        }.padding(
            vertical = 12.dp,
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(
            space = 12.dp,
        ),
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
        )
        Text(
            text = label,
            modifier = Modifier.weight(
                weight = 1f,
            ),
        )
        info()
    }
}

@Composable
fun BoosteroidResolutionDialog(
    display: Pixels,
    choice: ResolutionChoice,
    onSelect: (ResolutionChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    ResolutionDialog(
        title = "Next session resolution",
        choices = ResolutionChoice.entries.map {
            it.fixed?.let { size -> "${it.title} · $size" } ?: "${it.title}\n$display"
        },
        selected = ResolutionChoice.entries.indexOf(
            element = choice,
        ),
        onSelect = {
            onSelect(
                ResolutionChoice.entries[it],
            )
        },
        onDismiss = onDismiss,
        choiceInfo = { index ->
            if (ResolutionChoice.entries[index] == ResolutionChoice.DISPLAY) {
                MatchDisplayInfoButton()
            }
        },
    )
}

@Preview(
    name = "Portrait · Match display",
    showBackground = true,
    widthDp = 420,
    heightDp = 640,
)
@Preview(
    name = "Landscape · Match display",
    showBackground = true,
    widthDp = 800,
    heightDp = 400,
)
@Composable
private fun BoosteroidResolutionDialogPreview() {
    CloudRelayTheme {
        BoosteroidResolutionDialog(
            display = Pixels(
                width = 2340,
                height = 1080,
            ),
            choice = ResolutionChoice.DISPLAY,
            onSelect = {},
            onDismiss = {},
        )
    }
}

@Preview(
    name = "4K selected",
    showBackground = true,
    widthDp = 393,
    heightDp = 700,
)
@Composable
private fun Boosteroid4KResolutionDialogPreview() {
    CloudRelayTheme {
        BoosteroidResolutionDialog(
            display = Pixels(
                width = 3840,
                height = 2160,
            ),
            choice = ResolutionChoice.UHD,
            onSelect = {},
            onDismiss = {},
        )
    }
}

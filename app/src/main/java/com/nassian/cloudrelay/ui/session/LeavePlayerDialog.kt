package com.nassian.cloudrelay.ui.session

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.nassian.cloudrelay.ui.onControllerClick
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme

@Composable
fun LeavePlayerDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Choose another service?",
            )
        },
        text = {
            Text(
                text = "Leaving this player may disconnect your current game.",
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.onControllerClick(
                    onClick = onConfirm,
                ),
            ) {
                Text(
                    text = "Choose service",
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.onControllerClick(
                    onClick = onDismiss,
                ),
            ) {
                Text(
                    text = "Keep playing",
                )
            }
        },
    )
}

@Preview(
    showBackground = true,
)
@Composable
private fun LeavePlayerDialogPreview() {
    CloudRelayTheme {
        LeavePlayerDialog(
            onConfirm = {},
            onDismiss = {},
        )
    }
}

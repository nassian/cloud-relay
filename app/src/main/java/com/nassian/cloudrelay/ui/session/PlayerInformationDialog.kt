package com.nassian.cloudrelay.ui.session

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.nassian.cloudrelay.ui.onControllerClick
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme

@Composable
fun PlayerInformationDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
            )
        },
        text = {
            Text(
                text = message,
                modifier = Modifier.verticalScroll(
                    state = rememberScrollState(),
                ),
            )
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.onControllerClick(
                    onClick = onDismiss,
                ),
            ) {
                Text(
                    text = "OK",
                )
            }
        },
    )
}

@Preview(
    showBackground = true,
)
@Composable
private fun WebViewUpdateDialogPreview() {
    CloudRelayTheme {
        PlayerInformationDialog(
            title = "WebView update required",
            message = "Update Android System WebView to enforce Xbox stream resolution.",
            onDismiss = {},
        )
    }
}

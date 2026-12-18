package com.nassian.cloudrelay.ui.session

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.nassian.cloudrelay.domain.XboxResolution
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme

@Composable
fun XboxResolutionDialog(
    received: String,
    choice: XboxResolution,
    onSelect: (XboxResolution) -> Unit,
    onDismiss: () -> Unit,
    onDetails: () -> Unit,
) {
    ResolutionDialog(
        title = "Xbox resolution · $received",
        choices = XboxResolution.entries.map { it.title },
        selected = XboxResolution.entries.indexOf(
            element = choice,
        ),
        onSelect = {
            onSelect(
                XboxResolution.entries[it],
            )
        },
        onDismiss = onDismiss,
        onDetails = onDetails,
    )
}

@Preview(
    showBackground = true,
    widthDp = 420,
    heightDp = 560,
)
@Composable
private fun XboxResolutionDialogPreview() {
    CloudRelayTheme {
        XboxResolutionDialog(
            received = "1920 × 1080",
            choice = XboxResolution.FULL_HD,
            onSelect = {},
            onDismiss = {},
            onDetails = {},
        )
    }
}

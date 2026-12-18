package com.nassian.cloudrelay.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.nassian.cloudrelay.R
import com.nassian.cloudrelay.ui.session.PlayerInformationDialog
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme

@Composable
fun PrivacyPolicyDialog(
    onDismiss: () -> Unit,
) {
    PlayerInformationDialog(
        title = "Cloud Relay privacy policy",
        message = stringResource(
            id = R.string.privacy_policy,
        ),
        onDismiss = onDismiss,
    )
}

@Preview(
    name = "Phone privacy policy",
    showBackground = true,
    widthDp = 393,
    heightDp = 852,
)
@Preview(
    name = "Landscape privacy policy",
    showBackground = true,
    widthDp = 800,
    heightDp = 400,
)
@Composable
private fun PrivacyPolicyDialogPreview() {
    CloudRelayTheme {
        PrivacyPolicyDialog(
            onDismiss = {},
        )
    }
}

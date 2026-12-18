package com.nassian.cloudrelay.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.nassian.cloudrelay.ui.onControllerClick
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme
import com.nassian.cloudrelay.ui.theme.RelayBackground

@Composable
fun SignInPanel(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    browserContent: @Composable (Modifier) -> Unit,
) {
    Column(
        modifier = modifier.fillMaxSize().background(
            color = RelayBackground,
        ).safeDrawingPadding(),
    ) {
        TextButton(
            onClick = onClose,
            modifier = Modifier.onControllerClick(
                onClick = onClose,
            )
                .semantics { contentDescription = "Close sign-in" },
        ) {
            Text(
                text = "×   Close sign-in",
            )
        }
        browserContent(
            Modifier.fillMaxWidth().weight(
                weight = 1f,
            ),
        )
    }
}

@Preview(
    showBackground = true,
    widthDp = 393,
    heightDp = 650,
)
@Composable
private fun SignInPanelPreview() {
    CloudRelayTheme {
        SignInPanel(
            onClose = {},
        ) {
            BrowserSurface(
                view = null,
                modifier = it,
            )
        }
    }
}

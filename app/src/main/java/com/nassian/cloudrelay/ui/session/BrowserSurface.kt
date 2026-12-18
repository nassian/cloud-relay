package com.nassian.cloudrelay.ui.session

import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.viewinterop.AndroidView
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme
import com.nassian.cloudrelay.ui.theme.RelayBackground
import com.nassian.cloudrelay.ui.theme.RelayMuted

/** A stable platform surface: recomposition never reloads or recreates the browser. */
@Composable
fun BrowserSurface(
    view: View?,
    modifier: Modifier = Modifier,
) {
    if (LocalInspectionMode.current || view == null) {
        Box(
            modifier = modifier.background(
                color = RelayBackground,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Provider browser surface",
                color = RelayMuted,
            )
        }
    } else {
        key(
            view,
        ) {
            AndroidView(
                modifier = modifier,
                factory = {
                    (view.parent as? ViewGroup)?.removeView(
                        view,
                    )
                    // WebView derives CSS viewport units from these layout parameters.
                    // A content-sized height collapses percentage-height streaming pages.
                    view.layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    view
                },
            )
        }
    }
}

@Preview(
    showBackground = true,
    widthDp = 640,
    heightDp = 360,
)
@Composable
private fun BrowserSurfacePreview() {
    CloudRelayTheme {
        BrowserSurface(
            view = null,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

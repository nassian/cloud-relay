package com.nassian.cloudrelay.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview

val RelayGreen = Color(
    color = 0xFFB6E88B,
)
val RelayBlue = Color(
    color = 0xFF94C7FF,
)
val RelayInk = Color(
    color = 0xFFF4F6EF,
)
val RelayMuted = Color(
    color = 0xFF9AA8A4,
)
val RelayBackground = Color(
    color = 0xFF0A0F11,
)

private val RelayColors = darkColorScheme(
    primary = RelayGreen,
    onPrimary = RelayBackground,
    secondary = RelayBlue,
    background = RelayBackground,
    surface = Color(
        color = 0xFF141C20,
    ),
    onSurface = RelayInk,
    onSurfaceVariant = RelayMuted,
)

@Composable
fun CloudRelayTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = RelayColors,
    ) {
        CompositionLocalProvider(
            value = LocalContentColor provides RelayInk,
            content = content,
        )
    }
}

@Preview(
    showBackground = true,
)
@Composable
private fun CloudRelayThemePreview() {
    CloudRelayTheme {
        Surface {
            Text(
                text = "Cloud Relay",
            )
        }
    }
}

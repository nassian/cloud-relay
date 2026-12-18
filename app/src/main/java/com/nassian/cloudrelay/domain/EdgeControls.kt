package com.nassian.cloudrelay.domain

enum class ControlsCorner(
    val title: String,
) {
    TOP_LEFT(
        title = "Top left",
    ),
    TOP_RIGHT(
        title = "Top right",
    ),
    ;

    val opposite: ControlsCorner
        get() = if (this == TOP_LEFT) TOP_RIGHT else TOP_LEFT
}

data class ProviderUiState(
    val playing: Boolean = false,
    val menuVisible: Boolean = false,
)

data class EdgeControlsState(
    val corner: ControlsCorner = ControlsCorner.TOP_LEFT,
    val revealed: Boolean = true,
    val providerMenuVisible: Boolean = false,
)

package com.nassian.cloudrelay.ui.session

import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.XboxResolution

data class SessionUiState(
    val service: CloudService,
    val loadingProgress: Int = 0,
    val menuExpanded: Boolean = false,
    val dialog: PlayerDialog? = null,
    val refreshRateMatching: Boolean = true,
    val streamStats: Boolean = false,
    val xboxResolution: XboxResolution = XboxResolution.FULL_HD,
    val received: String = "No active video",
    val activeXboxResolution: XboxResolution? = null,
    val message: String? = null,
)

enum class PlayerDialog { BOOSTEROID_RESOLUTION, XBOX_RESOLUTION, XBOX_DETAILS, WEBVIEW_UPDATE, LEAVE_PLAYER }
enum class PlayerAction {
    OPEN_CONTROLS, DISMISS_CONTROLS, OPEN_PROVIDER_MENU, TEST_RUMBLE, CHOOSE_RESOLUTION,
    TOGGLE_REFRESH_RATE, CHOOSE_SERVICE, DISMISS_DIALOG, SHOW_XBOX_DETAILS, CONFIRM_LEAVE, CLEAR_MESSAGE,
    TOGGLE_CONTROLS_CORNER, TOGGLE_STREAM_STATS,
}

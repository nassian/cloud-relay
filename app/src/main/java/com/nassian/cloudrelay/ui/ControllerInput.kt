package com.nassian.cloudrelay.ui

import android.view.KeyEvent
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent

/** Android gamepads emit BUTTON_A separately from Enter and D-pad center. */
fun Modifier.onControllerClick(
    onClick: () -> Unit,
): Modifier = onPreviewKeyEvent {
    if (it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_BUTTON_A) {
        if (it.nativeKeyEvent.action == KeyEvent.ACTION_UP) onClick()
        true
    } else {
        false
    }
}

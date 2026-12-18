package com.nassian.cloudrelay.ui.session

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.nassian.cloudrelay.data.PlayerPreferences
import com.nassian.cloudrelay.domain.ControlsCorner
import com.nassian.cloudrelay.domain.EdgeControlsState
import com.nassian.cloudrelay.domain.ProviderUiState

/** Owns the inactivity timer and persisted handle corner for a player lifecycle. */
class PlayerControlsController(
    private val preferences: PlayerPreferences,
) : DefaultLifecycleObserver {
    var state by mutableStateOf(
        value = EdgeControlsState(
            corner = preferences.controlsCorner,
        ),
    )
        private set
    private val handler = Handler(
        Looper.getMainLooper(),
    )
    private var provider = ProviderUiState()
    private var active = false
    private var menuOpen = false
    private val hide = Runnable {
        state = state.copy(
            revealed = false,
        )
    }

    fun providerChanged(
        value: ProviderUiState,
    ) {
        if (provider == value) return
        provider = value
        state = state.copy(
            providerMenuVisible = value.menuVisible,
        )
        reveal()
    }

    fun reveal() {
        state = state.copy(
            revealed = true,
        )
        scheduleHide()
    }

    fun place(
        corner: ControlsCorner,
    ) {
        preferences.controlsCorner = corner
        state = state.copy(
            corner = corner,
        )
        reveal()
    }

    fun menuChanged(
        open: Boolean,
    ) {
        menuOpen = open
        reveal()
    }

    private fun scheduleHide() {
        handler.removeCallbacks(
            hide,
        )
        val gameplay = provider.playing && !provider.menuVisible
        if (active && gameplay && !menuOpen) {
            handler.postDelayed(
                hide,
                3000,
            )
        }
    }

    override fun onResume(
        owner: LifecycleOwner,
    ) {
        active = true
        reveal()
    }

    override fun onPause(
        owner: LifecycleOwner,
    ) {
        active = false
        handler.removeCallbacks(
            hide,
        )
    }

    override fun onDestroy(
        owner: LifecycleOwner,
    ) {
        active = false
        handler.removeCallbacks(
            hide,
        )
    }
}

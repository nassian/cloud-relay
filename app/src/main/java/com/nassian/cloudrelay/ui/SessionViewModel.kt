package com.nassian.cloudrelay.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.nassian.cloudrelay.domain.Pixels
import com.nassian.cloudrelay.domain.ResolutionChoice
import com.nassian.cloudrelay.domain.SessionState
import com.nassian.cloudrelay.domain.StreamSample

class SessionViewModel : ViewModel() {
    var state by mutableStateOf(
        value = SessionState(),
    )
        private set
    fun displayChanged(
        size: Pixels,
    ) {
        state = state.displayChanged(
            size = size,
        )
    }
    fun sessionStarted() { state = state.sessionStarted() }
    fun select(
        choice: ResolutionChoice,
    ) {
        state = state.copy(
            choice = choice,
        )
    }
    fun sampled(
        value: StreamSample?,
    ) {
        state = state.copy(
            sample = value,
        )
    }
}

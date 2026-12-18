package com.nassian.cloudrelay.ui.session

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.nassian.cloudrelay.data.PlayerPreferences
import com.nassian.cloudrelay.domain.StreamStats

data class StreamStatsState(
    val visible: Boolean = false,
    val stats: StreamStats? = null,
)

/** Polls the page's stats once a second, only while the overlay is on and the player is resumed. */
class StreamStatsController(
    private val preferences: PlayerPreferences,
    private val read: ((StreamStats?) -> Unit) -> Unit,
) : DefaultLifecycleObserver {
    var state by mutableStateOf(
        value = StreamStatsState(
            visible = preferences.showStreamStats,
        ),
    )
        private set
    private val handler = Handler(
        Looper.getMainLooper(),
    )
    private var active = false
    private var generation = 0
    private val poll = object : Runnable {
        override fun run() {
            val request = generation
            read { stats ->
                if (request == generation && state.visible) {
                    state = state.copy(
                        stats = stats,
                    )
                }
            }
            handler.postDelayed(
                this,
                1000,
            )
        }
    }

    fun toggle(): Boolean {
        val visible = !state.visible
        preferences.showStreamStats = visible
        state = StreamStatsState(
            visible = visible,
        )
        restart()
        return visible
    }

    private fun restart() {
        generation++
        handler.removeCallbacks(
            poll,
        )
        if (active && state.visible) {
            handler.post(
                poll,
            )
        }
    }

    override fun onResume(
        owner: LifecycleOwner,
    ) {
        active = true
        restart()
    }

    override fun onPause(
        owner: LifecycleOwner,
    ) {
        active = false
        restart()
    }

    override fun onDestroy(
        owner: LifecycleOwner,
    ) {
        active = false
        restart()
    }
}

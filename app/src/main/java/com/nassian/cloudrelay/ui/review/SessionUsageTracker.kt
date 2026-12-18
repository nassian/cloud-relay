package com.nassian.cloudrelay.ui.review

import android.app.Activity
import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.nassian.cloudrelay.data.UsageStore
import com.nassian.cloudrelay.domain.ReviewEligibility
import java.time.LocalDate

/** Counts how long a player session stays in the foreground and records it when the player closes. */
class SessionUsageTracker(
    private val activity: Activity,
    private val store: UsageStore,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
    private val today: () -> Long = { LocalDate.now().toEpochDay() },
) : DefaultLifecycleObserver {
    private var startedAt: Long? = null
    private var foregroundMillis = 0L

    override fun onStart(
        owner: LifecycleOwner,
    ) {
        startedAt = clock()
    }

    override fun onStop(
        owner: LifecycleOwner,
    ) {
        startedAt?.let { foregroundMillis += clock() - it }
        startedAt = null
    }

    override fun onDestroy(
        owner: LifecycleOwner,
    ) {
        if (
            !activity.isFinishing || !ReviewEligibility.qualifies(
                durationMillis = foregroundMillis,
            )
        ) {
            return
        }
        store.history = ReviewEligibility.recordSession(
            history = store.history,
            day = today(),
            durationMillis = foregroundMillis,
        )
        store.reviewPending = true
    }
}

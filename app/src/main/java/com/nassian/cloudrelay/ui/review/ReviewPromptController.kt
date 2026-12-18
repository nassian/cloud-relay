package com.nassian.cloudrelay.ui.review

import android.app.Activity
import android.content.Context
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.google.android.play.core.review.ReviewManager
import com.google.android.play.core.review.ReviewManagerFactory
import com.nassian.cloudrelay.data.UsageStore
import com.nassian.cloudrelay.domain.ReviewEligibility
import java.time.LocalDate

/**
 * Considers Google Play's in-app review sheet once, when the home screen returns after a
 * qualifying play session, and only for frequent players of a Google Play install.
 * Google Play decides whether the sheet actually appears and applies its own quota.
 */
class ReviewPromptController(
    private val activity: Activity,
    private val store: UsageStore,
    private val manager: ReviewManager = ReviewManagerFactory.create(activity),
    private val installedFromPlay: () -> Boolean = { isInstalledFromPlay(context = activity) },
    private val today: () -> Long = { LocalDate.now().toEpochDay() },
) : DefaultLifecycleObserver {
    override fun onResume(
        owner: LifecycleOwner,
    ) {
        if (!store.reviewPending) return
        store.reviewPending = false
        val eligible = ReviewEligibility.isEligible(
            history = store.history,
            today = today(),
        )
        if (!eligible || !installedFromPlay()) return
        // The activity-scoped listener is dropped automatically if the home screen stops first.
        manager.requestReviewFlow().addOnCompleteListener(activity) { request ->
            val resumed = owner.lifecycle.currentState.isAtLeast(
                state = Lifecycle.State.RESUMED,
            )
            if (!request.isSuccessful || !resumed) {
                return@addOnCompleteListener
            }
            store.history = ReviewEligibility.recordPrompt(
                history = store.history,
                day = today(),
            )
            manager.launchReviewFlow(
                activity,
                request.result,
            )
        }
    }

    companion object {
        const val PLAY_STORE_PACKAGE = "com.android.vending"

        fun isInstalledFromPlay(
            context: Context,
        ): Boolean = runCatching {
            context.packageManager.getInstallSourceInfo(
                context.packageName,
            ).installingPackageName == PLAY_STORE_PACKAGE
        }.getOrDefault(
            defaultValue = false,
        )
    }
}

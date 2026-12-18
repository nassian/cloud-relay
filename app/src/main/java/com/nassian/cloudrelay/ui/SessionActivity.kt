package com.nassian.cloudrelay.ui

import android.content.res.Configuration
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import com.nassian.cloudrelay.data.UsageStore
import com.nassian.cloudrelay.ui.review.SessionUsageTracker
import com.nassian.cloudrelay.ui.session.SessionController
import com.nassian.cloudrelay.ui.session.SessionRoute
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme

class SessionActivity : ComponentActivity() {
    companion object { const val EXTRA_SERVICE = "cloudService" }
    private lateinit var controller: SessionController

    override fun onCreate(
        savedInstanceState: Bundle?,
    ) {
        super.onCreate(
            savedInstanceState = savedInstanceState,
        )
        controller = SessionController(
            activity = this,
            vm = ViewModelProvider(
                owner = this,
            )[SessionViewModel::class.java],
            savedInstanceState = savedInstanceState,
        )
        lifecycle.addObserver(
            observer = SessionUsageTracker(
                activity = this,
                store = UsageStore(
                    context = this,
                ),
            ),
        )
        setContent {
            CloudRelayTheme {
                SessionRoute(
                    controller = controller,
                )
            }
        }
    }

    override fun onConfigurationChanged(
        newConfig: Configuration,
    ) {
        super.onConfigurationChanged(
            newConfig = newConfig,
        )
        controller.onConfigurationChanged()
    }

    override fun onWindowFocusChanged(
        hasFocus: Boolean,
    ) {
        super.onWindowFocusChanged(
            hasFocus,
        )
        if (::controller.isInitialized) {
            controller.onWindowFocusChanged(
                hasFocus = hasFocus,
            )
        }
    }

    // Public Activity callback inherited through AndroidX core's restricted implementation.
    @android.annotation.SuppressLint(
        "RestrictedApi",
    )
    override fun dispatchKeyEvent(
        event: KeyEvent,
    ): Boolean = (
        ::controller.isInitialized && controller.dispatchKeyEvent(
            event = event,
        )
        ) || super.dispatchKeyEvent(
        event = event,
    )

    override fun onSaveInstanceState(
        outState: Bundle,
    ) {
        super.onSaveInstanceState(
            outState = outState,
        )
        controller.saveState(
            out = outState,
        )
    }
}

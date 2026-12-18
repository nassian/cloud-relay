package com.nassian.cloudrelay.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nassian.cloudrelay.data.UsageStore
import com.nassian.cloudrelay.ui.home.HomeRoute
import com.nassian.cloudrelay.ui.review.ReviewPromptController
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme

class HomeActivity : ComponentActivity() {
    override fun onCreate(
        savedInstanceState: Bundle?,
    ) {
        super.onCreate(
            savedInstanceState = savedInstanceState,
        )
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                scrim = android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.dark(
                scrim = android.graphics.Color.TRANSPARENT,
            ),
        )
        lifecycle.addObserver(
            observer = ReviewPromptController(
                activity = this,
                store = UsageStore(
                    context = this,
                ),
            ),
        )
        setContent {
            CloudRelayTheme {
                HomeRoute { service ->
                    startActivity(
                        Intent(
                            this,
                            SessionActivity::class.java,
                        )
                            .putExtra(
                                SessionActivity.EXTRA_SERVICE,
                                service.name,
                            ),
                    )
                }
            }
        }
    }
}

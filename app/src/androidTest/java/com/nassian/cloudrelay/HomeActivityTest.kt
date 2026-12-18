package com.nassian.cloudrelay

import android.app.Instrumentation
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nassian.cloudrelay.data.PlayerPreferences
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.ui.HomeActivity
import com.nassian.cloudrelay.ui.SessionActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(
    value = AndroidJUnit4::class,
)
class HomeActivityTest {
    @get:Rule val compose = createAndroidComposeRule<HomeActivity>()

    @Test fun chooserLaunchesEachServiceAndRefreshesRecentWhenReturning() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val preferences = PlayerPreferences(
            context = instrumentation.targetContext,
        )
        val original = preferences.lastService
        try {
            for (service in CloudService.entries) {
                val monitor = Instrumentation.ActivityMonitor(
                    SessionActivity::class.java.name,
                    null,
                    false,
                )
                instrumentation.addMonitor(
                    monitor,
                )
                try {
                    compose.onNodeWithTag(
                        testTag = service.name,
                    ).performScrollTo().assertIsDisplayed().performClick()
                    val player = monitor.waitForActivityWithTimeout(
                        5000,
                    ) as? SessionActivity
                    assertNotNull(
                        "Selected service should launch a player",
                        player,
                    )
                    instrumentation.runOnMainSync {
                        assertEquals(
                            service.name,
                            player!!.intent.getStringExtra(
                                SessionActivity.EXTRA_SERVICE,
                            ),
                        )
                        assertEquals(
                            service,
                            preferences.lastService,
                        )
                        player.finish()
                    }
                    compose.waitForIdle()
                    compose.onNodeWithTag(
                        testTag = service.name,
                    ).performScrollTo()
                        .assertContentDescriptionEquals(
                            "Open ${service.title}. Recently used",
                        )
                } finally {
                    instrumentation.removeMonitor(
                        monitor,
                    )
                }
            }
        } finally { preferences.lastService = original }
    }
}

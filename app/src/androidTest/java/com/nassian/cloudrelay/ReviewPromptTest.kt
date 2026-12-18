package com.nassian.cloudrelay

import androidx.activity.ComponentActivity
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.play.core.review.testing.FakeReviewManager
import com.nassian.cloudrelay.data.UsageStore
import com.nassian.cloudrelay.domain.ReviewEligibility
import com.nassian.cloudrelay.domain.UsageHistory
import com.nassian.cloudrelay.ui.review.ReviewPromptController
import com.nassian.cloudrelay.ui.review.SessionUsageTracker
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(
    value = AndroidJUnit4::class,
)
class ReviewPromptTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val store = UsageStore(
        context = context,
    )
    private val frequent = UsageHistory(
        firstPlayDay = 0L,
        lastPlayDay = 6L,
        playDays = 4,
        sessions = 5,
    )

    @Before fun clear() = store.clear()

    @After fun cleanUp() = store.clear()

    @Test fun closingALongPlayerSessionRecordsItAndMarksAReviewCheck() {
        var now = 0L
        ActivityScenario.launch(
            ComponentActivity::class.java,
        ).use { scenario ->
            scenario.onActivity { activity ->
                activity.lifecycle.addObserver(
                    observer = SessionUsageTracker(
                        activity = activity,
                        store = store,
                        clock = { now },
                        today = { 20L },
                    ),
                )
                now += ReviewEligibility.MIN_SESSION_MILLIS
            }
        }
        assertEquals(
            UsageHistory(
                firstPlayDay = 20L,
                lastPlayDay = 20L,
                playDays = 1,
                sessions = 1,
            ),
            store.history,
        )
        assertTrue(
            store.reviewPending,
        )
    }

    @Test fun briefPlayerVisitsAreIgnored() {
        ActivityScenario.launch(
            ComponentActivity::class.java,
        ).use { scenario ->
            scenario.onActivity { activity ->
                activity.lifecycle.addObserver(
                    observer = SessionUsageTracker(
                        activity = activity,
                        store = store,
                        clock = { 0L },
                    ),
                )
            }
        }
        assertEquals(
            UsageHistory(),
            store.history,
        )
        assertFalse(
            store.reviewPending,
        )
    }

    @Test fun frequentPlayFromGooglePlayRequestsTheReviewOnce() {
        store.history = frequent
        store.reviewPending = true
        resumeHome(
            installedFromPlay = true,
        )
        assertEquals(
            1,
            store.history.prompts,
        )
        assertEquals(
            30L,
            store.history.lastPromptDay,
        )
        assertFalse(
            store.reviewPending,
        )
        resumeHome(
            installedFromPlay = true,
        )
        assertEquals(
            1,
            store.history.prompts,
        )
    }

    @Test fun infrequentPlayOrOtherInstallsAreNotAsked() {
        store.history = frequent.copy(
            sessions = 2,
            playDays = 2,
        )
        store.reviewPending = true
        resumeHome(
            installedFromPlay = true,
        )
        assertEquals(
            0,
            store.history.prompts,
        )
        store.history = frequent
        store.reviewPending = true
        resumeHome(
            installedFromPlay = false,
        )
        assertEquals(
            0,
            store.history.prompts,
        )
        assertFalse(
            store.reviewPending,
        )
    }

    private fun resumeHome(
        installedFromPlay: Boolean,
    ) {
        ActivityScenario.launch(
            ComponentActivity::class.java,
        ).use { scenario ->
            scenario.onActivity { activity ->
                activity.lifecycle.addObserver(
                    observer = ReviewPromptController(
                        activity = activity,
                        store = store,
                        manager = FakeReviewManager(
                            activity,
                        ),
                        installedFromPlay = { installedFromPlay },
                        today = { 30L },
                    ),
                )
            }
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        }
    }
}

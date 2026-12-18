package com.nassian.cloudrelay

import com.nassian.cloudrelay.domain.ReviewEligibility
import com.nassian.cloudrelay.domain.UsageHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewEligibilityTest {
    private val session = ReviewEligibility.MIN_SESSION_MILLIS

    private fun played(
        days: List<Long>,
    ): UsageHistory = days.fold(
        initial = UsageHistory(),
    ) { history, day ->
        ReviewEligibility.recordSession(
            history = history,
            day = day,
            durationMillis = session,
        )
    }

    private val frequent = played(
        days = listOf(
            0L,
            0L,
            2L,
            4L,
            6L,
        ),
    )

    @Test fun shortSessionsAreNotCounted() {
        assertEquals(
            UsageHistory(),
            ReviewEligibility.recordSession(
                history = UsageHistory(),
                day = 0L,
                durationMillis = session - 1,
            ),
        )
    }

    @Test fun sessionsOnTheSameDayCountOneDay() {
        val history = played(
            days = listOf(
                3L,
                3L,
                3L,
            ),
        )
        assertEquals(
            UsageHistory(
                firstPlayDay = 3L,
                lastPlayDay = 3L,
                playDays = 1,
                sessions = 3,
            ),
            history,
        )
    }

    @Test fun twoUsesAreNeverEnough() {
        assertFalse(
            ReviewEligibility.isEligible(
                history = played(
                    days = listOf(
                        0L,
                        10L,
                    ),
                ),
                today = 30L,
            ),
        )
    }

    @Test fun manySessionsOnFewDaysAreNotEnough() {
        assertFalse(
            ReviewEligibility.isEligible(
                history = played(
                    days = List(
                        size = 10,
                    ) { it / 5L },
                ),
                today = 30L,
            ),
        )
    }

    @Test fun frequentPlayersAreAskedAfterTheFirstWeek() {
        assertFalse(
            ReviewEligibility.isEligible(
                history = frequent,
                today = 6L,
            ),
        )
        assertTrue(
            ReviewEligibility.isEligible(
                history = frequent,
                today = 7L,
            ),
        )
    }

    @Test fun promptsAreSpacedAndLimited() {
        val prompted = ReviewEligibility.recordPrompt(
            history = frequent,
            day = 10L,
        )
        assertFalse(
            ReviewEligibility.isEligible(
                history = prompted,
                today = 10L + ReviewEligibility.DAYS_BETWEEN_PROMPTS - 1,
            ),
        )
        assertTrue(
            ReviewEligibility.isEligible(
                history = prompted,
                today = 10L + ReviewEligibility.DAYS_BETWEEN_PROMPTS,
            ),
        )
        assertFalse(
            ReviewEligibility.isEligible(
                history = prompted.copy(
                    prompts = ReviewEligibility.MAX_PROMPTS,
                ),
                today = 1000L,
            ),
        )
    }
}

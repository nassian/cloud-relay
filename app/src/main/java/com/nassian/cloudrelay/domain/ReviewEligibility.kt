package com.nassian.cloudrelay.domain

/** On-device play history, used only to decide when to ask for a Google Play rating. */
data class UsageHistory(
    val firstPlayDay: Long? = null,
    val lastPlayDay: Long? = null,
    val playDays: Int = 0,
    val sessions: Int = 0,
    val lastPromptDay: Long? = null,
    val prompts: Int = 0,
)

/**
 * Asks only people who keep coming back: several real play sessions, spread over
 * several days, at least a week after their first one. Days are epoch days.
 */
object ReviewEligibility {
    const val MIN_SESSION_MILLIS = 5L * 60L * 1000L
    const val MIN_SESSIONS = 5
    const val MIN_PLAY_DAYS = 3
    const val MIN_DAYS_SINCE_FIRST_PLAY = 7L
    const val DAYS_BETWEEN_PROMPTS = 120L
    const val MAX_PROMPTS = 3

    fun qualifies(
        durationMillis: Long,
    ): Boolean = durationMillis >= MIN_SESSION_MILLIS

    fun recordSession(
        history: UsageHistory,
        day: Long,
        durationMillis: Long,
    ): UsageHistory = if (
        qualifies(
            durationMillis = durationMillis,
        )
    ) {
        history.copy(
            firstPlayDay = history.firstPlayDay ?: day,
            lastPlayDay = day,
            playDays = if (history.lastPlayDay == day) history.playDays else history.playDays + 1,
            sessions = history.sessions + 1,
        )
    } else {
        history
    }

    fun recordPrompt(
        history: UsageHistory,
        day: Long,
    ): UsageHistory = history.copy(
        lastPromptDay = day,
        prompts = history.prompts + 1,
    )

    fun isEligible(
        history: UsageHistory,
        today: Long,
    ): Boolean {
        val firstPlayDay = history.firstPlayDay ?: return false
        val frequent = history.sessions >= MIN_SESSIONS && history.playDays >= MIN_PLAY_DAYS
        val established = today - firstPlayDay >= MIN_DAYS_SINCE_FIRST_PLAY
        val lastPromptDay = history.lastPromptDay
        val promptAllowed = history.prompts < MAX_PROMPTS &&
            (lastPromptDay == null || today - lastPromptDay >= DAYS_BETWEEN_PROMPTS)
        return frequent && established && promptAllowed
    }
}

package com.nassian.cloudrelay.data

import android.content.Context
import com.nassian.cloudrelay.domain.UsageHistory

/** Private, on-device play counters. Never uploaded. */
class UsageStore(
    context: Context,
) {
    private val store = context.getSharedPreferences(
        "usage",
        Context.MODE_PRIVATE,
    )

    var history: UsageHistory
        get() = UsageHistory(
            firstPlayDay = day(
                key = "firstPlayDay",
            ),
            lastPlayDay = day(
                key = "lastPlayDay",
            ),
            playDays = store.getInt(
                "playDays",
                0,
            ),
            sessions = store.getInt(
                "sessions",
                0,
            ),
            lastPromptDay = day(
                key = "lastPromptDay",
            ),
            prompts = store.getInt(
                "prompts",
                0,
            ),
        )
        set(value) {
            store.edit()
                .putLong(
                    "firstPlayDay",
                    value.firstPlayDay ?: NO_DAY,
                )
                .putLong(
                    "lastPlayDay",
                    value.lastPlayDay ?: NO_DAY,
                )
                .putInt(
                    "playDays",
                    value.playDays,
                )
                .putInt(
                    "sessions",
                    value.sessions,
                )
                .putLong(
                    "lastPromptDay",
                    value.lastPromptDay ?: NO_DAY,
                )
                .putInt(
                    "prompts",
                    value.prompts,
                )
                .apply()
        }

    /** Set when a qualifying session ends, so the home screen can consider asking once. */
    var reviewPending: Boolean
        get() = store.getBoolean(
            "reviewPending",
            false,
        )
        set(value) {
            store.edit().putBoolean(
                "reviewPending",
                value,
            ).apply()
        }

    fun clear() {
        store.edit().clear().apply()
    }

    private fun day(
        key: String,
    ): Long? = store.getLong(
        key,
        NO_DAY,
    ).takeIf { it != NO_DAY }

    private companion object { const val NO_DAY = Long.MIN_VALUE }
}

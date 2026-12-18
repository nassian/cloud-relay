package com.nassian.cloudrelay.data

import android.content.Context
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.ControlsCorner
import com.nassian.cloudrelay.domain.ResolutionChoice
import com.nassian.cloudrelay.domain.XboxResolution

class PlayerPreferences(
    context: Context,
) {
    private val store = context.getSharedPreferences(
        "player",
        Context.MODE_PRIVATE,
    )
    var controlsCorner: ControlsCorner
        get() = ControlsCorner.entries.firstOrNull {
            it.name == store.getString(
                "controlsCorner",
                null,
            )
        } ?: if (
            store.getString(
                "controlsEdge",
                null,
            ) == "RIGHT"
        ) {
            ControlsCorner.TOP_RIGHT
        } else {
            ControlsCorner.TOP_LEFT
        }
        set(value) {
            store.edit().putString(
                "controlsCorner",
                value.name,
            ).remove(
                "controlsEdge",
            ).remove(
                "controlsHeight",
            ).apply()
        }
    var lastService: CloudService?
        get() = CloudService.fromId(
            id = store.getString(
                "lastService",
                null,
            ),
        )
        set(value) {
            store.edit().putString(
                "lastService",
                value?.name,
            ).apply()
        }
    var matchStreamRefreshRate: Boolean
        get() = store.getBoolean(
            "matchStreamRefreshRate",
            true,
        )
        set(value) {
            store.edit().putBoolean(
                "matchStreamRefreshRate",
                value,
            ).apply()
        }
    var showStreamStats: Boolean
        get() = store.getBoolean(
            "showStreamStats",
            false,
        )
        set(value) {
            store.edit().putBoolean(
                "showStreamStats",
                value,
            ).apply()
        }
    var xboxResolution: XboxResolution
        get() = XboxResolution.fromId(
            id = store.getString(
                "xboxResolution",
                null,
            ),
        )
        set(value) {
            store.edit().putString(
                "xboxResolution",
                value.id,
            ).apply()
        }
    var resolution: ResolutionChoice
        get() = ResolutionChoice.entries.find {
            it.name == store.getString(
                "resolution",
                null,
            )
        } ?: ResolutionChoice.DISPLAY
        set(value) {
            store.edit().putString(
                "resolution",
                value.name,
            ).apply()
        }
}

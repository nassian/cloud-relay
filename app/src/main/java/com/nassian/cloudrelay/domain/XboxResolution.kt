package com.nassian.cloudrelay.domain

/** Profiles supported by Xbox's browser streaming protocol, as used by Better xCloud. */
enum class XboxResolution(
    val id: String,
    val title: String,
    val pixels: Pixels?,
) {
    AUTOMATIC(
        id = "auto",
        title = "Automatic",
        pixels = null,
    ),
    HD(
        id = "720p",
        title = "720p · 1280 × 720",
        pixels = Pixels(
            width = 1280,
            height = 720,
        ),
    ),
    FULL_HD(
        id = "1080p",
        title = "1080p · 1920 × 1080",
        pixels = Pixels(
            width = 1920,
            height = 1080,
        ),
    ),
    FULL_HD_HQ(
        id = "1080p-hq",
        title = "1080p HQ · 1920 × 1080",
        pixels = Pixels(
            width = 1920,
            height = 1080,
        ),
    ),
    ;

    companion object {
        fun fromId(
            id: String?,
        ) = entries.firstOrNull { it.id == id } ?: FULL_HD
    }
}

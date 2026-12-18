package com.nassian.cloudrelay.domain

data class Pixels(
    val width: Int,
    val height: Int,
) {
    init {
        require(
            value = width > 0 && height > 0,
        )
    }
    override fun toString() = "$width × $height"
}
enum class ResolutionChoice(
    val title: String,
    val fixed: Pixels?,
) {
    DISPLAY(
        title = "Match display",
        fixed = null,
    ),
    HD(
        title = "HD",
        fixed = Pixels(
            width = 1280,
            height = 720,
        ),
    ),
    FULL_HD(
        title = "Full HD",
        fixed = Pixels(
            width = 1920,
            height = 1080,
        ),
    ),
    QHD(
        title = "QHD",
        fixed = Pixels(
            width = 2560,
            height = 1440,
        ),
    ),
    UHD(
        title = "4K",
        fixed = Pixels(
            width = 3840,
            height = 2160,
        ),
    ),
    ;

    fun target(
        display: Pixels,
    ) = fixed ?: display
}

data class StreamSample(
    val received: Pixels,
    val fps: Double?,
)
data class SessionState(
    val display: Pixels? = null,
    val target: Pixels? = null,
    val sample: StreamSample? = null,
    val choice: ResolutionChoice = ResolutionChoice.DISPLAY,
) {
    val native get() = sample != null && sample.received == display
    val needsNewSession get() = display != null && target != choice.target(
        display = display,
    )
    fun displayChanged(
        size: Pixels,
    ) = copy(
        display = size,
        target = target ?: choice.target(
            display = size,
        ),
    )
    fun sessionStarted() = copy(
        target = display?.let(
            block = choice::target,
        ),
        sample = null,
    )
}

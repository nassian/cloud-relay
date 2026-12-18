package com.nassian.cloudrelay.domain

import java.net.URI
import java.util.Locale

enum class CloudService(
    val title: String,
    val home: String,
    private val domain: String,
) {
    BOOSTEROID(
        title = "Boosteroid",
        home = "https://cloud.boosteroid.com/",
        domain = "boosteroid.com",
    ),
    GEFORCE_NOW(
        title = "GeForce NOW",
        home = "https://play.geforcenow.com/",
        domain = "geforcenow.com",
    ),
    XBOX_CLOUD_GAMING(
        title = "Xbox Cloud Gaming",
        home = "https://play.xbox.com/",
        domain = "xbox.com",
    ),
    ;

    fun owns(
        url: String?,
    ): Boolean = runCatching {
        val uri = URI(
            url ?: return false,
        )
        val host = uri.host?.lowercase(
            locale = Locale.ROOT,
        ) ?: return false
        uri.scheme.equals(
            other = "https",
            ignoreCase = true,
        ) && (
            host == domain || host.endsWith(
                suffix = ".$domain",
            )
            )
    }.getOrDefault(
        defaultValue = false,
    )

    fun isBoosteroidStream(
        url: String?,
    ) = this == BOOSTEROID && owns(
        url = url,
    ) &&
        runCatching {
            URI(
                url,
            ).path.startsWith(
                prefix = "/static/streaming/",
            )
        }.getOrDefault(
            defaultValue = false,
        )

    companion object {
        fun fromId(
            id: String?,
        ) = entries.firstOrNull { it.name == id }
    }
}

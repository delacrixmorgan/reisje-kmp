package com.dontsaybojio.reisje.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Where a link into the app goes. Widgets link to their route. */
sealed interface DeepLink {
    data class Route(val favouriteId: String) : DeepLink
    data object Home : DeepLink
}

/**
 * Links into the app: `reisje://route/<favourite id>` (a widget tap) and `reisje://home`.
 * The hosts hand every incoming URL to [open] (Android: MainActivity's intent; iOS: SceneDelegate);
 * the shared navigation takes it from [pending] and calls [consume].
 */
object DeepLinks {
    const val SCHEME = "reisje"

    fun route(favouriteId: String): String = "$SCHEME://route/$favouriteId"

    const val HOME = "$SCHEME://home"

    private val ID = Regex("[A-Za-z0-9_-]{1,64}")

    fun parse(url: String?): DeepLink? {
        val prefix = "$SCHEME://"
        val text = url?.trim() ?: return null
        if (!text.startsWith(prefix, ignoreCase = true)) return null
        val parts = text.substring(prefix.length).substringBefore('?').trimEnd('/').split('/')
        return when {
            parts == listOf("home") -> DeepLink.Home
            parts.size == 2 && parts[0] == "route" && ID.matches(parts[1]) -> DeepLink.Route(parts[1])
            else -> null
        }
    }

    private val state = MutableStateFlow<DeepLink?>(null)
    val pending: StateFlow<DeepLink?> = state.asStateFlow()

    /** Queues [url] for the navigation; false if it isn't a Reisje link. */
    fun open(url: String?): Boolean {
        val link = parse(url) ?: return false
        state.value = link
        return true
    }

    fun consume() {
        state.value = null
    }
}

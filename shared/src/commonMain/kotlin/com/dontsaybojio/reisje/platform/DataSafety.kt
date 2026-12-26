package com.dontsaybojio.reisje.platform

import com.dontsaybojio.reisje.data.FavouritesRepository
import kotlinx.coroutines.flow.first

/** Whether something other than the user's own Delete can take their routes away. */
enum class DataSafety {
    /** An app: they stay until it's deleted. Also a website that was installed. */
    Safe,

    /** They're in this browser, and go when its data is cleared. */
    InBrowser,

    /** The same, and the browser clears it by itself: Safari does after a week without a visit. */
    Expires,
}

/** Asked again every time: a website can be opened in a tab and as an installed app. */
expect fun dataSafety(): DataSafety

/** Asks the browser not to clear the app's data when it needs the space. Nothing to ask on a phone. */
internal expect fun askToKeepData()

/**
 * Asks at the moments that make sense: when a route has just been added (Firefox shows the question to the
 * user), and at the start of an installed website, which browsers are quicker to say yes to.
 */
internal suspend fun keepDataOf(
    favourites: FavouritesRepository,
    installed: Boolean = dataSafety() == DataSafety.Safe,
    ask: () -> Unit = ::askToKeepData,
) {
    favourites.ready.first { it }
    var known = if (installed) 0 else favourites.favourites.value.size
    favourites.favourites.collect {
        if (it.size > known) ask()
        known = it.size
    }
}

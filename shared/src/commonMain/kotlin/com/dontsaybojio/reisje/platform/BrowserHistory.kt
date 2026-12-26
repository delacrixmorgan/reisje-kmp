package com.dontsaybojio.reisje.platform

import androidx.compose.runtime.Composable
import com.dontsaybojio.reisje.Screen

/**
 * The screens that were open when the browser reloaded the page. Null when it's a new visit, and on
 * phones: Android restores the back stack itself, and iOS starts over.
 */
internal expect fun screensToRestore(): List<Screen>?

/**
 * Web: the browser's Back and Forward follow [backStack], and the other way round. [openable] gives the
 * part of an earlier stack that can still be shown. Does nothing on phones.
 */
@Composable
internal expect fun FollowBrowserHistory(backStack: MutableList<Screen>, openable: (List<Screen>) -> List<Screen>)

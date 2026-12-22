package com.dontsaybojio.reisje.platform

import androidx.compose.runtime.Composable
import com.dontsaybojio.reisje.Screen

internal actual fun screensToRestore(): List<Screen>? = null

@Composable
internal actual fun FollowBrowserHistory(backStack: MutableList<Screen>, openable: (List<Screen>) -> List<Screen>) {}

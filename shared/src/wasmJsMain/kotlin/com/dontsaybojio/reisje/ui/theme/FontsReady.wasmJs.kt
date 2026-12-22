package com.dontsaybojio.reisje.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.awaitPendingResourceStateLoads
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalResourceApi::class)
@Composable
actual fun rememberFontsReady(): Boolean {
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // A font that fails counts as loaded. One that never answers mustn't hold up the app: it's swapped in later.
        withTimeoutOrNull(MAX_WAIT) { awaitPendingResourceStateLoads() }
        ready = true
    }
    return ready
}

private val MAX_WAIT = 10.seconds

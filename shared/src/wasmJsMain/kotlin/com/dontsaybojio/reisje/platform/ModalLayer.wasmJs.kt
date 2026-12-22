package com.dontsaybojio.reisje.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

/** Longer than a bottom dialog takes to slide away. */
private const val CLOSING_MS = 260L

/** Compose's own dialog, for its layer only: the scrim, the animations and Escape are the bottom dialog's. */
@OptIn(ExperimentalComposeUiApi::class)
private val LayerOnly = DialogProperties(
    dismissOnBackPress = false,
    dismissOnClickOutside = false,
    usePlatformDefaultWidth = false,
    usePlatformInsets = false,
    useSoftwareKeyboardInset = false,
    scrimColor = Color.Transparent,
    animateTransition = false,
)

@Composable
actual fun BoxScope.ModalLayer(visible: Boolean, content: @Composable BoxScope.(visible: Boolean) -> Unit) {
    var open by remember { mutableStateOf(visible) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            open = true
            // Closed for one frame, so there's something to animate from. The first wait ends just before that frame is drawn.
            repeat(2) { withFrameNanos { } }
            shown = true
        } else {
            shown = false
            delay(CLOSING_MS)
            open = false
        }
    }
    if (open) Dialog(onDismissRequest = {}, properties = LayerOnly) { Box(Modifier.fillMaxSize()) { content(shown) } }
}

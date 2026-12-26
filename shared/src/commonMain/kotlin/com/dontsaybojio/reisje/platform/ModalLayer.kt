package com.dontsaybojio.reisje.platform

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable

/**
 * What a bottom dialog is drawn in. On the web that's a layer of its own over the page, so Tab and screen
 * readers stay inside the dialog; on phones it's the screen's own box. [content] gets whether it should show
 * itself: a moment later than [visible] on the web, where the layer opens first.
 */
@Composable
expect fun BoxScope.ModalLayer(visible: Boolean, content: @Composable BoxScope.(visible: Boolean) -> Unit)

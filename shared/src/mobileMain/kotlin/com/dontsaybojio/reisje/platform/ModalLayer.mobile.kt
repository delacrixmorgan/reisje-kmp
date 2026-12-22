package com.dontsaybojio.reisje.platform

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable

@Composable
actual fun BoxScope.ModalLayer(visible: Boolean, content: @Composable BoxScope.(visible: Boolean) -> Unit) = content(visible)

package com.dontsaybojio.reisje.ui.theme

import androidx.compose.runtime.Composable

/**
 * False while Figtree is still downloading, which only happens on the web. Text drawn before that is
 * in another font, which lacks some of our characters. Call it inside [ReisjeTheme], which loads Figtree.
 */
@Composable
expect fun rememberFontsReady(): Boolean

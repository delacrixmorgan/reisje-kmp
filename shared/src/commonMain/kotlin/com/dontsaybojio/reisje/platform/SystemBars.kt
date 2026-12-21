package com.dontsaybojio.reisje.platform

import androidx.compose.runtime.Composable

/**
 * Sets the status bar's icons: light ones over a dark or coloured top (Route's blue, green and ink
 * headers, dark theme), dark ones otherwise. Call it once, from the screen that owns the window
 * (`App`), with the value for the screen on top of the back stack.
 */
@Composable
expect fun StatusBarIcons(light: Boolean)

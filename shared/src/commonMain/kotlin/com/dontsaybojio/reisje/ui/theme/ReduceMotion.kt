package com.dontsaybojio.reisje.ui.theme

import androidx.compose.runtime.Composable

/**
 * Whether the system asks for less motion: iOS "Reduce Motion", Android "Remove animations".
 * Read once per composition; a change while the app is open applies on the next launch.
 */
@Composable
expect fun rememberReduceMotion(): Boolean

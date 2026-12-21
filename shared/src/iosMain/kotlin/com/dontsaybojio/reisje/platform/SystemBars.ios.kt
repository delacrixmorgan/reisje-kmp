package com.dontsaybojio.reisje.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import com.dontsaybojio.reisje.RootViewControllers

@Composable
actual fun StatusBarIcons(light: Boolean) {
    SideEffect { RootViewControllers.current?.lightStatusBar = light }
}

package com.dontsaybojio.reisje.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.dontsaybojio.reisje.RootViewControllers
import com.dontsaybojio.reisje.data.AppLanguage
import com.dontsaybojio.reisje.data.AppTheme
import platform.Foundation.NSBundle
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIUserInterfaceStyle

/** Where iOS keeps an app's own language: Settings › Apps › Reisje › Language writes the same key. */
internal const val LANGUAGES = "AppleLanguages"

@Composable
actual fun ProvideAppLanguage(language: AppLanguage?, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val current = remember(density, language) {
        // During composition: the strings below are read from the preferred languages straight after this.
        if (language != null && ownLanguage() != language) {
            NSUserDefaults.standardUserDefaults.setObject(listOf(language.tag), LANGUAGES)
        }
        // A changed preference doesn't recompose anything by itself. Every string does read the density,
        // so a new (but identical) one makes them all look up their language again.
        SameDensity(density)
    }
    CompositionLocalProvider(LocalDensity provides current, content = content)
}

/** Not a data class on purpose: each instance counts as a change. */
private class SameDensity(density: Density) : Density by density

actual fun startLanguage(stored: AppLanguage?): AppLanguage? = ownLanguage()

/** The language set for this app only, by Reisje or in iOS Settings; null when it follows the phone. */
private fun ownLanguage(): AppLanguage? {
    val domain = NSBundle.mainBundle.bundleIdentifier?.let { NSUserDefaults.standardUserDefaults.persistentDomainForName(it) }
    return AppLanguage.fromTag((domain?.get(LANGUAGES) as? List<*>)?.firstOrNull() as? String)
}

@Composable
actual fun SystemTheme(theme: AppTheme, dark: Boolean) {
    SideEffect {
        RootViewControllers.current?.overrideUserInterfaceStyle = when (theme) {
            AppTheme.Auto -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
            AppTheme.Light -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
            AppTheme.Dark -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
        }
    }
}

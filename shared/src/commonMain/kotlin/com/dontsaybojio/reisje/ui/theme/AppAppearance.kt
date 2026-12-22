package com.dontsaybojio.reisje.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.dontsaybojio.reisje.data.AppSettings
import com.dontsaybojio.reisje.data.AppTheme
import com.dontsaybojio.reisje.platform.ProvideAppLanguage
import com.dontsaybojio.reisje.platform.ProvideTextSize
import com.dontsaybojio.reisje.platform.SystemTheme

/** [ReisjeTheme] in the language and theme picked in Settings: the outermost layer of every window. */
@Composable
fun AppAppearance(settings: AppSettings, content: @Composable () -> Unit) = ProvideTextSize {
    ProvideAppLanguage(settings.language) {
        val dark = when (settings.theme) {
            AppTheme.Auto -> isSystemInDarkTheme()
            AppTheme.Light -> false
            AppTheme.Dark -> true
        }
        SystemTheme(settings.theme, dark)
        ReisjeTheme(darkTheme = dark, content = content)
    }
}

package com.dontsaybojio.reisje.platform

import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import android.view.View
import android.view.WindowInsetsController
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import com.dontsaybojio.reisje.data.AppLanguage
import com.dontsaybojio.reisje.data.AppTheme
import java.util.Locale

@Composable
actual fun ProvideAppLanguage(language: AppLanguage?, content: @Composable () -> Unit) {
    // The activity's own configuration always has the phone's languages: only the copy is changed.
    val phone = LocalConfiguration.current
    val configuration = remember(phone, language) {
        Configuration(phone).apply { if (language != null) setLocale(Locale.forLanguageTag(language.tag)) }
            // During composition: the strings below are read from the default locale straight after this.
            .also { LocaleList.setDefault(it.locales) }
    }
    CompositionLocalProvider(LocalConfiguration provides configuration, content = content)
}

actual fun startLanguage(stored: AppLanguage?): AppLanguage? = stored

@Composable
actual fun SystemTheme(theme: AppTheme, dark: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = view.context.findActivity()?.window ?: return@SideEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val flag = WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.insetsController?.setSystemBarsAppearance(if (dark) 0 else flag, flag)
        } else {
            @Suppress("DEPRECATION")
            val flag = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = window.decorView.systemUiVisibility.let { if (dark) it and flag.inv() else it or flag }
        }
    }
}

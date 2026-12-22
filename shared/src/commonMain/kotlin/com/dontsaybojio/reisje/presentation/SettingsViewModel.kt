package com.dontsaybojio.reisje.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dontsaybojio.reisje.data.AppLanguage
import com.dontsaybojio.reisje.data.AppSettings
import com.dontsaybojio.reisje.data.AppTheme
import com.dontsaybojio.reisje.data.SettingsRepository
import com.dontsaybojio.reisje.data.runCatchingNonCancellation
import com.dontsaybojio.reisje.platform.loadTexts
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Settings: the choices apply at once, in every open window and in the widgets. */
class SettingsViewModel(private val repository: SettingsRepository, private val appReset: AppReset) : ViewModel() {
    val settings: StateFlow<AppSettings> = repository.settings

    /** On the web it waits for the texts. Without a connection to get them, the language stays as it was. */
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            runCatchingNonCancellation { loadTexts(language) }.onSuccess { repository.update { it.copy(language = language) } }
        }
    }

    fun setTheme(theme: AppTheme) = repository.update { it.copy(theme = theme) }

    /** Reset app, after its dialog. The navigation goes to Welcome when it's done ([AppReset.finished]). */
    fun resetApp() = appReset.start()
}

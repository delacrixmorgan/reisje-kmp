package com.dontsaybojio.reisje.platform

import androidx.compose.runtime.Composable
import com.dontsaybojio.reisje.data.AppLanguage
import com.dontsaybojio.reisje.data.AppTheme

/**
 * Shows [content] in [language] (null: the phone's), and switches at once when it changes: the screens
 * keep their state. Compose resources have no language parameter, they ask the platform, so this
 * changes the language the platform reports for this app.
 */
@Composable
expect fun ProvideAppLanguage(language: AppLanguage?, content: @Composable () -> Unit)

/**
 * Loads every text in [language], so the screens can switch to it at once. Only the web has to: it downloads
 * them, and a text that isn't there yet is drawn as nothing. Throws when that fails (no connection).
 */
expect suspend fun loadTexts(language: AppLanguage)

/**
 * The language to start with, given the one [stored] by Settings. iOS has its own per-app language in
 * the Settings app, which may have changed since; Android gives back [stored].
 */
expect fun startLanguage(stored: AppLanguage?): AppLanguage?

/**
 * Matches what the system draws around the app (Android's navigation buttons; iOS's keyboard and
 * prompts) to [theme]. [dark] is what it comes down to right now.
 */
@Composable
expect fun SystemTheme(theme: AppTheme, dark: Boolean)

/**
 * The text size set in the browser: Compose takes it from the phone, but not from a browser.
 * Zooming works without this.
 */
@Composable
expect fun ProvideTextSize(content: @Composable () -> Unit)

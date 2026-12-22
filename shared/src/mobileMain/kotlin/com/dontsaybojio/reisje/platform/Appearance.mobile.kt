package com.dontsaybojio.reisje.platform

import androidx.compose.runtime.Composable
import com.dontsaybojio.reisje.data.AppLanguage

/** Nothing to do: the texts are in the app. */
actual suspend fun loadTexts(language: AppLanguage) {}

@Composable
actual fun ProvideTextSize(content: @Composable () -> Unit) = content()

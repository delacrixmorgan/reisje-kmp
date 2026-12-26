package com.dontsaybojio.reisje.ui.settings

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.unit.dp
import com.dontsaybojio.reisje.Screen
import com.dontsaybojio.reisje.data.AppLanguage
import com.dontsaybojio.reisje.data.AppTheme
import com.dontsaybojio.reisje.di.phoneLanguage
import com.dontsaybojio.reisje.platform.AppLinks
import com.dontsaybojio.reisje.platform.AppVersion
import com.dontsaybojio.reisje.platform.DataSafety
import com.dontsaybojio.reisje.platform.LinkOpener
import com.dontsaybojio.reisje.platform.Platform
import com.dontsaybojio.reisje.platform.currentPlatform
import com.dontsaybojio.reisje.platform.dataSafety
import com.dontsaybojio.reisje.platform.openFirst
import com.dontsaybojio.reisje.presentation.SettingsViewModel
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.action_cancel
import com.dontsaybojio.reisje.resources.action_reset
import com.dontsaybojio.reisje.resources.app_name
import com.dontsaybojio.reisje.resources.cd_close
import com.dontsaybojio.reisje.resources.info_developer
import com.dontsaybojio.reisje.resources.info_source_code
import com.dontsaybojio.reisje.resources.language_dutch
import com.dontsaybojio.reisje.resources.language_english
import com.dontsaybojio.reisje.resources.link_failed_body
import com.dontsaybojio.reisje.resources.link_failed_body_web
import com.dontsaybojio.reisje.resources.link_failed_title
import com.dontsaybojio.reisje.resources.rate_not_in_store_body
import com.dontsaybojio.reisje.resources.rate_not_in_store_title
import com.dontsaybojio.reisje.resources.reset_body_android
import com.dontsaybojio.reisje.resources.reset_body_ios
import com.dontsaybojio.reisje.resources.reset_body_web
import com.dontsaybojio.reisje.resources.reset_title
import com.dontsaybojio.reisje.resources.settings_app_info
import com.dontsaybojio.reisje.resources.settings_language
import com.dontsaybojio.reisje.resources.settings_privacy_policy
import com.dontsaybojio.reisje.resources.settings_rate_us
import com.dontsaybojio.reisje.resources.settings_reset
import com.dontsaybojio.reisje.resources.settings_send_feedback
import com.dontsaybojio.reisje.resources.settings_theme
import com.dontsaybojio.reisje.resources.settings_version
import com.dontsaybojio.reisje.resources.storage_body_expires
import com.dontsaybojio.reisje.resources.storage_body_in_browser
import com.dontsaybojio.reisje.resources.storage_title
import com.dontsaybojio.reisje.resources.theme_auto
import com.dontsaybojio.reisje.resources.theme_dark
import com.dontsaybojio.reisje.resources.theme_light
import com.dontsaybojio.reisje.resources.title_glossary
import com.dontsaybojio.reisje.resources.title_methodology
import com.dontsaybojio.reisje.resources.title_settings
import com.dontsaybojio.reisje.resources.title_style_guide
import com.dontsaybojio.reisje.ui.components.BottomDialog
import com.dontsaybojio.reisje.ui.components.DestructiveDialog
import com.dontsaybojio.reisje.ui.components.Divider
import com.dontsaybojio.reisje.ui.components.LinkRow
import com.dontsaybojio.reisje.ui.components.ListCard
import com.dontsaybojio.reisje.ui.components.PillButton
import com.dontsaybojio.reisje.ui.components.PillStyle
import com.dontsaybojio.reisje.ui.components.RadioRow
import com.dontsaybojio.reisje.ui.components.ReisjeIcon
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The bottom dialogs Settings can show. Saved by name, so an open one survives a rotation. */
private enum class Sheet { Language, Theme, AppInfo, NotInStore, LinkFailed, Storage, Reset }

/**
 * Settings, from Home's top right: language and theme, what the app shows and where it comes from,
 * the ways to reach us, and Reset app. The version is at the bottom.
 */
@Composable
fun SettingsScreen(
    links: LinkOpener,
    version: AppVersion,
    onBack: () -> Unit,
    onOpen: (Screen) -> Unit,
    vm: SettingsViewModel = koinViewModel(),
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val language = settings.language ?: phoneLanguage()
    var sheet by rememberSaveable { mutableStateOf<Sheet?>(null) }
    // Kept while the dialog closes, so its text doesn't disappear first.
    var failedAddress by rememberSaveable { mutableStateOf("") }
    val close = { sheet = null }
    val dataSafety = remember { dataSafety() }

    fun open(url: String, address: String = url) = links.open(url) {
        failedAddress = address
        sheet = Sheet.LinkFailed
    }

    SettingsPage(
        title = stringResource(Res.string.title_settings),
        onBack = onBack,
        overlay = {
            ChoiceDialog(
                visible = sheet == Sheet.Language,
                title = stringResource(Res.string.settings_language),
                options = AppLanguage.entries,
                selected = language,
                label = { stringResource(it.label) },
                onSelect = vm::setLanguage,
                onDismiss = close,
            )
            ChoiceDialog(
                visible = sheet == Sheet.Theme,
                title = stringResource(Res.string.settings_theme),
                options = AppTheme.entries,
                selected = settings.theme,
                label = { stringResource(it.label) },
                onSelect = vm::setTheme,
                onDismiss = close,
            )
            BottomDialog(visible = sheet == Sheet.AppInfo, onDismiss = close) {
                DialogTitle(stringResource(Res.string.settings_app_info))
                LinkRow(stringResource(Res.string.info_developer), { close(); open(AppLinks.DEVELOPER) }, icon = ReisjeIcon.External, padding = 0.dp)
                Divider()
                LinkRow(stringResource(Res.string.info_source_code), { close(); open(AppLinks.SOURCE_CODE) }, icon = ReisjeIcon.External, padding = 0.dp)
                Divider()
                LinkRow(stringResource(Res.string.title_style_guide), { close(); onOpen(Screen.StyleGuide) }, padding = 0.dp)
            }
            MessageDialog(
                visible = sheet == Sheet.NotInStore,
                title = stringResource(Res.string.rate_not_in_store_title),
                body = stringResource(Res.string.rate_not_in_store_body),
                onDismiss = close,
            )
            MessageDialog(
                visible = sheet == Sheet.LinkFailed,
                title = stringResource(Res.string.link_failed_title),
                body = stringResource(if (currentPlatform == Platform.Web) Res.string.link_failed_body_web else Res.string.link_failed_body),
                address = failedAddress,
                onDismiss = close,
            )
            MessageDialog(
                visible = sheet == Sheet.Storage,
                title = stringResource(Res.string.storage_title),
                body = stringResource(if (dataSafety == DataSafety.Expires) Res.string.storage_body_expires else Res.string.storage_body_in_browser),
                onDismiss = close,
            )
            DestructiveDialog(
                visible = sheet == Sheet.Reset,
                title = stringResource(Res.string.reset_title),
                // iOS doesn't let an app remove its widgets, so there it says to do that by hand.
                body = stringResource(
                    when (currentPlatform) {
                        Platform.Android -> Res.string.reset_body_android
                        Platform.Ios -> Res.string.reset_body_ios
                        Platform.Web -> Res.string.reset_body_web
                    },
                ),
                confirm = stringResource(Res.string.action_reset),
                cancel = stringResource(Res.string.action_cancel),
                onConfirm = { close(); vm.resetApp() },
                onCancel = close,
            )
        },
    ) {
        ListCard {
            LinkRow(stringResource(Res.string.settings_language), { sheet = Sheet.Language }, value = stringResource(language.label))
            Divider(inset = Spacing.s16)
            LinkRow(stringResource(Res.string.settings_theme), { sheet = Sheet.Theme }, value = stringResource(settings.theme.label))
        }
        Spacer(Modifier.size(Spacing.s16))
        ListCard {
            LinkRow(stringResource(Res.string.title_glossary), { onOpen(Screen.Glossary) })
            Divider(inset = Spacing.s16)
            LinkRow(stringResource(Res.string.title_methodology), { onOpen(Screen.Methodology) })
            Divider(inset = Spacing.s16)
            LinkRow(stringResource(Res.string.settings_app_info), { sheet = Sheet.AppInfo })
            // In a browser that isn't as obvious as in an app, and it can matter.
            if (dataSafety != DataSafety.Safe) {
                Divider(inset = Spacing.s16)
                LinkRow(stringResource(Res.string.storage_title), { sheet = Sheet.Storage })
            }
        }
        Spacer(Modifier.size(Spacing.s16))
        ListCard {
            LinkRow(stringResource(Res.string.settings_privacy_policy), { open(AppLinks.PRIVACY_POLICY) }, icon = ReisjeIcon.External)
            Divider(inset = Spacing.s16)
            LinkRow(
                stringResource(Res.string.settings_send_feedback),
                { open(AppLinks.feedback, address = AppLinks.FEEDBACK_EMAIL) },
                icon = ReisjeIcon.External,
            )
            // The web has no store to rate it in.
            if (currentPlatform != Platform.Web) {
                Divider(inset = Spacing.s16)
                LinkRow(
                    stringResource(Res.string.settings_rate_us),
                    { links.openFirst(AppLinks.rate(currentPlatform)) { sheet = Sheet.NotInStore } },
                    icon = ReisjeIcon.External,
                )
            }
        }
        Spacer(Modifier.size(Spacing.s16))
        ListCard {
            LinkRow(stringResource(Res.string.settings_reset), { sheet = Sheet.Reset }, icon = ReisjeIcon.Trash, destructive = true)
        }
        Spacer(Modifier.size(Spacing.s24))
        Text(
            stringResource(Res.string.settings_version, stringResource(Res.string.app_name), version.name, version.build),
            ReisjeTheme.type.meta,
            Modifier.fillMaxWidth(),
            color = ReisjeTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

private val AppLanguage.label: StringResource
    get() = when (this) {
        AppLanguage.English -> Res.string.language_english
        AppLanguage.Dutch -> Res.string.language_dutch
    }

private val AppTheme.label: StringResource
    get() = when (this) {
        AppTheme.Auto -> Res.string.theme_auto
        AppTheme.Light -> Res.string.theme_light
        AppTheme.Dark -> Res.string.theme_dark
    }

@Composable
private fun DialogTitle(text: String) {
    Text(text, ReisjeTheme.type.titleL, Modifier.semantics { heading() })
    Spacer(Modifier.size(Spacing.s12))
}

/** Radio buttons in a bottom dialog. A choice applies at once and closes it. */
@Composable
private fun <T> BoxScope.ChoiceDialog(
    visible: Boolean,
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    BottomDialog(visible, onDismiss) {
        DialogTitle(title)
        Column(Modifier.selectableGroup()) {
            options.forEachIndexed { i, option ->
                if (i > 0) Divider()
                RadioRow(label(option), selected = option == selected, onClick = { onSelect(option); onDismiss() })
            }
        }
    }
}

/** Something that can't be opened from here. [address] can be selected and copied. */
@Composable
private fun BoxScope.MessageDialog(visible: Boolean, title: String, body: String, onDismiss: () -> Unit, address: String? = null) {
    BottomDialog(visible, onDismiss) {
        DialogTitle(title)
        Text(body, ReisjeTheme.type.body, color = ReisjeTheme.colors.textBody)
        if (address != null) {
            Spacer(Modifier.size(Spacing.s12))
            SelectionContainer { Text(address, ReisjeTheme.type.routeName) }
        }
        Spacer(Modifier.size(Spacing.s24))
        PillButton(stringResource(Res.string.cd_close), onDismiss, Modifier.fillMaxWidth(), style = PillStyle.Tonal)
    }
}

package com.dontsaybojio.reisje.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.cd_back
import com.dontsaybojio.reisje.ui.components.PageTitleBar
import com.dontsaybojio.reisje.ui.components.ReisjeIcon
import com.dontsaybojio.reisje.ui.components.SectionHeader
import com.dontsaybojio.reisje.ui.components.Text
import com.dontsaybojio.reisje.ui.components.pageWidth
import com.dontsaybojio.reisje.ui.components.screenKeys
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** A page under Settings: Back and a title, then one scrolling column. [overlay] is drawn over it (dialogs). */
@Composable
internal fun SettingsPage(
    title: String,
    onBack: () -> Unit,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize().background(ReisjeTheme.colors.background).screenKeys(scroll)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets(top = Spacing.s12)))
                .pageWidth()
                .padding(bottom = Spacing.s28),
        ) {
            PageTitleBar(title, ReisjeIcon.ArrowLeft, stringResource(Res.string.cd_back), onBack)
            Spacer(Modifier.size(Spacing.s20))
            Column(Modifier.padding(horizontal = Spacing.screen), content = content)
        }
        overlay()
    }
}

/** A heading with what belongs to it, and the space before the next one. */
@Composable
internal fun PageSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    SectionHeader(title)
    Spacer(Modifier.size(Spacing.s10))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s10), content = content)
    Spacer(Modifier.size(Spacing.s24))
}

/** A paragraph on the page itself, in line with the section titles. */
@Composable
internal fun Paragraph(text: String, modifier: Modifier = Modifier) {
    Text(text, ReisjeTheme.type.body, modifier.padding(horizontal = Spacing.s4), color = ReisjeTheme.colors.textBody)
}

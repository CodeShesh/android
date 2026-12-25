package net.shesh.android.ui.transfer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.InlineMessage
import net.shesh.android.ui.components.NavigationHeader
import net.shesh.android.ui.theme.SheshTheme

internal val TransferTile = 40.dp
internal val TransferGlyph = 22.dp
internal val TransferBlockGap = 16.dp
private val SectionLabelGap = 6.dp

@Composable
internal fun TransferPage(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    bottomBar: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = SheshTheme.spacing
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SheshTheme.colors.page)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        NavigationHeader(title = title, backLabel = backLabel, onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = spacing.groupMargin, end = spacing.groupMargin, top = spacing.md, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(TransferBlockGap),
            content = content,
        )
        bottomBar()
    }
}

@Composable
internal fun TransferSection(
    label: String,
    modifier: Modifier = Modifier,
    isHeading: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = SectionLabelGap),
        verticalArrangement = Arrangement.spacedBy(SectionLabelGap),
    ) {
        Text(
            text = label,
            modifier = Modifier
                .padding(horizontal = SheshTheme.spacing.rowInset)
                .semantics { if (isHeading) heading() },
            style = SheshTheme.type.sectionLabel,
            color = SheshTheme.colors.ink2,
        )
        content()
    }
}

@Composable
internal fun TransferNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(horizontal = SheshTheme.spacing.rowInset),
        style = SheshTheme.type.caption,
        color = SheshTheme.colors.ink2,
    )
}

@Composable
internal fun TransferError(code: String?) {
    if (code != null) {
        InlineMessage(
            text = stringResource(ErrorText.of(code)),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

package net.shesh.android.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.ui.components.topDivider
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

enum class MainTab { CODES, ACCOUNT, SETTINGS }

private val BottomBarHeight = 56.dp
private val NavIconSize = 22.dp

private fun MainTab.icon(): ImageVector = when (this) {
    MainTab.CODES -> SheshIcons.Key
    MainTab.ACCOUNT -> SheshIcons.User
    MainTab.SETTINGS -> SheshIcons.Settings
}

private fun MainTab.labelRes(): Int = when (this) {
    MainTab.CODES -> R.string.nav_codes
    MainTab.ACCOUNT -> R.string.nav_account
    MainTab.SETTINGS -> R.string.nav_settings
}

@Composable
fun MainBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.page)
            .topDivider(colors.line)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 6.dp)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MainTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val contentColor = if (isSelected) colors.accentText else colors.ink3
            Column(
                modifier = Modifier
                    .weight(1f)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) })
                    .heightIn(min = BottomBarHeight)
                    .padding(top = 7.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(imageVector = tab.icon(), contentDescription = null, modifier = Modifier.size(NavIconSize), tint = contentColor)
                Text(
                    text = stringResource(tab.labelRes()),
                    style = SheshTheme.type.tabLabel,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

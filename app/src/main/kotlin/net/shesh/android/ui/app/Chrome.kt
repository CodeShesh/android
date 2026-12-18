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

enum class MainTab { CODES, PHONES, ACCOUNT }

private val BottomBarHeight = 58.dp
private val NavIconSize = 20.dp

private fun MainTab.icon(): ImageVector = when (this) {
    MainTab.CODES -> SheshIcons.Shield
    MainTab.PHONES -> SheshIcons.Phone
    MainTab.ACCOUNT -> SheshIcons.User
}

private fun MainTab.labelRes(): Int = when (this) {
    MainTab.CODES -> R.string.nav_codes
    MainTab.PHONES -> R.string.nav_phones
    MainTab.ACCOUNT -> R.string.nav_account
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
            .background(colors.bgSecondary)
            .topDivider(colors.border)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 6.dp)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MainTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val contentColor = if (isSelected) colors.accentLight else colors.textSecondary
            Column(
                modifier = Modifier
                    .weight(1f)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) })
                    .heightIn(min = BottomBarHeight)
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(imageVector = tab.icon(), contentDescription = null, modifier = Modifier.size(NavIconSize), tint = contentColor)
                Text(
                    text = stringResource(tab.labelRes()),
                    style = SheshTheme.type.navLabel,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

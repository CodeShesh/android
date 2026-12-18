package net.shesh.android.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

enum class MainTab { CODES, PHONES, ACCOUNT }

@Composable
fun MainBottomBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
}

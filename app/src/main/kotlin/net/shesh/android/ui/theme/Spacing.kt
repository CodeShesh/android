package net.shesh.android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class SheshSpacing(
    val xxs: Dp = 2.dp,
    val xs: Dp = 4.dp,
    val sm: Dp = 6.dp,
    val md: Dp = 8.dp,
    val lg: Dp = 12.dp,
    val xl: Dp = 16.dp,
    val xxl: Dp = 24.dp,
    val groupMargin: Dp = 12.dp,
    val rowInset: Dp = 16.dp,
    val groupGap: Dp = 22.dp,
    val codeRowMinHeight: Dp = 68.dp,
    val settingRowMinHeight: Dp = 50.dp,
    val topicRowMinHeight: Dp = 54.dp,
    val hairlineInset: Dp = 16.dp,
    val hairlineInsetTopic: Dp = 60.dp,
    val hairlineInsetCode: Dp = 68.dp,
    val hairlineInsetOption: Dp = 70.dp,
    val fieldHeight: Dp = 52.dp,
    val searchHeight: Dp = 40.dp,
    val authEdge: Dp = 28.dp,
    val touchTarget: Dp = 48.dp,
    val contentMaxWidth: Dp = 340.dp,
) {
    val screenEdge: Dp get() = rowInset
}

val LocalSheshSpacing = staticCompositionLocalOf { SheshSpacing() }

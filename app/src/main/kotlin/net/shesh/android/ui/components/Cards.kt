package net.shesh.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import net.shesh.android.ui.theme.SheshTheme

@Composable
fun SheshCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = SheshTheme.shapes.group,
    background: Color = groupContainerColor(),
    borderColor: Color = Color.Transparent,
    contentPadding: PaddingValues = PaddingValues(SheshTheme.spacing.rowInset),
    content: @Composable ColumnScope.() -> Unit,
) {
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Column(
        modifier = modifier
            .clip(shape)
            .background(background)
            .then(clickModifier)
            .padding(contentPadding),
        content = content,
    )
}

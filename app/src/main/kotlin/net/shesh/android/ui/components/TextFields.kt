package net.shesh.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.shesh.android.R
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

private val ClearButtonSize = 22.dp
private val ClearGlyphSize = 12.dp
private val SearchGlyphSize = 18.dp

@Composable
fun SheshTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    enabled: Boolean = true,
    isError: Boolean = false,
    singleLine: Boolean = true,
    leftToRight: Boolean = false,
    textStyle: TextStyle = SheshTheme.type.input,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    trailing: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    containerColor: Color = SheshTheme.colors.fill,
    shape: Shape = SheshTheme.shapes.field,
    minHeight: Dp = SheshTheme.spacing.fieldHeight,
) {
    val colors = SheshTheme.colors
    val resolvedStyle = textStyle.copy(
        color = colors.ink,
        textDirection = if (leftToRight) TextDirection.Ltr else TextDirection.Content,
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.semantics { if (placeholder != null) contentDescription = placeholder },
        enabled = enabled,
        textStyle = resolvedStyle,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        interactionSource = interactionSource,
        cursorBrush = SolidColor(colors.accentText),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (isError) colors.urgentTint else containerColor)
                    .heightIn(min = minHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) leading()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(contentPadding),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty() && placeholder != null) {
                        Text(
                            text = placeholder,
                            style = textStyle.copy(textDirection = resolvedStyle.textDirection),
                            color = colors.ink3,
                            maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                        )
                    }
                    innerTextField()
                }
                if (trailing != null) trailing()
            }
        },
    )
}

@Composable
fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    enabled: Boolean = true,
    isError: Boolean = false,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {},
    leftToRight: Boolean = false,
    containerColor: Color = SheshTheme.colors.fill,
) {
    var revealed by rememberSaveable { mutableStateOf(false) }
    val colors = SheshTheme.colors
    SheshTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder,
        enabled = enabled,
        isError = isError,
        leftToRight = leftToRight,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction,
            autoCorrectEnabled = false,
        ),
        keyboardActions = KeyboardActions(onAny = { onImeAction() }),
        visualTransformation = if (revealed) VisualTransformation.None else PasswordVisualTransformation(),
        trailing = {
            PlainIconButton(
                icon = if (revealed) SheshIcons.EyeOff else SheshIcons.Eye,
                contentDescription = stringResource(if (revealed) R.string.common_hide_password else R.string.common_show_password),
                onClick = { revealed = !revealed },
                tint = if (revealed) colors.accentText else colors.ink3,
                iconSize = 22.dp,
            )
        },
        containerColor = containerColor,
    )
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    showClear: Boolean = value.isNotEmpty(),
    onClear: () -> Unit = { onValueChange("") },
    onSearch: () -> Unit = {},
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val colors = SheshTheme.colors
    SheshTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder,
        textStyle = SheshTheme.type.searchInput,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onAny = { onSearch() }),
        interactionSource = interactionSource,
        leading = {
            Icon(
                imageVector = SheshIcons.Search,
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .size(SearchGlyphSize),
                tint = colors.ink3,
            )
        },
        trailing = if (showClear) {
            {
                val clearLabel = stringResource(R.string.common_clear)
                Box(
                    modifier = Modifier
                        .size(SheshTheme.spacing.searchHeight)
                        .clip(SheshTheme.shapes.circle)
                        .clickable(role = Role.Button, onClick = onClear)
                        .semantics { contentDescription = clearLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(ClearButtonSize)
                            .clip(SheshTheme.shapes.circle)
                            .background(colors.fill2),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = SheshIcons.Close,
                            contentDescription = null,
                            modifier = Modifier.size(ClearGlyphSize),
                            tint = colors.ink2,
                        )
                    }
                }
            }
        } else {
            null
        },
        shape = SheshTheme.shapes.search,
        minHeight = SheshTheme.spacing.searchHeight,
    )
}

package net.shesh.android.ui.phones

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import net.shesh.android.R
import net.shesh.android.core.Code
import net.shesh.android.core.Phone
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.AddPillButton
import net.shesh.android.ui.components.BadgeTone
import net.shesh.android.ui.components.Banner
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.BrandSlot
import net.shesh.android.ui.components.EmptyState
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.GroupedSurface
import net.shesh.android.ui.components.InlineMessage
import net.shesh.android.ui.components.MiniBadge
import net.shesh.android.ui.components.NavigationHeader
import net.shesh.android.ui.components.NoteBlock
import net.shesh.android.ui.components.PasswordField
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SelectionCheck
import net.shesh.android.ui.components.SettingSwitchRow
import net.shesh.android.ui.components.SheetHeadRow
import net.shesh.android.ui.components.SheshBottomSheet
import net.shesh.android.ui.components.SheshDialog
import net.shesh.android.ui.components.SheshIconButton
import net.shesh.android.ui.components.SheshTextField
import net.shesh.android.ui.components.Spinner
import net.shesh.android.ui.components.ltrIsolated
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

data class PhonesActions(
    val onBack: () -> Unit,
    val onEditCodes: (String) -> Unit,
    val onAllCodesChange: (String, Boolean) -> Unit,
    val onRemoveCode: (String, String) -> Unit,
    val onToggleCode: (String) -> Unit,
    val onSaveCodes: (String) -> Unit,
    val onSetPin: (Phone) -> Unit,
    val onPinChange: (String) -> Unit,
    val onRevealPin: (Phone) -> Unit,
    val onHidePin: () -> Unit,
    val onPasswordChange: (String) -> Unit,
    val onConfirm: () -> Unit,
    val onDismiss: () -> Unit,
    val onRetry: () -> Unit,
    val onConnect: () -> Unit = {},
)

private const val NOT_LINKED_ERROR = "not_linked"
private const val MILLIS_PER_SECOND = 1_000L
private const val DISABLED_PHONE_ALPHA = 0.6f
private const val MAX_PIN_LENGTH = 12
private const val CHIP_NAME_SEPARATOR = ", "
private val PhoneTile = 40.dp
private val PhoneGlyph = 22.dp
private val PhoneRowVertical = 11.dp
private val PhoneNumberMinSize = 7.sp
private val TagPosition = 18.dp
private val LoadingSpinner = 28.dp
private val LoadingSpinnerStroke = 3.dp
private val LoadingVertical = 48.dp

@Composable
fun PhonesScreen(
    state: PhonesUiState,
    actions: PhonesActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val dialog = state.dialog
    val notLinked = state.loadError == NOT_LINKED_ERROR
    val loadError = state.loadError?.takeIf { !notLinked }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.page),
    ) {
        NavigationHeader(
            title = stringResource(R.string.phones_title),
            backLabel = stringResource(R.string.settings_title),
            onBack = actions.onBack,
            subtitle = stringResource(R.string.phones_subtitle),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = spacing.groupMargin, end = spacing.groupMargin, top = spacing.md, bottom = spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            when {
                notLinked -> EmptyState(
                    icon = SheshIcons.Phone,
                    title = stringResource(R.string.phones_not_linked_title),
                    description = stringResource(R.string.phones_not_linked_desc),
                    actionLabel = stringResource(R.string.phones_connect),
                    onAction = actions.onConnect,
                )
                state.loading && state.phones.isEmpty() -> LoadingState()
                loadError != null && state.phones.isEmpty() -> LoadErrorState(onRetry = actions.onRetry)
                state.phones.isEmpty() -> EmptyState(
                    icon = SheshIcons.Phone,
                    title = stringResource(R.string.phones_empty),
                )
                else -> {
                    state.maxPhones?.let { max ->
                        Text(
                            text = stringResource(R.string.phones_plan_usage, state.phones.size, max),
                            modifier = Modifier.padding(horizontal = spacing.rowInset),
                            style = SheshTheme.type.sectionLabel,
                            color = colors.ink2,
                        )
                    }
                    if (loadError != null) {
                        Banner(
                            text = stringResource(ErrorText.of(loadError)),
                            tone = BannerTone.ERROR,
                            actionLabel = stringResource(R.string.phones_retry),
                            onAction = actions.onRetry,
                        )
                    }
                    state.phones.forEach { phone ->
                        PhoneGroup(
                            phone = phone,
                            state = state,
                            editable = !state.working && !phone.isDisabled,
                            actions = actions,
                        )
                    }
                    NoteBlock(text = stringResource(R.string.phones_info_desc))
                }
            }
        }
    }

    when (dialog) {
        is PhoneDialog.Codes -> state.phones.firstOrNull { it.id == dialog.phoneId }?.let { phone ->
            PhoneCodesSheet(phone = phone, state = state, actions = actions)
        }
        is PhoneDialog.SetPin -> SetPinDialog(dialog = dialog, state = state, actions = actions)
        is PhoneDialog.RevealPin -> RevealPinDialog(dialog = dialog, state = state, actions = actions)
        PhoneDialog.None -> Unit
    }
}

@Composable
private fun LoadingState() {
    val label = stringResource(R.string.phones_loading)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = LoadingVertical)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Spinner(size = LoadingSpinner, strokeWidth = LoadingSpinnerStroke)
    }
}

@Composable
private fun LoadErrorState(onRetry: () -> Unit) {
    val spacing = SheshTheme.spacing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.rowInset, vertical = LoadingVertical),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        InlineMessage(
            text = stringResource(R.string.phones_load_error),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        SecondaryButton(text = stringResource(R.string.phones_retry), onClick = onRetry, icon = SheshIcons.Retry)
    }
}

@Composable
private fun PhoneGroup(
    phone: Phone,
    state: PhonesUiState,
    editable: Boolean,
    actions: PhonesActions,
) {
    val codes = state.codesOf(phone)
    val revealedPin = state.revealedPin?.takeIf { it.first == phone.id }?.second
    GroupedSurface {
        PhoneHeadRow(phone = phone, editable = editable, actions = actions)
        if (revealedPin != null) {
            RevealedPin(pin = revealedPin, onHide = actions.onHidePin)
        }
        SettingSwitchRow(
            title = stringResource(R.string.phones_all_codes_default),
            checked = codes.all,
            onCheckedChange = { actions.onAllCodesChange(phone.id, it) },
            enabled = editable,
        )
        if (!codes.all) {
            PhoneCodesList(
                phone = phone,
                codeIds = codes.codeIds,
                accountCodes = state.accountCodes,
                editable = editable,
                actions = actions,
            )
        }
        if (state.differs(phone)) {
            PhoneCodesSave(
                errorCode = state.saveErrors[phone.id],
                enabled = editable,
                onSave = { actions.onSaveCodes(phone.id) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhoneHeadRow(
    phone: Phone,
    editable: Boolean,
    actions: PhonesActions,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val number = phone.number.ltrIsolated()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = spacing.codeRowMinHeight)
            .padding(start = spacing.rowInset, end = spacing.xs, top = PhoneRowVertical, bottom = PhoneRowVertical),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.alpha(if (phone.isDisabled) DISABLED_PHONE_ALPHA else 1f),
            horizontalArrangement = Arrangement.spacedBy(spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(PhoneTile)
                    .clip(SheshTheme.shapes.tile)
                    .background(colors.accentTint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SheshIcons.Phone,
                    contentDescription = null,
                    modifier = Modifier.size(PhoneGlyph),
                    tint = colors.accentText,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = number,
                    style = SheshTheme.type.rowName.copy(textDirection = TextDirection.Ltr),
                    color = colors.ink,
                    autoSize = TextAutoSize.StepBased(minFontSize = PhoneNumberMinSize, maxFontSize = SheshTheme.type.rowName.fontSize),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    if (phone.isPrimary) MiniBadge(text = stringResource(R.string.phones_primary))
                    if (phone.isVerified) {
                        MiniBadge(text = stringResource(R.string.phones_verified), tone = BadgeTone.SUCCESS)
                    } else {
                        MiniBadge(text = stringResource(R.string.phones_unverified), tone = BadgeTone.DANGER)
                    }
                    if (phone.isDisabled) {
                        MiniBadge(text = stringResource(R.string.phones_disabled), tone = BadgeTone.WARNING)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                SheshIconButton(
                    icon = SheshIcons.Eye,
                    contentDescription = stringResource(R.string.phones_reveal_pin_for, number),
                    onClick = { actions.onRevealPin(phone) },
                    enabled = phone.hasPin && editable,
                )
                SheshIconButton(
                    icon = SheshIcons.Lock,
                    contentDescription = stringResource(R.string.phones_set_pin_for, number),
                    onClick = { actions.onSetPin(phone) },
                    enabled = editable,
                )
            }
        }
        if (phone.isDisabled) {
            Text(
                text = stringResource(R.string.error_phone_disabled),
                modifier = Modifier.padding(end = spacing.lg),
                style = SheshTheme.type.settingDescription,
                color = colors.warn,
            )
        }
    }
}

@Composable
private fun RevealedPin(
    pin: String,
    onHide: () -> Unit,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val visibleSeconds = (PhonesViewModel.PIN_VISIBLE_MILLIS / MILLIS_PER_SECOND).toInt()
    var secondsLeft by remember(pin) { mutableIntStateOf(visibleSeconds) }
    LaunchedEffect(pin) {
        while (secondsLeft > 0) {
            delay(MILLIS_PER_SECOND)
            secondsLeft -= 1
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = spacing.rowInset, end = spacing.xs, top = spacing.lg, bottom = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.xxs),
    ) {
        Text(
            text = stringResource(R.string.phones_reveal_pin_label),
            style = SheshTheme.type.sectionLabel,
            color = colors.ink2,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                Text(
                    text = pin.ltrIsolated(),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = SheshTheme.type.codeDigits.copy(textDirection = TextDirection.Ltr),
                    color = colors.ink,
                )
            }
            SheshIconButton(
                icon = SheshIcons.EyeOff,
                contentDescription = stringResource(R.string.phones_hide_pin),
                onClick = onHide,
            )
        }
        Text(
            text = pluralStringResource(R.plurals.phones_reveal_countdown, secondsLeft, secondsLeft),
            modifier = Modifier.padding(end = spacing.lg),
            style = SheshTheme.type.settingDescription,
            color = colors.ink2,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhoneCodesList(
    phone: Phone,
    codeIds: List<String>,
    accountCodes: List<Code>,
    editable: Boolean,
    actions: PhonesActions,
) {
    val spacing = SheshTheme.spacing
    val codesHere = accountCodes.associateBy { it.serverId }
    val numberedCodesHere = codeIds.withIndex().filter { (_, id) -> id in codesHere }
    val notHere = codeIds.size - numberedCodesHere.size
    val unnamed = stringResource(R.string.phones_unnamed_code)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = spacing.rowInset, end = spacing.md, top = spacing.md, bottom = spacing.xs),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        if (numberedCodesHere.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                numberedCodesHere.forEach { (index, id) ->
                    val code = codesHere.getValue(id)
                    CodeChip(
                        position = index + 1,
                        label = code.label.ifBlank { unnamed },
                        account = code.account,
                        enabled = editable,
                        onRemove = { actions.onRemoveCode(phone.id, id) },
                    )
                }
            }
        }
        if (notHere > 0) {
            CodesNotHereNote(count = notHere)
        } else if (numberedCodesHere.isEmpty()) {
            Text(
                text = stringResource(R.string.phones_no_codes_associated),
                modifier = Modifier.padding(top = spacing.xs),
                style = SheshTheme.type.settingLabel,
                color = SheshTheme.colors.ink2,
            )
        }
        AddPillButton(
            text = stringResource(R.string.phones_edit_codes),
            onClick = { actions.onEditCodes(phone.id) },
            enabled = editable,
        )
    }
}

@Composable
private fun PhoneCodesSave(
    errorCode: String?,
    enabled: Boolean,
    onSave: () -> Unit,
) {
    val spacing = SheshTheme.spacing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.rowInset, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        DialogError(code = errorCode)
        PrimaryButton(
            text = stringResource(R.string.phones_save_changes),
            onClick = onSave,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
        )
    }
}

@Composable
private fun CodesNotHereNote(count: Int) {
    Text(
        text = pluralStringResource(R.plurals.phones_codes_not_here, count, count),
        modifier = Modifier.padding(end = SheshTheme.spacing.md),
        style = SheshTheme.type.settingDescription,
        color = SheshTheme.colors.ink2,
    )
}

@Composable
private fun CodeChip(
    position: Int,
    label: String,
    account: String,
    enabled: Boolean,
    onRemove: () -> Unit,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val type = SheshTheme.type
    val name = listOf(label, account).filter { it.isNotEmpty() }.joinToString(CHIP_NAME_SEPARATOR)
    Row(
        modifier = Modifier
            .clip(SheshTheme.shapes.search)
            .background(colors.fill)
            .padding(start = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = TagPosition)
                .widthIn(min = TagPosition)
                .clip(SheshTheme.shapes.pill)
                .background(colors.accent)
                .padding(horizontal = spacing.xs),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = position.toString(), style = type.miniBadge, color = colors.onAccent, maxLines = 1)
        }
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = label,
                style = type.rowAccount.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (account.isNotEmpty()) {
                Text(
                    text = account.ltrIsolated(),
                    style = type.miniBadge.copy(fontWeight = FontWeight.Normal),
                    color = colors.ink2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        SheshIconButton(
            icon = SheshIcons.Close,
            contentDescription = stringResource(R.string.phones_chip_remove, name),
            onClick = onRemove,
            enabled = enabled,
            round = true,
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = SheshTheme.spacing.xs),
        style = SheshTheme.type.sectionLabel,
        color = SheshTheme.colors.ink2,
    )
}

@Composable
private fun DialogError(code: String?) {
    if (code != null) {
        InlineMessage(
            text = stringResource(ErrorText.of(code)),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun PhoneCodesSheet(
    phone: Phone,
    state: PhonesUiState,
    actions: PhonesActions,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val type = SheshTheme.type
    val unnamed = stringResource(R.string.phones_unnamed_code)
    val chosen = state.codesOf(phone).codeIds
    val chosenHere = state.accountCodes.count { it.serverId in chosen }
    val notHere = chosen.size - chosenHere
    SheshBottomSheet(onDismissRequest = actions.onDismiss) {
        SheetHeadRow(
            title = stringResource(R.string.phones_codes_title, phone.number.ltrIsolated()),
            cancelLabel = stringResource(R.string.common_close),
            onCancel = actions.onDismiss,
        )
        Text(
            text = stringResource(R.string.phones_info_desc),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.rowInset, end = spacing.rowInset, bottom = spacing.xs),
            style = type.sheetDescription,
            color = colors.ink2,
            textAlign = TextAlign.Center,
        )
        if (notHere > 0) {
            NoteBlock(text = pluralStringResource(R.plurals.phones_codes_not_here, notHere, notHere))
        }
        if (state.accountCodes.isEmpty()) {
            Text(
                text = stringResource(R.string.phones_no_codes_available),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = spacing.lg),
                style = type.emptyText,
                color = colors.ink2,
                textAlign = TextAlign.Center,
            )
        } else {
            Text(
                text = pluralStringResource(R.plurals.phones_codes_chosen_count, chosenHere, chosenHere),
                modifier = Modifier.padding(start = spacing.rowInset, end = spacing.rowInset, top = spacing.md),
                style = type.sectionLabel,
                color = colors.ink2,
            )
            GroupedSurface {
                state.accountCodes.forEach { code ->
                    CodeChoiceRow(
                        code = code,
                        label = code.label.ifBlank { unnamed },
                        checked = code.serverId in chosen,
                        enabled = !state.working,
                        onToggle = { code.serverId?.let(actions.onToggleCode) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CodeChoiceRow(
    code: Code,
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (checked) colors.accentTint else Color.Transparent)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
            .heightIn(min = spacing.codeRowMinHeight)
            .padding(horizontal = spacing.rowInset, vertical = PhoneRowVertical),
        horizontalArrangement = Arrangement.spacedBy(spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SelectionCheck(checked = checked)
        BrandSlot(logo = code.logo, label = label)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
            Text(
                text = label,
                style = SheshTheme.type.rowName,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (code.account.isNotEmpty()) {
                Text(
                    text = code.account.ltrIsolated(),
                    style = SheshTheme.type.rowAccount,
                    color = colors.ink2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SetPinDialog(
    dialog: PhoneDialog.SetPin,
    state: PhonesUiState,
    actions: PhonesActions,
) {
    SheshDialog(
        onDismissRequest = actions.onDismiss,
        title = stringResource(R.string.phones_set_pin_title),
        dismissible = !state.busy,
        text = dialog.phone.number.ltrIsolated(),
        content = {
            DialogError(code = state.errorCode)
            FieldLabel(text = stringResource(R.string.phones_new_pin_label))
            SheshTextField(
                value = dialog.pin,
                onValueChange = { actions.onPinChange(it.take(MAX_PIN_LENGTH)) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.phones_new_pin_placeholder),
                enabled = !state.busy,
                leftToRight = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Next,
                    autoCorrectEnabled = false,
                ),
            )
            FieldLabel(text = stringResource(R.string.phones_pin_password_label))
            PasswordField(
                value = dialog.password,
                onValueChange = actions.onPasswordChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.phones_account_password_placeholder),
                enabled = !state.busy,
                onImeAction = actions.onConfirm,
            )
        },
    ) {
        GhostButton(
            text = stringResource(R.string.common_cancel),
            onClick = actions.onDismiss,
            modifier = Modifier.weight(1f),
            enabled = !state.busy,
        )
        PrimaryButton(
            text = stringResource(R.string.phones_save),
            onClick = actions.onConfirm,
            modifier = Modifier.weight(1f),
            enabled = dialog.pin.isNotEmpty() && dialog.password.isNotEmpty() && !state.loading,
            loading = state.busy,
        )
    }
}

@Composable
private fun RevealPinDialog(
    dialog: PhoneDialog.RevealPin,
    state: PhonesUiState,
    actions: PhonesActions,
) {
    SheshDialog(
        onDismissRequest = actions.onDismiss,
        title = stringResource(R.string.phones_reveal_title),
        dismissible = !state.busy,
        text = stringResource(R.string.phones_reveal_password),
        content = {
            DialogError(code = state.errorCode)
            PasswordField(
                value = dialog.password,
                onValueChange = actions.onPasswordChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.phones_account_password_placeholder),
                enabled = !state.busy,
                onImeAction = actions.onConfirm,
            )
            Text(
                text = stringResource(
                    R.string.phones_reveal_hides_itself,
                    (PhonesViewModel.PIN_VISIBLE_MILLIS / MILLIS_PER_SECOND).toInt(),
                ),
                style = SheshTheme.type.settingDescription,
                color = SheshTheme.colors.ink2,
            )
        },
    ) {
        GhostButton(
            text = stringResource(R.string.common_close),
            onClick = actions.onDismiss,
            modifier = Modifier.weight(1f),
            enabled = !state.busy,
        )
        PrimaryButton(
            text = stringResource(R.string.phones_reveal_show),
            onClick = actions.onConfirm,
            modifier = Modifier.weight(1f),
            enabled = dialog.password.isNotEmpty() && !state.loading,
            loading = state.busy,
        )
    }
}

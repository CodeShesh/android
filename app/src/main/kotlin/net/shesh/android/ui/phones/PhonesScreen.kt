package net.shesh.android.ui.phones

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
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
import net.shesh.android.ui.components.BadgeTone
import net.shesh.android.ui.components.Banner
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.BrandTile
import net.shesh.android.ui.components.EmptyState
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.InlineMessage
import net.shesh.android.ui.components.MiniBadge
import net.shesh.android.ui.components.MiniButton
import net.shesh.android.ui.components.PasswordField
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SelectionCheck
import net.shesh.android.ui.components.SheetHeader
import net.shesh.android.ui.components.SheshBottomSheet
import net.shesh.android.ui.components.SheshCard
import net.shesh.android.ui.components.SheshDialog
import net.shesh.android.ui.components.SheshIconButton
import net.shesh.android.ui.components.SheshTextField
import net.shesh.android.ui.components.Spinner
import net.shesh.android.ui.components.TabHeader
import net.shesh.android.ui.components.ltrIsolated
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

data class PhonesActions(
    val onEditCodes: (Phone) -> Unit,
    val onCodesModeChange: (PhoneCodesMode) -> Unit,
    val onToggleCode: (String) -> Unit,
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
private val PhoneIconTile = 40.dp
private val PhoneIconGlyph = 20.dp
private val TagPosition = 16.dp
private val RadioOuter = 20.dp
private val RadioInner = 10.dp
private val CodeTile = 32.dp

@Composable
fun PhonesScreen(
    state: PhonesUiState,
    actions: PhonesActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val dialog = state.dialog
    val notLinked = state.errorCode == NOT_LINKED_ERROR
    val loadError = state.errorCode?.takeIf { !notLinked && dialog == PhoneDialog.None }
    val bottomInset = if (notLinked) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else {
        0.dp
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary),
    ) {
        TabHeader(
            title = stringResource(R.string.phones_title),
            icon = SheshIcons.Phone,
            subtitle = stringResource(R.string.phones_subtitle),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 20.dp + bottomInset),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                            style = SheshTheme.type.caption,
                            color = colors.textMuted,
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
                        PhoneCard(
                            phone = phone,
                            accountCodes = state.accountCodes,
                            revealedPin = state.revealedPin?.takeIf { it.first == phone.id }?.second,
                            editable = !state.busy && !phone.isDisabled,
                            actions = actions,
                        )
                    }
                    InfoBox(text = stringResource(R.string.phones_info_desc))
                }
            }
        }
    }

    when (dialog) {
        is PhoneDialog.Codes -> PhoneCodesSheet(dialog = dialog, state = state, actions = actions)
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
            .padding(vertical = 48.dp)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Spinner(size = 28.dp, strokeWidth = 3.dp)
    }
}

@Composable
private fun LoadErrorState(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
private fun InfoBox(text: String) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    Row(
        modifier = Modifier
            .padding(top = 4.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(colors.accentBg)
            .border(1.dp, colors.accentBorder, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = SheshIcons.Info,
            contentDescription = null,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp),
            tint = colors.accentLight,
        )
        Text(text = text, modifier = Modifier.weight(1f), style = SheshTheme.type.hint, color = colors.textSecondary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhoneCard(
    phone: Phone,
    accountCodes: List<Code>,
    revealedPin: String?,
    editable: Boolean,
    actions: PhonesActions,
) {
    val colors = SheshTheme.colors
    val number = phone.number.ltrIsolated()
    SheshCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.alpha(if (phone.isDisabled) DISABLED_PHONE_ALPHA else 1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(PhoneIconTile)
                    .clip(SheshTheme.shapes.logoTile)
                    .background(colors.accentBg)
                    .border(1.dp, colors.accentBorder, SheshTheme.shapes.logoTile),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SheshIcons.Phone,
                    contentDescription = null,
                    modifier = Modifier.size(PhoneIconGlyph),
                    tint = colors.accentLight,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = number,
                    style = SheshTheme.type.body.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textDirection = TextDirection.Ltr,
                    ),
                    color = colors.textPrimary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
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
        if (phone.isDisabled) {
            Text(
                text = stringResource(R.string.error_phone_disabled),
                modifier = Modifier.padding(top = 8.dp),
                style = SheshTheme.type.hint,
                color = colors.noticeWarningText,
            )
        }
        if (revealedPin != null) {
            RevealedPin(pin = revealedPin, onHide = actions.onHidePin)
        }
        PhoneCodesSummary(phone = phone, accountCodes = accountCodes, editable = editable, onEdit = { actions.onEditCodes(phone) })
    }
}

@Composable
private fun RevealedPin(
    pin: String,
    onHide: () -> Unit,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.small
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
            .padding(top = 10.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FieldLabel(text = stringResource(R.string.phones_reveal_pin_label))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.bgInput)
                .border(1.dp, colors.border, shape)
                .padding(start = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = pin.ltrIsolated(),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                style = SheshTheme.type.mono.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    textDirection = TextDirection.Ltr,
                ),
                color = colors.accentLight,
            )
            SheshIconButton(
                icon = SheshIcons.EyeOff,
                contentDescription = stringResource(R.string.phones_hide_pin),
                onClick = onHide,
            )
        }
        Text(
            text = pluralStringResource(R.plurals.phones_reveal_countdown, secondsLeft, secondsLeft),
            modifier = Modifier.fillMaxWidth(),
            style = SheshTheme.type.hint,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhoneCodesSummary(
    phone: Phone,
    accountCodes: List<Code>,
    editable: Boolean,
    onEdit: () -> Unit,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.small
    val codeIds = phone.codeIds
    val notHere = phone.codesNotOnThisPhone.size
    val none = codeIds != null && codeIds.isEmpty() && notHere == 0
    Column(
        modifier = Modifier
            .padding(top = 10.dp)
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    when {
                        codeIds == null -> R.string.phones_all_codes_default
                        none -> R.string.phones_no_codes_associated
                        else -> R.string.phones_chosen_codes
                    },
                ),
                modifier = Modifier.weight(1f),
                style = SheshTheme.type.caption.copy(fontWeight = FontWeight.Bold),
                color = if (none) colors.textMuted else colors.textPrimary,
            )
            MiniButton(
                text = stringResource(R.string.phones_edit_codes),
                onClick = onEdit,
                enabled = editable,
            )
        }
        if (!codeIds.isNullOrEmpty()) {
            val unnamed = stringResource(R.string.phones_unnamed_code)
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.bgInput)
                    .border(1.dp, colors.border, shape)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                codeIds.forEachIndexed { index, id ->
                    val code = accountCodes.firstOrNull { it.id == id }
                    CodeTag(
                        position = index + 1,
                        label = code?.label?.ifBlank { unnamed } ?: unnamed,
                        account = code?.account.orEmpty(),
                    )
                }
            }
        }
        if (codeIds != null && notHere > 0) {
            CodesNotHereNote(count = notHere)
        }
    }
}

@Composable
private fun CodesNotHereNote(count: Int) {
    Text(
        text = pluralStringResource(R.plurals.phones_codes_not_here, count, count),
        style = SheshTheme.type.caption,
        color = SheshTheme.colors.textMuted,
    )
}

@Composable
private fun CodeTag(
    position: Int,
    label: String,
    account: String,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.badge
    Row(
        modifier = Modifier
            .clip(shape)
            .background(colors.accentBg)
            .border(1.dp, colors.accentBorderStrong, shape)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = TagPosition)
                .widthIn(min = TagPosition)
                .clip(SheshTheme.shapes.badge)
                .background(colors.accent)
                .padding(horizontal = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = position.toString(), style = SheshTheme.type.miniBadge, color = colors.onAccent, maxLines = 1)
        }
        Column(modifier = Modifier.widthIn(max = 180.dp)) {
            Text(
                text = label,
                style = SheshTheme.type.cardAccount.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (account.isNotEmpty()) {
                Text(
                    text = account.ltrIsolated(),
                    style = SheshTheme.type.miniBadge.copy(fontWeight = FontWeight.Normal),
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text = text.uppercase(), style = SheshTheme.type.fieldLabel, color = SheshTheme.colors.textMuted)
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
    dialog: PhoneDialog.Codes,
    state: PhonesUiState,
    actions: PhonesActions,
) {
    val colors = SheshTheme.colors
    val unnamed = stringResource(R.string.phones_unnamed_code)
    SheshBottomSheet(onDismissRequest = actions.onDismiss) {
        SheetHeader(
            title = stringResource(R.string.phones_codes_title, dialog.phone.number.ltrIsolated()),
            icon = SheshIcons.PhoneCall,
            description = stringResource(R.string.phones_info_desc),
        )
        Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ModeOption(
                title = stringResource(R.string.phones_all_codes_default),
                selected = dialog.mode == PhoneCodesMode.ALL,
                onSelect = { actions.onCodesModeChange(PhoneCodesMode.ALL) },
            )
            ModeOption(
                title = stringResource(R.string.phones_mode_chosen),
                selected = dialog.mode == PhoneCodesMode.CHOSEN,
                onSelect = { actions.onCodesModeChange(PhoneCodesMode.CHOSEN) },
            )
            ModeOption(
                title = stringResource(R.string.phones_mode_none),
                selected = dialog.mode == PhoneCodesMode.NONE,
                onSelect = { actions.onCodesModeChange(PhoneCodesMode.NONE) },
            )
        }
        if (dialog.mode == PhoneCodesMode.CHOSEN) {
            if (dialog.phone.codesNotOnThisPhone.isNotEmpty()) CodesNotHereNote(count = dialog.phone.codesNotOnThisPhone.size)
            if (state.accountCodes.isEmpty()) {
                Text(
                    text = stringResource(R.string.phones_no_codes_available),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    style = SheshTheme.type.emptyText,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )
            } else {
                Text(
                    text = pluralStringResource(R.plurals.phones_codes_chosen_count, dialog.chosen.size, dialog.chosen.size),
                    style = SheshTheme.type.caption,
                    color = colors.textMuted,
                )
                state.accountCodes.forEach { code ->
                    CodeChoiceRow(
                        code = code,
                        label = code.label.ifBlank { unnamed },
                        checked = code.id in dialog.chosen,
                        onToggle = { actions.onToggleCode(code.id) },
                    )
                }
            }
        }
        DialogError(code = state.errorCode)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GhostButton(
                text = stringResource(R.string.common_cancel),
                onClick = actions.onDismiss,
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(
                text = stringResource(R.string.phones_save_changes),
                onClick = actions.onConfirm,
                modifier = Modifier.weight(1f),
                loading = state.busy,
            )
        }
    }
}

@Composable
private fun ModeOption(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val colors = SheshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SheshTheme.shapes.small)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(RadioOuter)
                .clip(SheshTheme.shapes.circle)
                .border(2.dp, if (selected) colors.accent else colors.borderHover, SheshTheme.shapes.circle),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(RadioInner)
                        .clip(SheshTheme.shapes.circle)
                        .background(colors.accent),
                )
            }
        }
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = SheshTheme.type.menuItem,
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun CodeChoiceRow(
    code: Code,
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (checked) colors.accentBg else colors.bgCard)
            .border(1.dp, if (checked) colors.accentLight else colors.border, shape)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .heightIn(min = SheshTheme.spacing.touchTarget)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SelectionCheck(checked = checked)
        BrandTile(logo = code.logo, label = label, size = CodeTile)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = label, style = SheshTheme.type.cardLabel, color = colors.textPrimary)
            if (code.account.isNotEmpty()) {
                Text(
                    text = code.account.ltrIsolated(),
                    style = SheshTheme.type.cardAccount,
                    color = colors.textMuted,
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
        )
        PrimaryButton(
            text = stringResource(R.string.phones_save),
            onClick = actions.onConfirm,
            modifier = Modifier.weight(1f),
            enabled = dialog.pin.isNotEmpty() && dialog.password.isNotEmpty(),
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
                style = SheshTheme.type.hint,
                color = SheshTheme.colors.textMuted,
            )
        },
    ) {
        GhostButton(
            text = stringResource(R.string.common_close),
            onClick = actions.onDismiss,
            modifier = Modifier.weight(1f),
        )
        PrimaryButton(
            text = stringResource(R.string.phones_reveal_show),
            onClick = actions.onConfirm,
            modifier = Modifier.weight(1f),
            enabled = dialog.password.isNotEmpty(),
            loading = state.busy,
        )
    }
}

package net.shesh.android.ui.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalFocusManager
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
import kotlin.math.roundToInt
import net.shesh.android.R
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.core.Phone
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.Banner
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.BrandTile
import net.shesh.android.ui.components.ConfirmDialog
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.GroupedSurface
import net.shesh.android.ui.components.InlineMessage
import net.shesh.android.ui.components.MiniBadge
import net.shesh.android.ui.components.NavigationHeader
import net.shesh.android.ui.components.PasswordField
import net.shesh.android.ui.components.PillOption
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.SearchField
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SegmentedToggle
import net.shesh.android.ui.components.SelectionCheck
import net.shesh.android.ui.components.SettingRow
import net.shesh.android.ui.components.SettingTone
import net.shesh.android.ui.components.SheetHeadRow
import net.shesh.android.ui.components.SheshBottomSheet
import net.shesh.android.ui.components.SheshDialog
import net.shesh.android.ui.components.SheshTextField
import net.shesh.android.ui.components.Spinner
import net.shesh.android.ui.components.bidiIsolated
import net.shesh.android.ui.components.ltrIsolated
import net.shesh.android.ui.components.rememberBrandCatalog
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.theme.SheshTheme

data class CodeEditActions(
    val onLabelChange: (String) -> Unit,
    val onAccountChange: (String) -> Unit,
    val onSecretChange: (String) -> Unit,
    val onPasteSecret: () -> Unit,
    val onAlgorithmChange: (OtpAlgorithm) -> Unit,
    val onDigitsChange: (Int) -> Unit,
    val onPeriodChange: (Int) -> Unit,
    val onToggleAdvanced: () -> Unit,
    val onOpenLogoPicker: () -> Unit,
    val onCloseLogoPicker: () -> Unit,
    val onLogoChange: (String?) -> Unit,
    val onToggleFolder: (String) -> Unit,
    val onStartNewFolder: () -> Unit,
    val onNewFolderNameChange: (String) -> Unit,
    val onCreateFolder: () -> Unit,
    val onCancelNewFolder: () -> Unit,
    val onTogglePhone: (String) -> Unit,
    val onSyncForPhones: () -> Unit,
    val onSave: () -> Unit,
    val onRequestDelete: () -> Unit,
    val onConfirmDelete: () -> Unit,
    val onCancelDelete: () -> Unit,
    val onRequestReveal: () -> Unit,
    val onReauthPasswordChange: (String) -> Unit,
    val onReauthWithPassword: () -> Unit,
    val onReauthWithShortcut: () -> Unit,
    val onCancelReauth: () -> Unit,
    val onHideSecret: () -> Unit,
    val onDismissError: () -> Unit,
    val onBack: () -> Unit,
)

private const val READ_ONLY_ALPHA = 0.55f
private const val FIXED_CHOICE_ALPHA = 0.45f
private const val CHEVRON_OPEN_DEGREES = 180f
private const val PERIOD_MAX_LENGTH = 3
private const val LOGO_BATCH = 60
private val DigitChoices = listOf(6, 7, 8)
private val LogoPreviewSize = 40.dp
private val LogoOptionSize = 52.dp
private val LogoChosenRing = 2.dp
private val RowChevron = 18.dp
private val PickGlyph = 18.dp
private val PickGap = 12.dp
private val PickRowInset = 46.dp
private val SectionLabelGap = 6.dp
private val BlockGap = 16.dp

@Composable
fun CodeEditScreen(
    state: CodeFormUiState,
    actions: CodeEditActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val scrollState = rememberScrollState()
    var advancedTop by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.fieldErrors) {
        val errors = state.fieldErrors
        when {
            FieldError.LABEL_REQUIRED in errors || FieldError.SECRET_REQUIRED in errors -> scrollState.animateScrollTo(0)
            errors.isNotEmpty() -> scrollState.animateScrollTo(advancedTop)
        }
    }
    val title = when {
        state.isNew -> R.string.add_title
        state.readOnly -> R.string.menu_arrange_in_folders
        else -> R.string.edit_title
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.page)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        NavigationHeader(
            title = stringResource(title),
            backLabel = stringResource(R.string.nav_codes),
            onBack = actions.onBack,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(start = spacing.groupMargin, end = spacing.groupMargin, top = spacing.md, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(BlockGap),
        ) {
            if (state.readOnly) {
                val owner = state.sharedBy
                Banner(
                    text = if (owner != null) {
                        stringResource(R.string.edit_shared_notice, owner.bidiIsolated())
                    } else {
                        stringResource(R.string.edit_shared_notice_generic)
                    },
                    icon = SheshIcons.Building,
                )
            }
            DetailsGroup(state = state, actions = actions)
            LogoGroup(state = state, onOpen = actions.onOpenLogoPicker)
            AdvancedGroup(
                state = state,
                actions = actions,
                modifier = Modifier.onGloballyPositioned { advancedTop = it.positionInParent().y.roundToInt() },
            )
            if (state.linked && !state.isNew) {
                PhonesSection(state = state, actions = actions)
            }
            FoldersSection(state = state, actions = actions)
            val errorCode = state.errorCode
            if (errorCode != null && state.newFolderName == null) {
                Banner(
                    text = stringResource(ErrorText.of(errorCode)),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    tone = BannerTone.ERROR,
                    onDismiss = actions.onDismissError,
                )
            }
            PrimaryButton(
                text = stringResource(R.string.edit_save),
                onClick = actions.onSave,
                modifier = Modifier.fillMaxWidth(),
                loading = state.busy,
            )
            if (!state.isNew) {
                SecretGroup(state = state, actions = actions)
            }
            if (!state.isNew && !state.readOnly) {
                GroupedSurface {
                    SettingRow(
                        title = stringResource(R.string.edit_delete),
                        onClick = actions.onRequestDelete,
                        leadingIcon = SheshIcons.Trash,
                        tone = SettingTone.DANGER,
                        enabled = !state.busy,
                    )
                }
            }
            GhostButton(
                text = stringResource(R.string.common_cancel),
                onClick = actions.onBack,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    if (state.logoPickerOpen) {
        LogoPickerSheet(
            label = state.label,
            selected = state.logo,
            onSelect = actions.onLogoChange,
            onDismiss = actions.onCloseLogoPicker,
        )
    }
    if (state.reauth.open) {
        ReauthDialog(reauth = state.reauth, actions = actions)
    }
    if (state.confirmDelete) {
        ConfirmDialog(
            text = stringResource(
                if (state.linked && state.onAccount) R.string.edit_delete_confirm_synced else R.string.edit_delete_confirm,
                state.label.bidiIsolated(),
            ),
            confirmLabel = stringResource(R.string.edit_delete),
            onConfirm = actions.onConfirmDelete,
            onDismiss = actions.onCancelDelete,
            danger = true,
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text = text, style = SheshTheme.type.sectionLabel, color = SheshTheme.colors.ink2)
}

@Composable
private fun FieldRow(
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SheshTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SheshTheme.spacing.rowInset, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(SheshTheme.spacing.md),
    ) {
        FieldLabel(text = label)
        if (hint != null) {
            Text(text = hint, style = SheshTheme.type.caption, color = colors.ink2)
        }
        content()
        if (error != null) {
            Text(
                text = error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = SheshTheme.type.caption,
                color = colors.urgent,
            )
        }
    }
}

@Composable
private fun FormSection(
    label: String,
    hint: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val inset = SheshTheme.spacing.rowInset
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = SectionLabelGap),
        verticalArrangement = Arrangement.spacedBy(SectionLabelGap),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = inset),
            style = SheshTheme.type.sectionLabel,
            color = SheshTheme.colors.ink2,
        )
        if (hint != null) {
            Text(
                text = hint,
                modifier = Modifier.padding(horizontal = inset),
                style = SheshTheme.type.caption,
                color = SheshTheme.colors.ink2,
            )
        }
        content()
    }
}

@Composable
private fun DetailsGroup(state: CodeFormUiState, actions: CodeEditActions) {
    val focusManager = LocalFocusManager.current
    val fieldModifier = Modifier
        .fillMaxWidth()
        .alpha(if (state.readOnly) READ_ONLY_ALPHA else 1f)
    GroupedSurface {
        FieldRow(
            label = stringResource(R.string.edit_label),
            error = fieldError(state, FieldError.LABEL_REQUIRED, R.string.error_label_required),
        ) {
            SheshTextField(
                value = state.label,
                onValueChange = actions.onLabelChange,
                modifier = fieldModifier,
                placeholder = stringResource(R.string.edit_label_placeholder),
                enabled = !state.readOnly,
                isError = FieldError.LABEL_REQUIRED in state.fieldErrors,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
        }
        FieldRow(label = stringResource(R.string.edit_account)) {
            SheshTextField(
                value = state.account,
                onValueChange = actions.onAccountChange,
                modifier = fieldModifier,
                placeholder = stringResource(R.string.edit_account_placeholder),
                enabled = !state.readOnly,
                leftToRight = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                    autoCorrectEnabled = false,
                ),
            )
        }
        if (!state.readOnly) {
            FieldRow(
                label = stringResource(R.string.edit_secret),
                hint = stringResource(R.string.edit_secret_hint),
                error = fieldError(state, FieldError.SECRET_REQUIRED, R.string.error_secret_required),
            ) {
                PasswordField(
                    value = state.secret,
                    onValueChange = actions.onSecretChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = stringResource(
                        if (state.isNew) R.string.edit_secret_placeholder else R.string.edit_secret_keep_placeholder,
                    ),
                    isError = FieldError.SECRET_REQUIRED in state.fieldErrors,
                    onImeAction = { focusManager.clearFocus() },
                    leftToRight = true,
                )
                SecondaryButton(
                    text = stringResource(R.string.edit_paste),
                    onClick = actions.onPasteSecret,
                    modifier = Modifier.fillMaxWidth(),
                    icon = SheshIcons.Clipboard,
                )
            }
        }
    }
}

@Composable
private fun fieldError(state: CodeFormUiState, error: FieldError, message: Int): String? =
    if (error in state.fieldErrors) stringResource(message) else null

@Composable
private fun LogoGroup(state: CodeFormUiState, onOpen: () -> Unit) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val hasLogo = rememberBrandCatalog()?.logoFor(state.logo, state.label) != null
    GroupedSurface {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (state.readOnly) READ_ONLY_ALPHA else 1f)
                .clickable(enabled = !state.readOnly, role = Role.Button, onClick = onOpen)
                .heightIn(min = spacing.topicRowMinHeight)
                .padding(horizontal = spacing.rowInset, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandTile(logo = state.logo, label = state.label, size = LogoPreviewSize)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                Text(
                    text = stringResource(R.string.edit_logo_pick),
                    style = SheshTheme.type.settingLabel,
                    color = colors.ink,
                )
                if (!hasLogo) {
                    Text(
                        text = stringResource(R.string.edit_logo_none_hint),
                        style = SheshTheme.type.settingDescription,
                        color = colors.ink2,
                    )
                }
            }
            Icon(
                imageVector = SheshIcons.ChevronForward,
                contentDescription = null,
                modifier = Modifier.size(RowChevron),
                tint = colors.ink3,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LogoPickerSheet(
    label: String,
    selected: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val wanted = query.trim().lowercase()
    val catalog = rememberBrandCatalog()
    val selectedSlug = selected?.lowercase()?.trim()?.takeIf { catalog != null && it in catalog }
    val matches = remember(catalog, wanted, selectedSlug) { catalog?.pickerSlugs(wanted, selectedSlug).orEmpty() }
    var shown by remember(catalog, wanted) { mutableIntStateOf(LOGO_BATCH) }
    SheshBottomSheet(onDismissRequest = onDismiss) {
        SheetHeadRow(
            title = stringResource(R.string.edit_logo),
            cancelLabel = stringResource(R.string.common_cancel),
            onCancel = onDismiss,
        )
        SearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.edit_logo_search),
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = SheshTheme.spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(SheshTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(SheshTheme.spacing.md),
        ) {
            if (wanted.isEmpty()) {
                LogoOption(
                    logo = null,
                    label = label,
                    selected = selectedSlug == null,
                    description = stringResource(R.string.edit_logo_auto),
                    onClick = { onSelect(null) },
                )
            }
            matches.take(shown).forEach { slug ->
                LogoOption(
                    logo = slug,
                    label = label,
                    selected = slug == selectedSlug,
                    description = stringResource(R.string.edit_logo_a11y, slug.ltrIsolated()),
                    onClick = { onSelect(slug) },
                )
            }
        }
        if (matches.size > shown) {
            Text(
                text = stringResource(R.string.edit_logo_more, shown),
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        if (coordinates.boundsInWindow().height > 0f) shown += LOGO_BATCH
                    },
                style = SheshTheme.type.caption,
                color = SheshTheme.colors.ink2,
                textAlign = TextAlign.Center,
            )
        }
        if (catalog != null && matches.isEmpty()) {
            Text(
                text = stringResource(R.string.edit_logo_no_results),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = SheshTheme.spacing.xl),
                style = SheshTheme.type.emptyText,
                color = SheshTheme.colors.ink2,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun LogoOption(
    logo: String?,
    label: String,
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    val shape = SheshTheme.shapes.tile
    val chosen = if (selected) Modifier.border(LogoChosenRing, SheshTheme.colors.accent, shape) else Modifier
    Box(
        modifier = Modifier
            .size(LogoOptionSize)
            .clip(shape)
            .then(chosen)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BrandTile(logo = logo, label = label, size = LogoOptionSize)
    }
}

@Composable
private fun AdvancedGroup(
    state: CodeFormUiState,
    actions: CodeEditActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val digitsInvalid = FieldError.DIGITS_INVALID in state.fieldErrors
    val periodInvalid = FieldError.PERIOD_INVALID in state.fieldErrors
    val open = state.showAdvanced || digitsInvalid || periodInvalid
    var periodText by rememberSaveable { mutableStateOf(state.period.toString()) }
    LaunchedEffect(state.period) {
        if ((periodText.toIntOrNull() ?: 0) != state.period) periodText = state.period.toString()
    }
    val periodLabel = stringResource(R.string.edit_period)
    val optionModifier = Modifier.alpha(if (state.readOnly) READ_ONLY_ALPHA else 1f)
    GroupedSurface(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = actions.onToggleAdvanced)
                .heightIn(min = spacing.settingRowMinHeight)
                .padding(horizontal = spacing.rowInset, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.edit_advanced),
                modifier = Modifier.weight(1f),
                style = SheshTheme.type.settingLabel,
                color = colors.ink,
            )
            Icon(
                imageVector = SheshIcons.ChevronDown,
                contentDescription = null,
                modifier = Modifier
                    .size(RowChevron)
                    .rotate(if (open) CHEVRON_OPEN_DEGREES else 0f),
                tint = colors.ink3,
            )
        }
        if (open) {
            FieldRow(label = stringResource(R.string.edit_algorithm), modifier = optionModifier) {
                SegmentedToggle(
                    options = OtpAlgorithm.entries.map { PillOption(it, it.name) },
                    selected = state.algorithm,
                    onSelect = { if (!state.readOnly) actions.onAlgorithmChange(it) },
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                )
            }
            FieldRow(
                label = stringResource(R.string.edit_digits),
                modifier = optionModifier,
                error = if (digitsInvalid) stringResource(R.string.error_invalid_digits) else null,
            ) {
                SegmentedToggle(
                    options = DigitChoices.map { PillOption(it, it.toString()) },
                    selected = state.digits,
                    onSelect = { if (!state.readOnly) actions.onDigitsChange(it) },
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                )
            }
            FieldRow(
                label = periodLabel,
                modifier = optionModifier,
                error = if (periodInvalid) stringResource(R.string.edit_period_invalid) else null,
            ) {
                SheshTextField(
                    value = periodText,
                    onValueChange = { typed ->
                        val digits = typed.filter { it in '0'..'9' }.take(PERIOD_MAX_LENGTH)
                        periodText = digits
                        actions.onPeriodChange(digits.toIntOrNull() ?: 0)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = periodLabel },
                    enabled = !state.readOnly,
                    isError = periodInvalid,
                    leftToRight = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                )
            }
        }
    }
}

@Composable
private fun NoteRow(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SheshTheme.spacing.rowInset, vertical = 14.dp),
        style = SheshTheme.type.bodySmall,
        color = SheshTheme.colors.ink2,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickRow(
    text: String,
    selected: Boolean,
    onToggle: () -> Unit,
    icon: ImageVector,
    enabled: Boolean = true,
    badges: List<String> = emptyList(),
) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
            .heightIn(min = spacing.settingRowMinHeight)
            .padding(horizontal = spacing.rowInset, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(PickGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(PickGlyph), tint = colors.ink2)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Text(
                text = text,
                style = SheshTheme.type.settingLabel,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (badges.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    badges.forEach { badge -> MiniBadge(text = badge) }
                }
            }
        }
        SelectionCheck(checked = selected, modifier = Modifier.alpha(if (enabled) 1f else FIXED_CHOICE_ALPHA))
    }
}

@Composable
private fun PhonesSection(state: CodeFormUiState, actions: CodeEditActions) {
    FormSection(
        label = stringResource(R.string.edit_phones),
        hint = stringResource(R.string.edit_phones_hint),
    ) {
        when {
            !state.onAccount -> Banner(
                text = stringResource(R.string.edit_phones_need_sync),
                actionLabel = stringResource(R.string.edit_phones_sync),
                onAction = actions.onSyncForPhones,
            )
            state.phones.isEmpty() -> GroupedSurface {
                if (state.busy) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = SheshTheme.spacing.settingRowMinHeight)
                            .padding(horizontal = SheshTheme.spacing.rowInset),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Spinner()
                    }
                } else {
                    NoteRow(text = stringResource(R.string.edit_phones_none))
                }
            }
            else -> GroupedSurface(hairlineInset = PickRowInset) {
                state.phones.forEach { phone -> PhoneRow(phone = phone, state = state, onToggle = actions.onTogglePhone) }
            }
        }
    }
}

@Composable
private fun PhoneRow(phone: Phone, state: CodeFormUiState, onToggle: (String) -> Unit) {
    val receivesAll = phone.codeIds == null
    PickRow(
        text = phone.number.ltrIsolated(),
        selected = receivesAll || phone.id in state.phoneIds,
        onToggle = { onToggle(phone.id) },
        icon = SheshIcons.Phone,
        enabled = !receivesAll,
        badges = listOfNotNull(
            if (phone.isPrimary) stringResource(R.string.edit_phone_primary) else null,
            if (receivesAll) stringResource(R.string.edit_phones_all) else null,
        ),
    )
}

@Composable
private fun FoldersSection(state: CodeFormUiState, actions: CodeEditActions) {
    val colors = SheshTheme.colors
    val spacing = SheshTheme.spacing
    val newFolderName = state.newFolderName
    FormSection(label = stringResource(R.string.edit_folders)) {
        GroupedSurface(hairlineInset = PickRowInset) {
            if (state.folders.isEmpty() && newFolderName == null) {
                NoteRow(text = stringResource(R.string.edit_folders_none))
            }
            state.folders.forEach { folder ->
                PickRow(
                    text = folder.name,
                    selected = folder.id in state.folderIds,
                    onToggle = { actions.onToggleFolder(folder.id) },
                    icon = SheshIcons.Folder,
                )
            }
            if (newFolderName == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClick = actions.onStartNewFolder)
                        .heightIn(min = spacing.settingRowMinHeight)
                        .padding(horizontal = spacing.rowInset, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(PickGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = SheshIcons.Plus,
                        contentDescription = null,
                        modifier = Modifier.size(PickGlyph),
                        tint = colors.accentText,
                    )
                    Text(
                        text = stringResource(R.string.edit_folder_add),
                        modifier = Modifier.weight(1f),
                        style = SheshTheme.type.settingLabel,
                        color = colors.accentText,
                    )
                }
            } else {
                NewFolderForm(name = newFolderName, state = state, actions = actions)
            }
        }
    }
}

@Composable
private fun NewFolderForm(name: String, state: CodeFormUiState, actions: CodeEditActions) {
    val spacing = SheshTheme.spacing
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = spacing.rowInset, end = spacing.rowInset, top = 12.dp, bottom = spacing.xs),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        SheshTextField(
            value = name,
            onValueChange = { typed ->
                if (state.errorCode != null) actions.onDismissError()
                actions.onNewFolderNameChange(typed)
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            placeholder = stringResource(R.string.folders_name_placeholder),
            enabled = !state.busy,
            isError = state.errorCode != null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onAny = { actions.onCreateFolder() }),
        )
        state.errorCode?.let { code ->
            InlineMessage(
                text = stringResource(ErrorText.of(code)),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
            GhostButton(
                text = stringResource(R.string.common_cancel),
                onClick = {
                    if (state.errorCode != null) actions.onDismissError()
                    actions.onCancelNewFolder()
                },
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                text = stringResource(R.string.edit_folder_create),
                onClick = actions.onCreateFolder,
                modifier = Modifier.weight(1f),
                enabled = name.isNotBlank(),
                loading = state.busy,
            )
        }
    }
}

@Composable
private fun SecretGroup(state: CodeFormUiState, actions: CodeEditActions) {
    val revealed = state.revealedSecret
    GroupedSurface {
        if (revealed != null) {
            FieldRow(label = stringResource(R.string.edit_secret_label)) {
                SelectionContainer {
                    Text(
                        text = revealed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        style = SheshTheme.type.mono.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            textDirection = TextDirection.Ltr,
                        ),
                        color = SheshTheme.colors.accentText,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            SettingRow(
                title = stringResource(R.string.edit_secret_hide),
                onClick = actions.onHideSecret,
                leadingIcon = SheshIcons.EyeOff,
                tone = SettingTone.ACTION,
            )
        } else {
            SettingRow(
                title = stringResource(R.string.edit_reveal),
                onClick = actions.onRequestReveal,
                leadingIcon = SheshIcons.Eye,
                tone = SettingTone.ACTION,
            )
        }
    }
}

@Composable
private fun ReauthDialog(reauth: ReauthUiState, actions: CodeEditActions) {
    SheshDialog(
        onDismissRequest = actions.onCancelReauth,
        title = stringResource(R.string.edit_reveal_title),
        text = stringResource(R.string.edit_reveal_text),
        content = {
            PasswordField(
                value = reauth.password,
                onValueChange = actions.onReauthPasswordChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.unlock_password_placeholder),
                enabled = !reauth.busy,
                isError = reauth.errorCode != null,
                onImeAction = actions.onReauthWithPassword,
            )
            reauth.errorCode?.let { code ->
                InlineMessage(
                    text = stringResource(ErrorText.of(code)),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (reauth.shortcutAvailable) {
                SecondaryButton(
                    text = stringResource(R.string.edit_reveal_shortcut),
                    onClick = actions.onReauthWithShortcut,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !reauth.busy,
                    icon = SheshIcons.ShieldCheck,
                )
            }
        },
    ) {
        GhostButton(
            text = stringResource(R.string.common_cancel),
            onClick = actions.onCancelReauth,
            modifier = Modifier.weight(1f),
        )
        PrimaryButton(
            text = stringResource(R.string.edit_reveal_show),
            onClick = actions.onReauthWithPassword,
            modifier = Modifier.weight(1f),
            enabled = reauth.password.isNotEmpty(),
            loading = reauth.busy,
        )
    }
}

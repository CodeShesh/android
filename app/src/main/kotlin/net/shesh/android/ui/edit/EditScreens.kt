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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import net.shesh.android.core.Folder
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.core.Phone
import net.shesh.android.ui.app.ErrorText
import net.shesh.android.ui.components.Banner
import net.shesh.android.ui.components.BannerTone
import net.shesh.android.ui.components.BrandTile
import net.shesh.android.ui.components.rememberBrandCatalog
import net.shesh.android.ui.components.ConfirmDialog
import net.shesh.android.ui.components.DangerButton
import net.shesh.android.ui.components.EmptyState
import net.shesh.android.ui.components.GhostButton
import net.shesh.android.ui.components.InlineMessage
import net.shesh.android.ui.components.PasswordField
import net.shesh.android.ui.components.PillOption
import net.shesh.android.ui.components.PillToggle
import net.shesh.android.ui.components.PrimaryButton
import net.shesh.android.ui.components.ScreenHeader
import net.shesh.android.ui.components.SearchField
import net.shesh.android.ui.components.SecondaryButton
import net.shesh.android.ui.components.SheetHeader
import net.shesh.android.ui.components.SheshBottomSheet
import net.shesh.android.ui.components.SheshDialog
import net.shesh.android.ui.components.SheshTextField
import net.shesh.android.ui.components.Spinner
import net.shesh.android.ui.components.bidiIsolated
import net.shesh.android.ui.components.dashedBorder
import net.shesh.android.ui.components.ltrIsolated
import net.shesh.android.ui.icons.SetupIcons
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
private const val CHEVRON_OPEN_DEGREES = 180f
private const val PERIOD_MAX_LENGTH = 3
private const val SCAN_FRAME_FILL_ALPHA = 0.05f
private val DigitChoices = listOf(6, 7, 8)
private val LogoPreviewSize = 44.dp
private val LogoOptionSize = 52.dp
private const val LOGO_BATCH = 60
private val ChipIconSize = 13.dp
private val ScanFrameMaxSize = 260.dp
private val ScanCornerLength = 34.dp
private val ScanCornerRadius = 16.dp
private val ScanCornerStroke = 3.dp

@Composable
fun CodeEditScreen(
    state: CodeFormUiState,
    actions: CodeEditActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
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
            .background(colors.bgPrimary)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        ScreenHeader(title = stringResource(title), onBack = actions.onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(start = 14.dp, end = 14.dp, top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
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
            DetailsFields(state = state, actions = actions)
            LogoField(state = state, onOpen = actions.onOpenLogoPicker)
            AdvancedSection(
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
            state.revealedSecret?.let { secret -> RevealedSecret(secret = secret) }
            FormButtons(state = state, actions = actions)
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
private fun DetailsFields(state: CodeFormUiState, actions: CodeEditActions) {
    val focusManager = LocalFocusManager.current
    val fieldModifier = Modifier
        .fillMaxWidth()
        .alpha(if (state.readOnly) READ_ONLY_ALPHA else 1f)
    FormField(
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
    FormField(label = stringResource(R.string.edit_account)) {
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
        FormField(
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

@Composable
private fun fieldError(state: CodeFormUiState, error: FieldError, message: Int): String? =
    if (error in state.fieldErrors) stringResource(message) else null

@Composable
private fun LogoField(state: CodeFormUiState, onOpen: () -> Unit) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    val hasLogo = rememberBrandCatalog()?.logoFor(state.logo, state.label) != null
    FormField(label = stringResource(R.string.edit_logo)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (state.readOnly) READ_ONLY_ALPHA else 1f)
                .clip(shape)
                .background(colors.bgSecondary)
                .border(1.dp, colors.border, shape)
                .clickable(enabled = !state.readOnly, role = Role.Button, onClick = onOpen)
                .padding(SheshTheme.spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(SheshTheme.spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BrandTile(logo = state.logo, label = state.label, size = LogoPreviewSize)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = stringResource(R.string.edit_logo_pick),
                    style = SheshTheme.type.rowTitle,
                    color = colors.textPrimary,
                )
                if (!hasLogo) {
                    Text(
                        text = stringResource(R.string.edit_logo_none_hint),
                        style = SheshTheme.type.rowText,
                        color = colors.textMuted,
                    )
                }
            }
            Icon(
                imageVector = SheshIcons.ChevronForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = colors.textMuted,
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
        SheetHeader(title = stringResource(R.string.edit_logo), icon = SheshIcons.Image)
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
                style = SheshTheme.type.rowText,
                color = SheshTheme.colors.textMuted,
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
                color = SheshTheme.colors.textMuted,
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
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.logoTile
    Box(
        modifier = Modifier
            .size(LogoOptionSize)
            .clip(shape)
            .border(2.dp, if (selected) colors.accentLight else Color.Transparent, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BrandTile(logo = logo, label = label, size = LogoOptionSize)
    }
}

@Composable
private fun AdvancedSection(
    state: CodeFormUiState,
    actions: CodeEditActions,
    modifier: Modifier = Modifier,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    val digitsInvalid = FieldError.DIGITS_INVALID in state.fieldErrors
    val periodInvalid = FieldError.PERIOD_INVALID in state.fieldErrors
    val open = state.showAdvanced || digitsInvalid || periodInvalid
    var periodText by rememberSaveable { mutableStateOf(state.period.toString()) }
    LaunchedEffect(state.period) {
        if ((periodText.toIntOrNull() ?: 0) != state.period) periodText = state.period.toString()
    }
    val periodLabel = stringResource(R.string.edit_period)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SheshTheme.spacing.sm)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SheshTheme.shapes.small)
                .clickable(role = Role.Button, onClick = actions.onToggleAdvanced)
                .heightIn(min = SheshTheme.spacing.touchTarget)
                .padding(vertical = SheshTheme.spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.edit_advanced),
                modifier = Modifier.weight(1f),
                style = SheshTheme.type.buttonSmall,
                color = colors.accentLight,
            )
            Icon(
                imageVector = SheshIcons.ChevronDown,
                contentDescription = null,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(if (open) CHEVRON_OPEN_DEGREES else 0f),
                tint = colors.accentLight,
            )
        }
        if (open) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (state.readOnly) READ_ONLY_ALPHA else 1f)
                    .clip(shape)
                    .background(colors.bgSecondary)
                    .border(1.dp, colors.border, shape)
                    .padding(SheshTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(SheshTheme.spacing.lg),
            ) {
                FormField(label = stringResource(R.string.edit_algorithm)) {
                    PillToggle(
                        options = OtpAlgorithm.entries.map { PillOption(it, it.name) },
                        selected = state.algorithm,
                        onSelect = { if (!state.readOnly) actions.onAlgorithmChange(it) },
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    )
                }
                FormField(
                    label = stringResource(R.string.edit_digits),
                    error = if (digitsInvalid) stringResource(R.string.error_invalid_digits) else null,
                ) {
                    PillToggle(
                        options = DigitChoices.map { PillOption(it, it.toString()) },
                        selected = state.digits,
                        onSelect = { if (!state.readOnly) actions.onDigitsChange(it) },
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    )
                }
                FormField(
                    label = periodLabel,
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhonesSection(state: CodeFormUiState, actions: CodeEditActions) {
    FormField(
        label = stringResource(R.string.edit_phones),
        hint = stringResource(R.string.edit_phones_hint),
    ) {
        when {
            !state.onAccount -> Banner(
                text = stringResource(R.string.edit_phones_need_sync),
                actionLabel = stringResource(R.string.edit_phones_sync),
                onAction = actions.onSyncForPhones,
            )
            state.phones.isEmpty() -> ChipPanel {
                if (state.busy) {
                    Spinner(modifier = Modifier.padding(SheshTheme.spacing.md))
                } else {
                    PanelNote(text = stringResource(R.string.edit_phones_none))
                }
            }
            else -> ChipPanel {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(SheshTheme.spacing.sm)) {
                    state.phones.forEach { phone -> PhoneChip(phone = phone, state = state, onToggle = actions.onTogglePhone) }
                }
            }
        }
    }
}

@Composable
private fun PhoneChip(phone: Phone, state: CodeFormUiState, onToggle: (String) -> Unit) {
    val receivesAll = phone.codeIds == null
    PickerChip(
        text = phone.number.ltrIsolated(),
        selected = receivesAll || phone.id in state.phoneIds,
        onToggle = { onToggle(phone.id) },
        enabled = !receivesAll,
        icon = SheshIcons.Phone,
        badges = listOfNotNull(
            if (phone.isPrimary) stringResource(R.string.edit_phone_primary) else null,
            if (receivesAll) stringResource(R.string.edit_phones_all) else null,
        ),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoldersSection(state: CodeFormUiState, actions: CodeEditActions) {
    val newFolderName = state.newFolderName
    FormField(label = stringResource(R.string.edit_folders)) {
        ChipPanel {
            if (state.folders.isEmpty() && newFolderName == null) {
                PanelNote(text = stringResource(R.string.edit_folders_none))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(SheshTheme.spacing.sm)) {
                state.folders.forEach { folder ->
                    FolderChip(folder = folder, selected = folder.id in state.folderIds, onToggle = actions.onToggleFolder)
                }
                if (newFolderName == null) {
                    AddFolderChip(onClick = actions.onStartNewFolder)
                }
            }
            if (newFolderName != null) {
                NewFolderForm(name = newFolderName, state = state, actions = actions)
            }
        }
    }
}

@Composable
private fun FolderChip(folder: Folder, selected: Boolean, onToggle: (String) -> Unit) {
    PickerChip(
        text = folder.name,
        selected = selected,
        onToggle = { onToggle(folder.id) },
        icon = SheshIcons.Folder,
    )
}

@Composable
private fun NewFolderForm(name: String, state: CodeFormUiState, actions: CodeEditActions) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = SheshTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(SheshTheme.spacing.md),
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
        Row(horizontalArrangement = Arrangement.spacedBy(SheshTheme.spacing.md)) {
            GhostButton(
                text = stringResource(R.string.common_cancel),
                onClick = {
                    if (state.errorCode != null) actions.onDismissError()
                    actions.onCancelNewFolder()
                },
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(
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
private fun RevealedSecret(secret: String) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.small
    FormField(label = stringResource(R.string.edit_secret_label)) {
        SelectionContainer {
            Text(
                text = secret,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.bgInput)
                    .border(1.dp, colors.border, shape)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                style = SheshTheme.type.mono.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    textDirection = TextDirection.Ltr,
                ),
                color = colors.accentLight,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun FormButtons(state: CodeFormUiState, actions: CodeEditActions) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = SheshTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(SheshTheme.spacing.md),
    ) {
        PrimaryButton(
            text = stringResource(R.string.edit_save),
            onClick = actions.onSave,
            modifier = Modifier.fillMaxWidth(),
            loading = state.busy,
        )
        if (!state.isNew) {
            if (state.revealedSecret == null) {
                GhostButton(
                    text = stringResource(R.string.edit_reveal),
                    onClick = actions.onRequestReveal,
                    modifier = Modifier.fillMaxWidth(),
                    icon = SheshIcons.Eye,
                )
            } else {
                GhostButton(
                    text = stringResource(R.string.edit_secret_hide),
                    onClick = actions.onHideSecret,
                    modifier = Modifier.fillMaxWidth(),
                    icon = SheshIcons.EyeOff,
                )
            }
        }
        if (!state.isNew && !state.readOnly) {
            DangerButton(
                text = stringResource(R.string.edit_delete),
                onClick = actions.onRequestDelete,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.busy,
                icon = SheshIcons.Trash,
            )
        }
        GhostButton(
            text = stringResource(R.string.common_cancel),
            onClick = actions.onBack,
            modifier = Modifier.fillMaxWidth(),
        )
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

@Composable
private fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier.fillMaxWidth(),
        style = SheshTheme.type.fieldLabel,
        color = SheshTheme.colors.textMuted,
    )
}

@Composable
private fun FormField(
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = SheshTheme.colors
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SheshTheme.spacing.md)) {
        FieldLabel(text = label)
        if (hint != null) {
            Text(text = hint, style = SheshTheme.type.caption, color = colors.textMuted)
        }
        content()
        if (error != null) {
            Text(
                text = error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = SheshTheme.type.caption.copy(fontWeight = FontWeight.SemiBold),
                color = colors.danger,
            )
        }
    }
}

@Composable
private fun ChipPanel(content: @Composable ColumnScope.() -> Unit) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.control
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgSecondary)
            .border(1.dp, colors.border, shape)
            .padding(horizontal = 10.dp, vertical = SheshTheme.spacing.xs),
        content = content,
    )
}

@Composable
private fun PanelNote(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(vertical = SheshTheme.spacing.md),
        style = SheshTheme.type.caption,
        color = SheshTheme.colors.textMuted,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickerChip(
    text: String,
    selected: Boolean,
    onToggle: () -> Unit,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    badges: List<String> = emptyList(),
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.pill
    val highlighted = selected && enabled
    val contentColor = if (highlighted) colors.accentTintFg else colors.textSecondary
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = SheshTheme.spacing.touchTarget, minHeight = SheshTheme.spacing.touchTarget)
            .toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() }),
        contentAlignment = Alignment.Center,
    ) {
        FlowRow(
            modifier = Modifier
                .clip(shape)
                .background(if (highlighted) colors.accentBg else colors.surfaceSubtle)
                .border(1.dp, if (highlighted) colors.accentLight else colors.border, shape)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(SheshTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(SheshTheme.spacing.xxs),
        ) {
            Row(
                modifier = Modifier.align(Alignment.CenterVertically),
                horizontalArrangement = Arrangement.spacedBy(SheshTheme.spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val leading = if (selected) SheshIcons.Check else icon
                if (leading != null) {
                    Icon(imageVector = leading, contentDescription = null, modifier = Modifier.size(ChipIconSize), tint = contentColor)
                }
                Text(
                    text = text,
                    modifier = Modifier.weight(1f, fill = false),
                    style = SheshTheme.type.pillToggle,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            badges.forEach { badge ->
                Text(
                    text = badge,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .clip(SheshTheme.shapes.badge)
                        .background(colors.surfaceHover)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    style = SheshTheme.type.miniBadge,
                    color = contentColor,
                )
            }
        }
    }
}

@Composable
private fun AddFolderChip(onClick: () -> Unit) {
    val colors = SheshTheme.colors
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = SheshTheme.spacing.touchTarget, minHeight = SheshTheme.spacing.touchTarget)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .dashedBorder(colors.borderHover, cornerRadius = 20.dp)
                .padding(horizontal = 11.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = SheshIcons.Plus, contentDescription = null, modifier = Modifier.size(ChipIconSize), tint = colors.textSecondary)
            Text(
                text = stringResource(R.string.edit_folder_add),
                style = SheshTheme.type.pillToggle,
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

enum class ScanState { NEEDS_PERMISSION, DENIED, SCANNING, UNAVAILABLE }

data class ScanActions(
    val onRequestPermission: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onPickImage: () -> Unit,
    val onTypeIn: () -> Unit,
    val onBack: () -> Unit,
)

@Composable
fun ScanScreen(
    state: ScanState,
    actions: ScanActions,
    modifier: Modifier = Modifier,
    camera: @Composable (Modifier) -> Unit = {},
) {
    val colors = SheshTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
            .navigationBarsPadding(),
    ) {
        ScreenHeader(title = stringResource(R.string.add_scan), onBack = actions.onBack)
        when (state) {
            ScanState.NEEDS_PERMISSION -> ScanNotice(
                icon = SetupIcons.Camera,
                title = stringResource(R.string.scan_permission_title),
                description = stringResource(R.string.scan_permission_text),
                actionLabel = stringResource(R.string.scan_permission_allow),
                onAction = actions.onRequestPermission,
                onTypeIn = actions.onTypeIn,
            )
            ScanState.DENIED -> ScanNotice(
                icon = SheshIcons.AlertTriangle,
                title = stringResource(R.string.scan_denied_title),
                description = stringResource(R.string.scan_denied_text),
                actionLabel = stringResource(R.string.scan_open_settings),
                onAction = actions.onOpenSettings,
                onTypeIn = actions.onTypeIn,
            )
            ScanState.SCANNING -> ScanSurface(onTypeIn = actions.onTypeIn, camera = camera)
            ScanState.UNAVAILABLE -> ScanNotice(
                icon = SheshIcons.AlertTriangle,
                title = stringResource(R.string.scan_unavailable_title),
                description = stringResource(R.string.scan_unavailable_text),
                actionLabel = stringResource(R.string.add_image),
                onAction = actions.onPickImage,
                onTypeIn = actions.onTypeIn,
            )
        }
    }
}

@Composable
private fun ColumnScope.ScanNotice(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
    onTypeIn: () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = SheshTheme.spacing.xxl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyState(
            icon = icon,
            title = title,
            description = description,
            actionLabel = actionLabel,
            onAction = onAction,
        )
        GhostButton(
            text = stringResource(R.string.add_manual),
            onClick = onTypeIn,
            icon = SetupIcons.Keyboard,
        )
    }
}

@Composable
private fun ColumnScope.ScanSurface(onTypeIn: () -> Unit, camera: @Composable (Modifier) -> Unit) {
    val colors = SheshTheme.colors
    val frameColor = colors.accentLight
    val frameFill = colors.onAccent.copy(alpha = SCAN_FRAME_FILL_ALPHA)
    val frameDescription = stringResource(R.string.scan_frame_a11y)
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.scrim)
            .verticalScroll(rememberScrollState())
            .padding(SheshTheme.spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = ScanFrameMaxSize)
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(SheshTheme.shapes.card)
                .background(frameFill)
                .drawWithContent {
                    drawContent()
                    drawScanCorners(frameColor)
                }
                .semantics { contentDescription = frameDescription },
        ) {
            camera(Modifier.fillMaxSize())
        }
        Text(
            text = stringResource(R.string.scan_hint),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = SheshTheme.type.bodySmall,
            color = colors.onAccent,
            textAlign = TextAlign.Center,
        )
        SecondaryButton(
            text = stringResource(R.string.add_manual),
            onClick = onTypeIn,
            icon = SetupIcons.Keyboard,
        )
    }
}

private fun DrawScope.drawScanCorners(color: Color) {
    val stroke = ScanCornerStroke.toPx()
    val inset = stroke / 2f
    val radius = ScanCornerRadius.toPx()
    val length = ScanCornerLength.toPx()
    val corners = listOf(
        Offset(inset, inset) to Offset(1f, 1f),
        Offset(size.width - inset, inset) to Offset(-1f, 1f),
        Offset(inset, size.height - inset) to Offset(1f, -1f),
        Offset(size.width - inset, size.height - inset) to Offset(-1f, -1f),
    )
    corners.forEach { (origin, direction) ->
        val path = Path().apply {
            moveTo(origin.x, origin.y + direction.y * length)
            lineTo(origin.x, origin.y + direction.y * radius)
            quadraticTo(origin.x, origin.y, origin.x + direction.x * radius, origin.y)
            lineTo(origin.x + direction.x * length, origin.y)
        }
        drawPath(path = path, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round))
    }
}

data class PasteLinkActions(
    val onLinkChange: (String) -> Unit,
    val onPasteFromClipboard: () -> Unit,
    val onContinue: () -> Unit,
    val onDismiss: () -> Unit,
)

@Composable
fun PasteLinkSheet(
    link: String,
    errorCode: String?,
    actions: PasteLinkActions,
    modifier: Modifier = Modifier,
) {
    SheshBottomSheet(onDismissRequest = actions.onDismiss, modifier = modifier) {
        SheetHeader(
            title = stringResource(R.string.add_paste_link),
            icon = SheshIcons.Link,
            description = stringResource(R.string.paste_desc),
        )
        FormField(label = stringResource(R.string.paste_link_label)) {
            SheshTextField(
                value = link,
                onValueChange = actions.onLinkChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.paste_placeholder),
                isError = errorCode != null,
                leftToRight = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    autoCorrectEnabled = false,
                ),
                keyboardActions = KeyboardActions(onAny = { actions.onContinue() }),
            )
            SecondaryButton(
                text = stringResource(R.string.paste_from_clipboard),
                onClick = actions.onPasteFromClipboard,
                modifier = Modifier.fillMaxWidth(),
                icon = SheshIcons.Clipboard,
            )
        }
        if (errorCode != null) {
            InlineMessage(
                text = stringResource(ErrorText.of(errorCode)),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = SheshTheme.spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(SheshTheme.spacing.md),
        ) {
            GhostButton(
                text = stringResource(R.string.common_cancel),
                onClick = actions.onDismiss,
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(
                text = stringResource(R.string.common_continue),
                onClick = actions.onContinue,
                modifier = Modifier.weight(1f),
                enabled = link.isNotBlank(),
            )
        }
    }
}

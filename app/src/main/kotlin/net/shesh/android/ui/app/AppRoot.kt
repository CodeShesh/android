package net.shesh.android.ui.app

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import net.shesh.android.ui.components.SheshBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import net.shesh.android.AppContainer
import net.shesh.android.core.AppWall
import net.shesh.android.core.VaultState
import net.shesh.android.navigation.PlatformKeys
import net.shesh.android.navigation.Routes
import net.shesh.android.settings.ThemeChoice
import net.shesh.android.ui.account.AccountActions
import net.shesh.android.ui.account.AccountScreen
import net.shesh.android.ui.account.AccountViewModel
import net.shesh.android.ui.codes.AddCodeActions
import net.shesh.android.ui.codes.AddCodeSheet
import net.shesh.android.ui.codes.CardAction
import net.shesh.android.ui.codes.CodesActions
import net.shesh.android.ui.codes.CodesScreen
import net.shesh.android.ui.codes.CodesViewModel
import net.shesh.android.ui.edit.CodeEditActions
import net.shesh.android.ui.edit.CodeEditScreen
import net.shesh.android.ui.edit.CodeEditViewModel
import net.shesh.android.ui.edit.PasteLinkActions
import net.shesh.android.ui.edit.PasteLinkSheet
import net.shesh.android.ui.edit.ScanActions
import net.shesh.android.ui.edit.ScanScreen
import net.shesh.android.ui.edit.ScanState
import net.shesh.android.ui.folders.FoldersActions
import net.shesh.android.ui.folders.FoldersScreen
import net.shesh.android.ui.folders.FoldersViewModel
import net.shesh.android.ui.phones.PhonesActions
import net.shesh.android.ui.phones.PhonesScreen
import net.shesh.android.ui.phones.PhonesViewModel
import net.shesh.android.ui.settings.AboutScreen
import net.shesh.android.ui.settings.ChangePasswordActions
import net.shesh.android.ui.settings.ChangePasswordScreen
import net.shesh.android.ui.settings.PolicyScreen
import net.shesh.android.ui.settings.SettingsActions
import net.shesh.android.ui.settings.SettingsScreen
import net.shesh.android.ui.settings.SettingsViewModel
import net.shesh.android.ui.start.AppearancePickers
import net.shesh.android.ui.start.ConnectActions
import net.shesh.android.ui.start.ConnectScreen
import net.shesh.android.ui.start.ConnectStep
import net.shesh.android.ui.start.ConnectViewModel
import net.shesh.android.ui.start.CreateVaultActions
import net.shesh.android.ui.start.CreateVaultScreen
import net.shesh.android.ui.start.StartViewModel
import net.shesh.android.ui.start.UnlockActions
import net.shesh.android.ui.start.UnlockScreen
import net.shesh.android.ui.start.WelcomeScreen
import net.shesh.android.ui.theme.SheshTheme
import net.shesh.android.ui.transfer.ExportActions
import net.shesh.android.ui.transfer.ExportScreen
import net.shesh.android.ui.transfer.ExportViewModel
import net.shesh.android.ui.transfer.ImportActions
import net.shesh.android.ui.transfer.ImportScreen
import net.shesh.android.ui.transfer.ImportViewModel

@Composable
fun AppRoot(container: AppContainer) {
    val appVm = viewModel {
        AppViewModel(container.core, container.crashReports, container.preferences, container.language, container.fakeCore)
    }
    val settingsVm = viewModel {
        SettingsViewModel(container.core, container.preferences, container.language, container.appVersion)
    }
    val startVm = viewModel { StartViewModel(container.core) }
    val app by appVm.state.collectAsStateWithLifecycle()
    val settings by settingsVm.state.collectAsStateWithLifecycle()
    val showWelcome by startVm.showWelcome.collectAsStateWithLifecycle()
    val dark = when (app.theme) {
        ThemeChoice.SYSTEM -> isSystemInDarkTheme()
        ThemeChoice.LIGHT -> false
        ThemeChoice.DARK -> true
    }
    val activity = LocalActivity.current
    val appearance = AppearancePickers(
        theme = settings.theme,
        language = settings.language,
        onThemeChange = settingsVm::setTheme,
        onLanguageChange = settingsVm::setLanguage,
    )

    SheshTheme(dark = dark) {
        Column(Modifier.fillMaxSize()) {
            PreviewBanner(Modifier.fillMaxWidth())
            Box(Modifier.weight(1f)) {
                when {
                    app.wall == AppWall.UPDATE_REQUIRED -> UpdateRequiredWall(onClose = { activity?.finish() })
                    app.vaultState == VaultState.NO_VAULT -> {
                        val state by startVm.create.collectAsStateWithLifecycle()
                        CreateVaultScreen(
                            state = state,
                            actions = CreateVaultActions(startVm::onPasswordChange, startVm::onConfirmationChange, startVm::createVault),
                            appearance = appearance,
                        )
                    }
                    app.vaultState == VaultState.LOCKED -> {
                        val state by startVm.unlock.collectAsStateWithLifecycle()
                        LaunchedEffect(Unit) { startVm.onUnlockScreenShown() }
                        UnlockScreen(
                            state = state,
                            actions = UnlockActions(
                                onPasswordChange = startVm::onUnlockPasswordChange,
                                onSubmit = startVm::unlockWithPassword,
                                onOpenShortcut = startVm::openShortcutPrompt,
                                onShortcutAccepted = startVm::onShortcutAccepted,
                                onShortcutCancelled = startVm::onShortcutCancelled,
                                onTurnShortcutOnAgain = startVm::unlockWithPassword,
                            ),
                            appearance = appearance,
                        )
                    }
                    else -> MainContent(container, appVm, settingsVm, startVm, showWelcome, app.linked)
                }
            }
        }
        if (app.wall == AppWall.UNLINKED_BY_SERVER && app.vaultState == VaultState.UNLOCKED) {
            UnlinkedByServerDialog(onDismiss = appVm::dismissWall)
        }
        if (app.askCrashConsent) {
            CrashConsentDialog(onSend = { appVm.answerCrashConsent(true) }, onDontSend = { appVm.answerCrashConsent(false) })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainContent(
    container: AppContainer,
    appVm: AppViewModel,
    settingsVm: SettingsViewModel,
    startVm: StartViewModel,
    showWelcome: Boolean,
    linked: Boolean,
) {
    val nav = rememberNavController()
    val context = LocalContext.current
    var addSheetOpen by rememberSaveable { mutableStateOf(false) }
    var pasteLink by rememberSaveable { mutableStateOf<String?>(null) }
    var pasteError by remember { mutableStateOf<String?>(null) }
    var connectAfterWelcome by rememberSaveable { mutableStateOf(false) }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) nav.navigate(Routes.edit())
    }

    if (showWelcome) {
        WelcomeScreen(
            onConnect = {
                connectAfterWelcome = true
                startVm.finishWelcome()
            },
            onUseLocally = startVm::finishWelcome,
        )
        return
    }

    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val tab = when (route) {
        Routes.PHONES -> MainTab.PHONES
        Routes.ACCOUNT -> MainTab.ACCOUNT
        Routes.CODES -> MainTab.CODES
        else -> null
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            LaunchedEffect(connectAfterWelcome) {
                if (connectAfterWelcome) {
                    connectAfterWelcome = false
                    nav.navigate(Routes.CONNECT)
                }
            }
            NavHost(navController = nav, startDestination = Routes.CODES) {
                composable(Routes.CODES) {
                    val vm = viewModel { CodesViewModel(container.core, container.preferences) }
                    val state by vm.state.collectAsStateWithLifecycle()
                    CodesScreen(
                        state = state,
                        actions = CodesActions(
                            onCopy = { row ->
                                row.value?.let { copySensitive(context, it.current) }
                                vm.onCopied(row.code.id)
                            },
                            onCardAction = { row, action ->
                                when (action) {
                                    CardAction.COPY -> {
                                        row.value?.let { copySensitive(context, it.current) }
                                        vm.onCopied(row.code.id)
                                    }
                                    CardAction.SELECT -> vm.startSelecting(row.code.id)
                                    CardAction.EDIT, CardAction.ASSIGN_PHONES -> nav.navigate(Routes.edit(row.code.id))
                                    CardAction.DELETE -> vm.requestBulk(net.shesh.android.core.BulkAction.DELETE, ids = listOf(row.code.id))
                                }
                            },
                            onLongPress = { vm.startSelecting(it.code.id) },
                            onToggleSelected = { vm.toggleSelected(it.code.id) },
                            onSelectAll = vm::selectAll,
                            onStopSelecting = vm::stopSelecting,
                            onStartSelecting = { vm.startSelecting() },
                            onBulk = { action, target -> vm.requestBulk(action, target) },
                            onConfirmBulk = vm::confirmBulk,
                            onCancelBulk = vm::cancelBulk,
                            onDismissBulkResult = vm::clearBulkResult,
                            onLoadPhones = vm::loadPhones,
                            onAdd = { addSheetOpen = true },
                            onToggleSearch = vm::toggleSearch,
                            onQueryChange = vm::onQueryChange,
                            onFilter = vm::selectFilter,
                            onSetCollectionsHidden = vm::setCollectionsHidden,
                            onManageFolders = { nav.navigate(Routes.FOLDERS) },
                            onRefresh = vm::refresh,
                            onLock = appVm::lock,
                            onSettings = { nav.navigate(Routes.SETTINGS) },
                            onReconnect = { nav.navigate(Routes.CONNECT) },
                            onConnect = { nav.navigate(Routes.CONNECT) },
                            onRetryLocked = vm::refresh,
                            onDismissCopied = vm::clearCopied,
                            onDismissError = vm::clearError,
                        ),
                    )
                }
                composable(Routes.PHONES) {
                    val vm = viewModel { PhonesViewModel(container.core) }
                    val state by vm.state.collectAsStateWithLifecycle()
                    LaunchedEffect(Unit) { vm.load() }
                    PhonesScreen(
                        state = state,
                        actions = PhonesActions(
                            onConnect = { nav.navigate(Routes.CONNECT) },
                            onEditCodes = vm::editCodes,
                            onCodesModeChange = vm::onCodesModeChange,
                            onToggleCode = vm::toggleCode,
                            onSetPin = vm::startSetPin,
                            onPinChange = vm::onPinChange,
                            onRevealPin = vm::startRevealPin,
                            onHidePin = vm::hidePin,
                            onPasswordChange = vm::onPasswordChange,
                            onConfirm = vm::confirm,
                            onDismiss = vm::dismiss,
                            onRetry = vm::load,
                        ),
                    )
                }
                composable(Routes.ACCOUNT) {
                    val vm = viewModel { AccountViewModel(container.core) }
                    val state by vm.state.collectAsStateWithLifecycle()
                    LaunchedEffect(Unit) { vm.load() }
                    AccountScreen(
                        state = state,
                        actions = AccountActions(
                            onSyncNow = vm::syncNow,
                            onRevoke = vm::requestRevoke,
                            onConfirmRevoke = vm::confirmRevoke,
                            onCancelRevoke = vm::cancelRevoke,
                            onDisconnect = vm::requestDisconnect,
                            onConfirmDisconnect = vm::confirmDisconnect,
                            onCancelDisconnect = vm::cancelDisconnect,
                            onDismissDisconnectResult = {
                                vm.clearDisconnectResult()
                                nav.navigate(Routes.CODES) { popUpTo(Routes.CODES) { inclusive = true } }
                            },
                            onPolicy = { nav.navigate(Routes.POLICY) },
                            onReconnect = { nav.navigate(Routes.CONNECT) },
                            onRetry = vm::load,
                            onDismissError = vm::clearError,
                        ),
                    )
                }
                composable(Routes.CONNECT) {
                    val vm = viewModel { ConnectViewModel(container.core) }
                    val state by vm.state.collectAsStateWithLifecycle()
                    ConnectScreen(
                        state = state,
                        actions = ConnectActions(
                            onServerUrlChange = vm::onServerUrlChange,
                            onToggleAdvanced = vm::toggleAdvanced,
                            onStart = vm::start,
                            onOpenBrowser = { },
                            onCancel = vm::cancel,
                            onRetry = vm::reset,
                            onDone = {
                                if (state.step == ConnectStep.APPROVED) {
                                    nav.navigate(Routes.CODES) { popUpTo(Routes.CODES) { inclusive = true } }
                                } else {
                                    nav.popBackStack()
                                }
                            },
                            onBack = {
                                vm.cancel()
                                nav.popBackStack()
                            },
                        ),
                    )
                }
                composable(
                    route = Routes.EDIT_PATTERN,
                    arguments = listOf(
                        navArgument(Routes.ARG_CODE_ID) { type = NavType.StringType; defaultValue = "" },
                        navArgument(Routes.ARG_LINK) { type = NavType.StringType; defaultValue = "" },
                    ),
                ) { entry ->
                    val vm = viewModel { CodeEditViewModel(container.core) }
                    val state by vm.state.collectAsStateWithLifecycle()
                    val codeId = entry.arguments?.getString(Routes.ARG_CODE_ID).orEmpty().ifEmpty { null }
                    val link = entry.arguments?.getString(Routes.ARG_LINK).orEmpty().ifEmpty { null }
                    LaunchedEffect(codeId, link) { vm.load(codeId, link) }
                    LaunchedEffect(state.saved) { if (state.saved) nav.popBackStack() }
                    CodeEditScreen(
                        state = state,
                        actions = CodeEditActions(
                            onLabelChange = vm::onLabelChange,
                            onAccountChange = vm::onAccountChange,
                            onSecretChange = vm::onSecretChange,
                            onPasteSecret = { readClipboard(context)?.let(vm::onSecretChange) },
                            onAlgorithmChange = vm::onAlgorithmChange,
                            onDigitsChange = vm::onDigitsChange,
                            onPeriodChange = vm::onPeriodChange,
                            onToggleAdvanced = vm::toggleAdvanced,
                            onOpenLogoPicker = vm::openLogoPicker,
                            onCloseLogoPicker = vm::closeLogoPicker,
                            onLogoChange = vm::onLogoChange,
                            onToggleFolder = vm::toggleFolder,
                            onStartNewFolder = vm::startNewFolder,
                            onNewFolderNameChange = vm::onNewFolderNameChange,
                            onCreateFolder = vm::createFolder,
                            onCancelNewFolder = vm::cancelNewFolder,
                            onTogglePhone = vm::togglePhone,
                            onSyncForPhones = vm::syncThenLoadPhones,
                            onSave = vm::save,
                            onRequestDelete = vm::requestDelete,
                            onConfirmDelete = vm::confirmDelete,
                            onCancelDelete = vm::cancelDelete,
                            onRequestReveal = vm::requestReveal,
                            onReauthPasswordChange = vm::onReauthPasswordChange,
                            onReauthWithPassword = vm::reauthWithPassword,
                            onReauthWithShortcut = vm::reauthWithShortcut,
                            onCancelReauth = vm::cancelReauth,
                            onHideSecret = vm::hideSecret,
                            onDismissError = vm::clearError,
                            onBack = { nav.popBackStack() },
                        ),
                    )
                }
                composable(Routes.SCAN) {
                    var scanState by rememberSaveable { mutableStateOf(ScanState.NEEDS_PERMISSION) }
                    ScanScreen(
                        state = scanState,
                        actions = ScanActions(
                            onRequestPermission = { scanState = ScanState.SCANNING },
                            onOpenSettings = { openAppSettings(context) },
                            onTypeIn = { nav.navigate(Routes.edit()) { popUpTo(Routes.SCAN) { inclusive = true } } },
                            onBack = { nav.popBackStack() },
                        ),
                    )
                }
                composable(Routes.FOLDERS) {
                    val vm = viewModel { FoldersViewModel(container.core) }
                    val state by vm.state.collectAsStateWithLifecycle()
                    FoldersScreen(
                        state = state,
                        actions = FoldersActions(
                            onCreate = vm::startCreate,
                            onRename = vm::startRename,
                            onDelete = vm::startDelete,
                            onNameChange = vm::onNameChange,
                            onConfirm = vm::confirm,
                            onDismiss = vm::dismiss,
                            onBack = { nav.popBackStack() },
                        ),
                    )
                }
                composable(Routes.IMPORT) {
                    val vm = viewModel { ImportViewModel(container.core) }
                    val state by vm.state.collectAsStateWithLifecycle()
                    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                        if (uri != null) readBytes(context, uri)?.let(vm::useFile) ?: vm.onFileError(PlatformKeys.FILE_READ_FAILED)
                    }
                    val openImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                        if (uri != null) readBytes(context, uri)?.let(vm::useFile) ?: vm.onFileError(PlatformKeys.FILE_READ_FAILED)
                    }
                    ImportScreen(
                        state = state,
                        actions = ImportActions(
                            onSource = vm::chooseSource,
                            onPickFile = { openFile.launch(arrayOf(PlatformKeys.MIME_ANY)) },
                            onPickImage = { openImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            onPastedChange = vm::onPastedChange,
                            onUsePasted = vm::usePasted,
                            onPasswordChange = vm::onPasswordChange,
                            onSubmitPassword = vm::submitPassword,
                            onToggleItem = vm::toggleItem,
                            onSelectAll = vm::selectAll,
                            onSkipDuplicatesChange = vm::onSkipDuplicatesChange,
                            onImport = vm::import,
                            onBack = { if (state.step == net.shesh.android.ui.transfer.ImportStep.SOURCE) nav.popBackStack() else vm.back() },
                            onDone = {
                                vm.reset()
                                nav.navigate(Routes.CODES) { popUpTo(Routes.CODES) { inclusive = true } }
                            },
                        ),
                    )
                }
                composable(Routes.EXPORT) {
                    val vm = viewModel { ExportViewModel(container.core) }
                    val state by vm.state.collectAsStateWithLifecycle()
                    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(PlatformKeys.MIME_ANY)) { uri ->
                        val file = state.file
                        if (uri != null && file != null && !writeBytes(context, uri, file.bytes)) {
                            vm.onFileError(PlatformKeys.FILE_WRITE_FAILED)
                        } else {
                            vm.onSaved()
                        }
                    }
                    LaunchedEffect(state.file) { state.file?.let { save.launch(it.fileName) } }
                    ExportScreen(
                        state = state,
                        actions = ExportActions(
                            onFormatChange = vm::onFormatChange,
                            onAcknowledgedChange = vm::onAcknowledgedChange,
                            onFilePasswordChange = vm::onFilePasswordChange,
                            onMasterPasswordChange = vm::onMasterPasswordChange,
                            onExportWithPassword = vm::exportWithPassword,
                            onExportWithShortcut = vm::exportWithShortcut,
                            onBack = { nav.popBackStack() },
                        ),
                    )
                }
                composable(Routes.SETTINGS) {
                    val state by settingsVm.state.collectAsStateWithLifecycle()
                    LaunchedEffect(Unit) { settingsVm.load() }
                    SettingsScreen(
                        state = state,
                        actions = SettingsActions(
                            onDismissError = settingsVm::clearError,
                            onConnect = { nav.navigate(Routes.CONNECT) },
                            onAccount = { nav.navigateTab(Routes.ACCOUNT) },
                            onImport = { nav.navigate(Routes.IMPORT) },
                            onExport = { nav.navigate(Routes.EXPORT) },
                            onFolders = { nav.navigate(Routes.FOLDERS) },
                            onChangePassword = { nav.navigate(Routes.CHANGE_PASSWORD) },
                            onShortcutChange = settingsVm::requestShortcut,
                            onConfirmShortcut = settingsVm::confirmShortcut,
                            onCancelShortcut = settingsVm::cancelShortcut,
                            onAutoLockChange = settingsVm::setAutoLock,
                            onClipboardClearChange = settingsVm::setClipboardClear,
                            onThemeChange = settingsVm::setTheme,
                            onLanguageChange = settingsVm::setLanguage,
                            onAnalyticsChange = settingsVm::setAnalytics,
                            onCrashReportsChange = settingsVm::setCrashReports,
                            onPolicy = { nav.navigate(Routes.POLICY) },
                            onAbout = { nav.navigate(Routes.ABOUT) },
                            onBack = { nav.popBackStack() },
                        ),
                    )
                }
                composable(Routes.CHANGE_PASSWORD) {
                    val state by settingsVm.state.collectAsStateWithLifecycle()
                    LaunchedEffect(Unit) { settingsVm.resetChangePassword() }
                    LaunchedEffect(state.changePassword.done) { if (state.changePassword.done) nav.popBackStack() }
                    ChangePasswordScreen(
                        state = state.changePassword,
                        busy = state.busy,
                        errorCode = state.errorCode,
                        actions = ChangePasswordActions(
                            onCurrentChange = settingsVm::onCurrentPasswordChange,
                            onNewChange = settingsVm::onNewPasswordChange,
                            onConfirmationChange = settingsVm::onConfirmPasswordChange,
                            onSubmit = settingsVm::changePassword,
                            onBack = { nav.popBackStack() },
                        ),
                    )
                }
                composable(Routes.POLICY) {
                    val state by settingsVm.state.collectAsStateWithLifecycle()
                    PolicyScreen(state = state, onBack = { nav.popBackStack() })
                }
                composable(Routes.ABOUT) {
                    val state by settingsVm.state.collectAsStateWithLifecycle()
                    AboutScreen(
                        state = state,
                        scenarios = appVm.scenarios,
                        onScenario = {
                            appVm.applyScenario(it)
                            nav.navigate(Routes.CODES) { popUpTo(Routes.CODES) { inclusive = true } }
                        },
                        onBack = { nav.popBackStack() },
                    )
                }
            }
        }
        if (linked && tab != null) {
            MainBottomBar(
                selected = tab,
                onSelect = { selected ->
                    nav.navigateTab(
                        when (selected) {
                            MainTab.CODES -> Routes.CODES
                            MainTab.PHONES -> Routes.PHONES
                            MainTab.ACCOUNT -> Routes.ACCOUNT
                        },
                    )
                },
            )
        }
    }

    if (addSheetOpen) {
        SheshBottomSheet(onDismissRequest = { addSheetOpen = false }) {
            AddCodeSheet(
                actions = AddCodeActions(
                    onScan = {
                        addSheetOpen = false
                        nav.navigate(Routes.SCAN)
                    },
                    onPickImage = {
                        addSheetOpen = false
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onPasteLink = {
                        addSheetOpen = false
                        pasteLink = ""
                    },
                    onTypeIn = {
                        addSheetOpen = false
                        nav.navigate(Routes.edit())
                    },
                    onImport = {
                        addSheetOpen = false
                        nav.navigate(Routes.IMPORT)
                    },
                    onDismiss = { addSheetOpen = false },
                ),
            )
        }
    }

    pasteLink?.let { link ->
        SheshBottomSheet(onDismissRequest = { pasteLink = null }) {
            PasteLinkSheet(
                link = link,
                errorCode = pasteError,
                actions = PasteLinkActions(
                    onLinkChange = {
                        pasteLink = it
                        pasteError = null
                    },
                    onPasteFromClipboard = { readClipboard(context)?.let { pasteLink = it } },
                    onContinue = {
                        if (net.shesh.android.core.OtpAuth.looksLikeLink(link)) {
                            pasteLink = null
                            nav.navigate(Routes.edit(link = link))
                        } else {
                            pasteError = PlatformKeys.INVALID_LINK_ERROR
                        }
                    },
                    onDismiss = { pasteLink = null },
                ),
            )
        }
    }
}

private fun NavHostController.navigateTab(route: String) = navigate(route) {
    popUpTo(Routes.CODES) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

private fun copySensitive(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    val clip = ClipData.newPlainText(null, text)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
    }
    clipboard.setPrimaryClip(clip)
}

private fun readClipboard(context: Context): String? =
    context.getSystemService(ClipboardManager::class.java)?.primaryClip?.takeIf { it.itemCount > 0 }
        ?.getItemAt(0)?.coerceToText(context)?.toString()

private fun readBytes(context: Context, uri: Uri): ByteArray? =
    runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()

private fun writeBytes(context: Context, uri: Uri, bytes: ByteArray): Boolean =
    runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } != null }.getOrDefault(false)

private fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts(PlatformKeys.PACKAGE_SCHEME, context.packageName, null)),
    )
}

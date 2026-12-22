package net.shesh.android.ui.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.shesh.android.AppContainer
import net.shesh.android.account.LinkState
import net.shesh.android.core.AnalyticsEvent
import net.shesh.android.core.AnalyticsScreen
import net.shesh.android.core.AppWall
import net.shesh.android.core.BulkAction
import net.shesh.android.core.CoreException
import net.shesh.android.core.OtpAuth
import net.shesh.android.core.QrScan
import net.shesh.android.core.VaultState
import net.shesh.android.navigation.PlatformKeys
import net.shesh.android.navigation.Routes
import net.shesh.android.navigation.deleteAccountUrl
import net.shesh.android.navigation.openAccountToDisconnect
import net.shesh.android.settings.ThemeChoice
import net.shesh.android.ui.account.AccountActions
import net.shesh.android.ui.account.AccountScreen
import net.shesh.android.ui.account.AccountViewModel
import net.shesh.android.ui.account.DisconnectPreviewDialog
import net.shesh.android.ui.account.DisconnectResultDialog
import net.shesh.android.ui.codes.AddCodeActions
import net.shesh.android.ui.codes.AddCodeSheet
import net.shesh.android.ui.codes.CardAction
import net.shesh.android.ui.codes.CodesActions
import net.shesh.android.ui.codes.CodesScreen
import net.shesh.android.ui.codes.CodesViewModel
import net.shesh.android.ui.components.InfoDialog
import net.shesh.android.ui.components.LocalScreenCaptureAllowed
import net.shesh.android.ui.edit.CodeEditActions
import net.shesh.android.ui.edit.CodeEditScreen
import net.shesh.android.ui.edit.CodeEditViewModel
import net.shesh.android.ui.edit.PasteLinkActions
import net.shesh.android.ui.edit.PasteLinkSheet
import net.shesh.android.ui.edit.QrCameraPreview
import net.shesh.android.ui.edit.ScanActions
import net.shesh.android.ui.edit.ScanScreen
import net.shesh.android.ui.edit.ScanState
import net.shesh.android.ui.folders.FoldersActions
import net.shesh.android.ui.folders.FoldersScreen
import net.shesh.android.ui.folders.FoldersViewModel
import net.shesh.android.ui.icons.SheshIcons
import net.shesh.android.ui.phones.PhonesActions
import net.shesh.android.ui.phones.PhonesScreen
import net.shesh.android.ui.phones.PhonesViewModel
import net.shesh.android.ui.settings.AboutScreen
import net.shesh.android.ui.settings.ChangePasswordActions
import net.shesh.android.ui.settings.ChangePasswordScreen
import net.shesh.android.ui.settings.ChangePasswordViewModel
import net.shesh.android.ui.settings.LicencesScreen
import net.shesh.android.ui.settings.PolicyScreen
import net.shesh.android.ui.settings.SettingsActions
import net.shesh.android.ui.settings.SettingsScreen
import net.shesh.android.ui.settings.SettingsTopic
import net.shesh.android.ui.settings.SettingsTopicScreen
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
import net.shesh.android.ui.transfer.ContentDocuments
import net.shesh.android.ui.transfer.ExportActions
import net.shesh.android.ui.transfer.ExportScreen
import net.shesh.android.ui.transfer.ExportViewModel
import net.shesh.android.ui.transfer.ExportWriter
import net.shesh.android.ui.transfer.FileGate
import net.shesh.android.ui.transfer.ImportActions
import net.shesh.android.ui.transfer.ImportScreen
import net.shesh.android.ui.transfer.ImportStep
import net.shesh.android.ui.transfer.ImportViewModel
import net.shesh.android.ui.transfer.SaveDocument

@Composable
fun AppRoot(container: AppContainer) {
    val appVm = viewModel {
        AppViewModel(container.core, container.crashReports, container.preferences, container.language)
    }
    val settingsVm = viewModel {
        SettingsViewModel(container.core, container.preferences, container.language, container.appVersion) {
            container.autoLock.reload()
        }
    }
    val startVm = viewModel { StartViewModel(container.core) }
    val wallAccountVm = viewModel { AccountViewModel(container.core, container.accountSync) }
    val app by appVm.state.collectAsStateWithLifecycle()
    val wallAccount by wallAccountVm.state.collectAsStateWithLifecycle()
    val settings by settingsVm.state.collectAsStateWithLifecycle()
    val showWelcome by startVm.showWelcome.collectAsStateWithLifecycle()
    val screenCaptureAllowed by container.preferences.allowScreenCapture.collectAsStateWithLifecycle()
    val authenticate = rememberAuthenticate()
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

    CompositionLocalProvider(LocalScreenCaptureAllowed provides screenCaptureAllowed) {
        SheshTheme(dark = dark) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(SheshTheme.colors.bgPrimary)
                    .windowInsetsPadding(WindowInsets.statusBars),
            ) {
                when {
                    app.vaultState == VaultState.NO_VAULT -> {
                        ShownScreen(container, AnalyticsScreen.CREATE)
                        val state by startVm.create.collectAsStateWithLifecycle()
                        CreateVaultScreen(
                            state = state,
                            actions = CreateVaultActions(startVm::onPasswordChange, startVm::onConfirmationChange, startVm::createVault),
                            appearance = appearance,
                        )
                    }
                    app.vaultState == VaultState.LOCKED -> {
                        ShownScreen(container, AnalyticsScreen.UNLOCK)
                        val state by startVm.unlock.collectAsStateWithLifecycle()
                        LaunchedEffect(Unit) { startVm.onUnlockScreenShown(authenticate) }
                        UnlockScreen(
                            state = state,
                            actions = UnlockActions(
                                onPasswordChange = startVm::onUnlockPasswordChange,
                                onSubmit = startVm::unlockWithPassword,
                                onOpenShortcut = { startVm.unlockWithShortcut(authenticate) },
                            ),
                            appearance = appearance,
                        )
                    }
                    app.wall == AppWall.UPDATE_REQUIRED -> UpdateRequiredWall(
                        onClose = { activity?.finish() },
                        onDisconnect = if (app.linked) ({ wallAccountVm.requestDisconnect() }) else null,
                        disconnecting = wallAccount.busy,
                    )
                    else -> {
                        CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
                            MainContent(container, appVm, settingsVm, startVm, showWelcome, app.linked, authenticate)
                        }
                    }
                }
            }
            if (app.vaultState == VaultState.UNLOCKED) {
                wallAccount.disconnectPreview?.let { preview ->
                    DisconnectPreviewDialog(
                        preview = preview,
                        changed = wallAccount.disconnectChanged,
                        onConfirm = wallAccountVm::confirmDisconnect,
                        onCancel = wallAccountVm::cancelDisconnect,
                    )
                }
                wallAccount.disconnected?.let { result ->
                    DisconnectResultDialog(result = result, onDismiss = wallAccountVm::clearDisconnectResult)
                }
                wallAccount.errorCode?.let { code ->
                    InfoDialog(text = stringResource(ErrorText.of(code)), onDismiss = wallAccountVm::clearError)
                }
            }
            if (app.wall == AppWall.UNLINKED_BY_SERVER && app.vaultState == VaultState.UNLOCKED) {
                UnlinkedByServerDialog(unlinked = app.unlinked, onDismiss = appVm::dismissWall)
            }
            if (app.askCrashConsent) {
                CrashConsentDialog(onSend = { appVm.answerCrashConsent(true) }, onDontSend = { appVm.answerCrashConsent(false) })
            }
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
    authenticate: Authenticate,
) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = container.clipboard
    val handoff = container.handoff
    var addSheetOpen by rememberSaveable { mutableStateOf(false) }
    var disconnectThenConnect by rememberSaveable { mutableStateOf(false) }
    var pasteLink by remember { mutableStateOf<String?>(null) }
    var pasteError by remember { mutableStateOf<String?>(null) }
    var addError by remember { mutableStateOf<String?>(null) }
    var connectAfterWelcome by rememberSaveable { mutableStateOf(false) }
    val imageScan = remember { mutableStateOf<Job?>(null) }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val origin = nav.currentBackStackEntry
        imageScan.value?.cancel()
        imageScan.value = scope.launch {
            try {
                val file = withContext(Dispatchers.IO) { FileGate.read(context.contentResolver, uri) }
                val scan = container.core.scanQr(file.bytes, file.name)
                if (nav.currentBackStackEntry == origin) openScan(nav, handoff, scan)
            } catch (e: CoreException) {
                if (nav.currentBackStackEntry == origin) addError = e.code
            }
        }
    }

    if (showWelcome) {
        ShownScreen(container, AnalyticsScreen.FIRSTRUN)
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
    ShownScreen(container, analyticsScreenOf(route))
    val linkState by container.accountSync.linkState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val openInBrowser: (String) -> Unit = { url -> runCatching { uriHandler.openUri(url) } }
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
            LaunchedEffect(linkState, route) {
                val shown = linkState is LinkState.Waiting || linkState is LinkState.Ended
                if (shown && route != null && route != Routes.CONNECT) nav.navigate(Routes.CONNECT)
            }
            NavHost(navController = nav, startDestination = Routes.CODES) {
                composable(Routes.CODES) {
                    val vm = viewModel { CodesViewModel(container.core, container.accountSync, container.preferences) }
                    val state by vm.state.collectAsStateWithLifecycle()
                    CodesScreen(
                        state = state,
                        actions = CodesActions(
                            onCopy = { row ->
                                row.value?.let { clipboard.copy(it.current) }
                                vm.onCopied(row.code.id)
                            },
                            onCardAction = { row, action ->
                                when (action) {
                                    CardAction.COPY -> {
                                        row.value?.let { clipboard.copy(it.current) }
                                        vm.onCopied(row.code.id)
                                    }
                                    CardAction.SELECT -> vm.startSelecting(row.code.id)
                                    CardAction.EDIT, CardAction.ASSIGN_PHONES -> nav.navigate(Routes.edit(row.code.id))
                                    CardAction.DELETE -> vm.requestBulk(BulkAction.DELETE, ids = listOf(row.code.id))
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
                            onAdd = {
                                addSheetOpen = true
                                container.core.track(AnalyticsEvent.ADD_CHOOSER_OPENED)
                            },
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
                    val vm = viewModel { AccountViewModel(container.core, container.accountSync) }
                    val state by vm.state.collectAsStateWithLifecycle()
                    LaunchedEffect(Unit) { vm.load() }
                    LaunchedEffect(disconnectThenConnect) {
                        if (disconnectThenConnect) {
                            disconnectThenConnect = false
                            vm.requestDisconnect(thenConnect = true)
                        }
                    }
                    AccountScreen(
                        state = state,
                        actions = AccountActions(
                            onSyncNow = vm::syncNow,
                            onRevoke = vm::requestRevoke,
                            onConfirmRevoke = vm::confirmRevoke,
                            onCancelRevoke = vm::cancelRevoke,
                            onDisconnect = { vm.requestDisconnect() },
                            onConfirmDisconnect = vm::confirmDisconnect,
                            onCancelDisconnect = vm::cancelDisconnect,
                            onDismissDisconnectResult = {
                                val connect = state.connectAfterDisconnect
                                vm.clearDisconnectResult()
                                nav.navigate(Routes.CODES) { popUpTo(Routes.CODES) { inclusive = true } }
                                if (connect) nav.navigate(Routes.CONNECT)
                            },
                            onPolicy = { nav.navigate(Routes.POLICY) },
                            onReconnect = { nav.navigate(Routes.CONNECT) },
                            onRetry = vm::load,
                            onDismissError = vm::clearError,
                            onDeleteAccount = { openInBrowser(deleteAccountUrl(container.core.link.value?.serverUrl)) },
                        ),
                    )
                }
                composable(Routes.CONNECT) {
                    val vm = viewModel { ConnectViewModel(container.accountSync, container.core.link.value?.serverUrl) }
                    val state by vm.state.collectAsStateWithLifecycle()
                    ConnectScreen(
                        state = state,
                        actions = ConnectActions(
                            onServerUrlChange = vm::onServerUrlChange,
                            onToggleAdvanced = vm::toggleAdvanced,
                            onStart = { vm.start(openInBrowser) },
                            onOpenBrowser = openInBrowser,
                            onCancel = vm::cancel,
                            onRetry = vm::reset,
                            onDone = {
                                vm.reset()
                                if (state.step == ConnectStep.APPROVED) {
                                    nav.navigate(Routes.CODES) { popUpTo(Routes.CODES) { inclusive = true } }
                                } else {
                                    nav.popBackStack()
                                }
                            },
                            onBack = {
                                vm.reset()
                                nav.popBackStack()
                            },
                            onDisconnectAndConnect = {
                                vm.reset()
                                disconnectThenConnect = true
                                nav.openAccountToDisconnect()
                            },
                        ),
                    )
                }
                composable(
                    route = Routes.EDIT_PATTERN,
                    arguments = listOf(navArgument(Routes.ARG_CODE_ID) { type = NavType.StringType; defaultValue = "" }),
                ) { entry ->
                    val codeId = entry.arguments?.getString(Routes.ARG_CODE_ID).orEmpty().ifEmpty { null }
                    val vm = viewModel {
                        CodeEditViewModel(container.core, container.accountSync).apply {
                            load(codeId)
                            if (codeId == null) {
                                when (val item = handoff.take()) {
                                    is CodeHandoff.Item.Link -> fillFromLink(item.text)
                                    is CodeHandoff.Item.Fields -> fillFromScan(item.link)
                                    else -> Unit
                                }
                            }
                        }
                    }
                    val state by vm.state.collectAsStateWithLifecycle()
                    LaunchedEffect(state.saved) { if (state.saved) nav.popBackStack() }
                    CodeEditScreen(
                        state = state,
                        actions = CodeEditActions(
                            onLabelChange = vm::onLabelChange,
                            onAccountChange = vm::onAccountChange,
                            onSecretChange = vm::onSecretChange,
                            onPasteSecret = { clipboard.readText()?.let(vm::onSecretChange) },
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
                            onReauthWithShortcut = { vm.reauthWithShortcut(authenticate) },
                            onCancelReauth = vm::cancelReauth,
                            onHideSecret = vm::hideSecret,
                            onDismissError = vm::clearError,
                            onBack = { nav.popBackStack() },
                        ),
                    )
                }
                composable(Routes.SCAN) { entry ->
                    val scanScope = rememberCoroutineScope()
                    var scanState by remember { mutableStateOf(if (cameraAllowed(context)) ScanState.SCANNING else ScanState.NEEDS_PERMISSION) }
                    val askCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                        scanState = if (granted) ScanState.SCANNING else ScanState.DENIED
                    }
                    LifecycleResumeEffect(Unit) {
                        if (scanState != ScanState.SCANNING && cameraAllowed(context)) scanState = ScanState.SCANNING
                        onPauseOrDispose { }
                    }
                    ScanScreen(
                        state = scanState,
                        actions = ScanActions(
                            onRequestPermission = { askCamera.launch(Manifest.permission.CAMERA) },
                            onOpenSettings = { openAppSettings(context) },
                            onPickImage = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            onTypeIn = { nav.navigate(Routes.edit()) { popUpTo(Routes.SCAN) { inclusive = true } } },
                            onBack = { nav.popBackStack() },
                        ),
                        camera = { modifier ->
                            QrCameraPreview(
                                onFrame = { image, name ->
                                    try {
                                        val scan = container.core.scanQr(image, name)
                                        scanScope.launch {
                                            if (nav.currentBackStackEntry == entry) openScan(nav, handoff, scan) { popUpTo(Routes.SCAN) { inclusive = true } }
                                        }
                                        true
                                    } catch (e: CoreException) {
                                        val decoded = e.code != PlatformKeys.QR_DECODE_FAILED
                                        if (decoded) {
                                            scanScope.launch {
                                                if (nav.currentBackStackEntry == entry) {
                                                    nav.popBackStack()
                                                    addError = e.code
                                                }
                                            }
                                        }
                                        decoded
                                    }
                                },
                                onUnavailable = { scanState = ScanState.UNAVAILABLE },
                                modifier = modifier,
                            )
                        },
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
                    val vm = viewModel {
                        ImportViewModel(container.core).apply {
                            (handoff.take() as? CodeHandoff.Item.Several)?.let { useScan(it.preview) }
                        }
                    }
                    val state by vm.state.collectAsStateWithLifecycle()
                    val readPicked: (Uri?) -> Unit = { uri ->
                        if (uri != null) {
                            scope.launch {
                                try {
                                    val file = withContext(Dispatchers.IO) { FileGate.read(context.contentResolver, uri) }
                                    vm.useFile(file.bytes, file.name)
                                } catch (e: CoreException) {
                                    vm.failWith(e.code)
                                }
                            }
                        }
                    }
                    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument(), readPicked)
                    val openImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia(), readPicked)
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
                            onBack = { if (state.step == ImportStep.SOURCE) nav.popBackStack() else vm.back() },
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
                    val writer = remember { ExportWriter(container.core, ContentDocuments(context.contentResolver)) }
                    val save = rememberLauncherForActivityResult(SaveDocument()) { uri ->
                        val file = vm.takePending()
                        if (uri != null && file != null) {
                            vm.onWriting()
                            container.scope.launch { vm.onWritten(writer.save(file, uri)) }
                        }
                    }
                    LaunchedEffect(state.file) { vm.startSaving()?.let(save::launch) }
                    ExportScreen(
                        state = state,
                        actions = ExportActions(
                            onFormatChange = vm::onFormatChange,
                            onAcknowledgedChange = vm::onAcknowledgedChange,
                            onFilePasswordChange = vm::onFilePasswordChange,
                            onMasterPasswordChange = vm::onMasterPasswordChange,
                            onExportWithPassword = vm::exportWithPassword,
                            onExportWithShortcut = { vm.exportWithShortcut(authenticate) },
                            onDismissSaved = vm::clearSaved,
                            onBack = { if (!state.busy) nav.popBackStack() },
                        ),
                    )
                }
                settingsPages(nav, settingsVm, container)
                composable(Routes.CHANGE_PASSWORD) {
                    val vm = viewModel { ChangePasswordViewModel(container.core) }
                    val state by vm.state.collectAsStateWithLifecycle()
                    LaunchedEffect(state.done) { if (state.done) nav.popBackStack() }
                    ChangePasswordScreen(
                        state = state,
                        busy = state.busy,
                        errorCode = state.errorCode,
                        actions = ChangePasswordActions(
                            onCurrentChange = vm::onCurrentChange,
                            onNewChange = vm::onNewChange,
                            onConfirmationChange = vm::onConfirmationChange,
                            onSubmit = vm::submit,
                            onBack = { nav.popBackStack() },
                        ),
                    )
                }
                composable(Routes.POLICY) {
                    val state by settingsVm.state.collectAsStateWithLifecycle()
                    val openedFromAccount = remember { nav.previousBackStackEntry?.destination?.route == Routes.ACCOUNT }
                    PolicyScreen(state = state, openedFromAccount = openedFromAccount, onBack = { nav.popBackStack() })
                }
                composable(Routes.ABOUT) {
                    val state by settingsVm.state.collectAsStateWithLifecycle()
                    AboutScreen(state = state, onLicences = { nav.navigate(Routes.LICENCES) }, onBack = { nav.popBackStack() })
                }
                composable(Routes.LICENCES) {
                    val text by produceState<String?>(null) {
                        value = withContext(Dispatchers.IO) {
                            context.assets.open(NOTICES_ASSET).bufferedReader().use { it.readText() }
                        }
                    }
                    LicencesScreen(text = text, onBack = { nav.popBackStack() })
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

    pasteLink?.let { link ->
        PasteLinkSheet(
            link = link,
            errorCode = pasteError,
            actions = PasteLinkActions(
                onLinkChange = {
                    pasteLink = it
                    pasteError = null
                },
                onPasteFromClipboard = { clipboard.readText()?.let { pasteLink = it } },
                onContinue = {
                    if (OtpAuth.looksLikeLink(link)) {
                        pasteLink = null
                        handoff.put(CodeHandoff.Item.Link(link))
                        nav.navigate(Routes.edit())
                    } else {
                        pasteError = PlatformKeys.INVALID_LINK_ERROR
                    }
                },
                onDismiss = { pasteLink = null },
            ),
        )
    }

    addError?.let { code ->
        InfoDialog(text = stringResource(ErrorText.of(code)), onDismiss = { addError = null }, icon = SheshIcons.AlertTriangle)
    }
}

@Composable
private fun ShownScreen(container: AppContainer, screen: AnalyticsScreen) {
    LaunchedEffect(screen) { container.core.showScreen(screen) }
}

internal fun analyticsScreenOf(route: String?): AnalyticsScreen = when (route) {
    Routes.PHONES -> AnalyticsScreen.PHONES
    Routes.ACCOUNT -> AnalyticsScreen.ACCOUNT
    Routes.CONNECT -> AnalyticsScreen.CONNECT
    Routes.EDIT_PATTERN, Routes.SCAN -> AnalyticsScreen.EDIT
    Routes.IMPORT, Routes.EXPORT, Routes.SETTINGS, Routes.SETTINGS_TOPIC_PATTERN, Routes.CHANGE_PASSWORD, Routes.POLICY, Routes.ABOUT, Routes.LICENCES -> AnalyticsScreen.SETTINGS
    else -> AnalyticsScreen.MAIN
}

internal fun NavGraphBuilder.settingsPages(nav: NavHostController, settingsVm: SettingsViewModel, container: AppContainer) {
    val actions = SettingsActions(
        onDismissError = settingsVm::clearError,
        onConnect = { nav.navigate(Routes.CONNECT) },
        onAccount = { nav.navigateTab(Routes.ACCOUNT) },
        onTopic = { nav.navigate(Routes.settingsTopic(it.name)) },
        onImport = { nav.navigate(Routes.IMPORT) },
        onExport = { nav.navigate(Routes.EXPORT) },
        onFolders = { nav.navigate(Routes.FOLDERS) },
        onChangePassword = { nav.navigate(Routes.CHANGE_PASSWORD) },
        onShortcutChange = settingsVm::requestShortcut,
        onConfirmShortcut = settingsVm::confirmShortcut,
        onCancelShortcut = settingsVm::cancelShortcut,
        onAutoLockChange = settingsVm::setAutoLock,
        onClipboardClearChange = settingsVm::setClipboardClear,
        onScreenCaptureChange = settingsVm::requestScreenCapture,
        onConfirmScreenCapture = settingsVm::confirmScreenCapture,
        onCancelScreenCapture = settingsVm::cancelScreenCapture,
        onThemeChange = settingsVm::setTheme,
        onLanguageChange = settingsVm::setLanguage,
        onAnalyticsChange = settingsVm::setAnalytics,
        onCrashReportsChange = settingsVm::setCrashReports,
        onPolicy = { nav.navigate(Routes.POLICY) },
        onAbout = { nav.navigate(Routes.ABOUT) },
        onDeleteAppData = container::deleteAppData,
        onBack = { nav.popBackStack() },
    )
    composable(Routes.SETTINGS) {
        val state by settingsVm.state.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { settingsVm.load() }
        SettingsScreen(state = state, actions = actions)
    }
    composable(Routes.SETTINGS_TOPIC_PATTERN) { entry ->
        val state by settingsVm.state.collectAsStateWithLifecycle()
        val topic = SettingsTopic.valueOf(requireNotNull(entry.arguments?.getString(Routes.ARG_TOPIC)))
        SettingsTopicScreen(topic = topic, state = state, actions = actions)
    }
}

private fun openScan(
    nav: NavHostController,
    handoff: CodeHandoff,
    scan: QrScan,
    options: NavOptionsBuilder.() -> Unit = {},
) {
    when (scan) {
        is QrScan.OneCode -> {
            handoff.put(CodeHandoff.Item.Fields(scan.link))
            nav.navigate(Routes.edit(), options)
        }
        is QrScan.SeveralCodes -> {
            handoff.put(CodeHandoff.Item.Several(scan.preview))
            nav.navigate(Routes.IMPORT, options)
        }
    }
}

private fun NavHostController.navigateTab(route: String) = navigate(route) {
    popUpTo(Routes.CODES) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

private fun cameraAllowed(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

private fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts(PlatformKeys.PACKAGE_SCHEME, context.packageName, null)),
    )
}

private const val NOTICES_ASSET = "THIRD_PARTY_NOTICES.md"

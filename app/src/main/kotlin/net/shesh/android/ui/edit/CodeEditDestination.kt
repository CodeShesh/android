package net.shesh.android.ui.edit

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import net.shesh.android.AppContainer
import net.shesh.android.navigation.Routes
import net.shesh.android.ui.app.Authenticate
import net.shesh.android.ui.app.CodeHandoff

fun NavGraphBuilder.codeEditDestination(
    container: AppContainer,
    authenticate: Authenticate,
    onClose: () -> Unit,
) {
    composable(
        route = Routes.EDIT_PATTERN,
        arguments = listOf(navArgument(Routes.ARG_CODE_ID) { type = NavType.StringType; defaultValue = "" }),
    ) { entry ->
        val codeId = entry.arguments?.getString(Routes.ARG_CODE_ID).orEmpty().ifEmpty { null }
        val vm = viewModel {
            CodeEditViewModel(container.core, container.accountSync).apply {
                load(codeId)
                if (codeId == null) {
                    when (val item = container.handoff.take()) {
                        is CodeHandoff.Item.Link -> fillFromLink(item.text)
                        is CodeHandoff.Item.Fields -> fillFromScan(item.link)
                        else -> Unit
                    }
                }
            }
        }
        val state by vm.state.collectAsStateWithLifecycle()
        LaunchedEffect(state.saved) { if (state.saved) onClose() }
        CodeEditScreen(
            state = state,
            actions = CodeEditActions(
                onLabelChange = vm::onLabelChange,
                onAccountChange = vm::onAccountChange,
                onSecretChange = vm::onSecretChange,
                onPasteSecret = { container.clipboard.readText()?.let(vm::onSecretChange) },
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
                onBack = onClose,
            ),
        )
    }
}

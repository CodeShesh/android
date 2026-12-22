package net.shesh.android.ui.folders

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.Folder
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.support.unlockedFakeCore
import net.shesh.android.ui.components.bidiIsolated
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FoldersScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val core: FakeCore = unlockedFakeCore()
    private val vm = FoldersViewModel(core)

    private fun text(id: Int, vararg args: Any): String = context.getString(id, *args)

    private fun folders(): List<Folder> = core.snapshot.value?.folders.orEmpty()

    private fun show() = compose.setContent {
        val state by vm.state.collectAsState()
        SheshTheme(dark = false) {
            FoldersScreen(
                state = state,
                actions = FoldersActions(
                    onCreate = vm::startCreate,
                    onRename = vm::startRename,
                    onDelete = vm::startDelete,
                    onNameChange = vm::onNameChange,
                    onConfirm = vm::confirm,
                    onDismiss = vm::dismiss,
                    onBack = {},
                ),
            )
        }
    }

    @Test
    fun aFolderRowShowsItsCodeCountAndNamesItsRenameAndDeleteActions() {
        val folder = folders().single()
        val held = core.snapshot.value?.codes.orEmpty().count { folder.id in it.folderIds }
        show()

        compose.onNodeWithText(folder.name).assertExists()
        compose.onNodeWithText(context.resources.getQuantityString(R.plurals.folders_code_count, held, held)).assertExists()
        compose.onNodeWithContentDescription(text(R.string.folders_rename_a11y, folder.name.bidiIsolated())).assertHasClickAction()
        compose.onNodeWithContentDescription(text(R.string.folders_delete_a11y, folder.name.bidiIsolated())).assertHasClickAction()
    }

    @Test
    fun theAddRowOpensTheDialogAndTheNewFolderIsStored() {
        show()

        compose.onNode(hasText(text(R.string.folders_add)) and hasClickAction()).performClick()
        compose.onNode(hasSetTextAction()).performTextInput(NEW_FOLDER)
        compose.runOnIdle { vm.confirm() }
        compose.waitUntil { vm.state.value.dialog == FolderDialog.None }

        assertTrue(folders().any { it.name == NEW_FOLDER })
        compose.onNodeWithText(NEW_FOLDER).assertExists()
    }

    @Test
    fun deletingAFolderAsksFirstAndKeepsItsCodes() {
        val folder = folders().single()
        val codesBefore = core.snapshot.value?.codes.orEmpty().size
        show()

        compose.onNodeWithContentDescription(text(R.string.folders_delete_a11y, folder.name.bidiIsolated())).performClick()
        compose.onNodeWithText(text(R.string.folders_delete_title)).assertExists()
        assertEquals(listOf(folder), folders())
        compose.onNodeWithText(text(R.string.folders_delete)).performClick()
        compose.waitUntil { vm.state.value.dialog == FolderDialog.None }

        assertTrue(folders().isEmpty())
        assertEquals(codesBefore, core.snapshot.value?.codes.orEmpty().size)
        compose.onNodeWithText(text(R.string.folders_empty)).assertExists()
    }

    private companion object {
        const val NEW_FOLDER = "Travel"
    }
}

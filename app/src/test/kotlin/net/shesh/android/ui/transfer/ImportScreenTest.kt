package net.shesh.android.ui.transfer

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import net.shesh.android.R
import net.shesh.android.core.ImportPreview
import net.shesh.android.support.codes
import net.shesh.android.support.unlockedFakeCore
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ImportScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val core = unlockedFakeCore()

    private fun show(vm: ImportViewModel) = compose.setContent {
        val state by vm.state.collectAsState()
        SheshTheme(dark = false) {
            ImportScreen(
                state = state,
                actions = ImportActions(
                    onSource = vm::chooseSource,
                    onPickFile = {},
                    onPickImage = {},
                    onPastedChange = vm::onPastedChange,
                    onUsePasted = vm::usePasted,
                    onPasswordChange = vm::onPasswordChange,
                    onSubmitPassword = vm::submitPassword,
                    onToggleItem = vm::toggleItem,
                    onSelectAll = vm::selectAll,
                    onSkipDuplicatesChange = vm::onSkipDuplicatesChange,
                    onImport = vm::import,
                    onBack = vm::back,
                    onDone = vm::reset,
                ),
                parentLabel = context.getString(R.string.settings_section_data),
            )
        }
    }

    @Test
    fun severalScannedCodesArePreviewedAndImported() {
        val before = core.codes().size
        val preview = runBlocking { core.importPreview(ByteArray(1), SCANNED_NAME, null) }
        val vm = ImportViewModel(core).apply { useScan(preview) }
        show(vm)

        compose.onAllNodesWithText(preview.items.first().label, substring = true).onFirst().assertExists()
        val count = preview.items.size
        compose.onNodeWithText(context.resources.getQuantityString(R.plurals.import_confirm, count, count)).performClick()
        compose.waitUntil { vm.state.value.step == ImportStep.DONE }

        compose.onNodeWithText(context.getString(R.string.import_done)).assertExists()
        assertEquals(before + checkNotNull(vm.state.value.result).imported, core.codes().size)
    }

    @Test
    fun aPreviewOfOnlySkippedEntriesExplainsAndOffersNoImport() {
        val vm = ImportViewModel(core).apply { useScan(ImportPreview(emptyList(), SKIPPED, needsPassword = false)) }
        show(vm)

        compose.onNodeWithText(context.resources.getQuantityString(R.plurals.import_skipped_unsupported, SKIPPED, SKIPPED)).assertExists()
        compose.onNodeWithText(context.getString(R.string.import_skip_duplicates)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.import_select_none)).assertDoesNotExist()
    }

    @Test
    fun backFromAScannedPreviewReturnsToTheSourceChoice() {
        val preview = runBlocking { core.importPreview(ByteArray(1), SCANNED_NAME, null) }
        val vm = ImportViewModel(core).apply { useScan(preview) }
        show(vm)

        compose.runOnIdle { vm.back() }

        assertEquals(ImportStep.SOURCE, vm.state.value.step)
        compose.onNodeWithText(context.getString(R.string.import_source_title), substring = true, ignoreCase = true).assertExists()
    }

    @Test
    fun theBackLabelNamesWhereBackLeadsAtEachStep() {
        val parent = context.getString(R.string.settings_section_data)
        val preview = runBlocking { core.importPreview(ByteArray(1), SCANNED_NAME, null) }
        val vm = ImportViewModel(core)
        show(vm)

        compose.onNodeWithText(parent).assertExists()

        compose.runOnIdle { vm.useScan(preview) }
        compose.onNodeWithText(parent).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.common_back)).assertExists()

        val count = preview.items.size
        compose.onNodeWithText(context.resources.getQuantityString(R.plurals.import_confirm, count, count)).performClick()
        compose.waitUntil { vm.state.value.step == ImportStep.DONE }

        compose.onNodeWithText(parent).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.common_back)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.nav_codes)).assertExists()
    }

    private companion object {
        const val SCANNED_NAME = "frame.jpg"
        const val SKIPPED = 2
    }
}

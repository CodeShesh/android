package net.shesh.android.ui.transfer

import kotlinx.coroutines.runBlocking
import net.shesh.android.core.ExportFormat
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.MASTER_PASSWORD
import net.shesh.android.support.randomPassword
import net.shesh.android.support.MainDispatcherRule
import net.shesh.android.support.unlockedFakeCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ExportViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private fun exportOver(core: FakeCore): ExportViewModel = main.track(ExportViewModel(core)).also { main.settle() }

    private fun ExportViewModel.exportJson(password: String) {
        onFormatChange(ExportFormat.JSON)
        onAcknowledgedChange(true)
        onMasterPasswordChange(password)
        exportWithPassword()
        main.settle()
    }

    @Test
    fun theFileIsHandedToTheSaveDialogOnceAndKeptUntilItReturns() {
        val export = exportOver(unlockedFakeCore())
        export.exportJson(MASTER_PASSWORD)
        val file = export.startSaving()
        assertTrue(file != null)
        assertNull(export.state.value.file)
        assertNull(export.startSaving())
        assertEquals(file, export.takePending())
        assertNull(export.takePending())
    }

    @Test
    fun theWriteOutcomeIsShown() {
        val export = exportOver(unlockedFakeCore())
        export.onWritten(ExportOutcome.SAVED)
        assertTrue(export.state.value.saved)
        export.onWritten(ExportOutcome.FAILED)
        assertEquals(ExportViewModel.PARTIAL_FILE_LEFT_ERROR, export.state.value.errorCode)
        assertFalse(export.state.value.saved)
    }

    @Test
    fun theScreenStaysBusyWhileTheFileIsWritten() {
        val export = exportOver(unlockedFakeCore())
        export.onWriting()
        assertTrue(export.state.value.busy)
        export.onWritten(ExportOutcome.FAILED)
        assertFalse(export.state.value.busy)
        export.onWriting()
        export.onWritten(ExportOutcome.SAVED)
        assertFalse(export.state.value.busy)
    }

    @Test
    fun lockingForgetsAFileWaitingForTheSaveDialog() {
        val core = unlockedFakeCore()
        val export = exportOver(core)
        export.exportJson(MASTER_PASSWORD)
        export.startSaving()
        runBlocking { core.lock() }
        main.settle()
        assertNull(export.takePending())
    }

    @Test
    fun aRemoteUnlinkForgetsAFileWaitingForTheSaveDialog() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val export = exportOver(core)
        export.exportJson(MASTER_PASSWORD)
        assertTrue(export.startSaving() != null)
        core.applyScenario(FakeScenario.UNLINKED_BY_SERVER)
        main.settle()
        assertNull(export.takePending())
    }

    @Test
    fun aCodesLockForgetsAFileWaitingForTheSaveDialog() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val export = exportOver(core)
        export.exportJson(MASTER_PASSWORD)
        assertTrue(export.startSaving() != null)
        core.applyScenario(FakeScenario.GRACE_EXPIRED)
        main.settle()
        assertNull(export.takePending())
    }

    @Test
    fun exportForbiddenByTheOrganizationCannotStart() {
        val export = exportOver(unlockedFakeCore(FakeScenario.ORGANIZATION_EXPORT_FORBIDDEN))
        export.onFormatChange(ExportFormat.JSON)
        export.onAcknowledgedChange(true)
        main.settle()
        assertTrue(export.state.value.forbidden)
        assertFalse(export.state.value.canExport)
    }

    @Test
    fun exportForbiddenByTheOrganizationIsRefusedByTheCore() {
        val export = exportOver(unlockedFakeCore(FakeScenario.ORGANIZATION_EXPORT_FORBIDDEN))
        export.exportJson(MASTER_PASSWORD)
        assertEquals(EXPORT_FORBIDDEN, export.state.value.errorCode)
        assertNull(export.state.value.file)
    }

    @Test
    fun exportIsRefusedOnceAnUpdateIsRequired() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val export = exportOver(core)
        core.requireUpdate()
        export.exportJson(MASTER_PASSWORD)
        assertEquals(UPDATE_REQUIRED, export.state.value.errorCode)
        assertNull(export.state.value.file)
    }

    @Test
    fun failClosedPolicyForbidsExport() {
        val export = exportOver(unlockedFakeCore(FakeScenario.FAIL_CLOSED))
        assertTrue(export.state.value.forbidden)
    }

    @Test
    fun codesLockedByPolicyBlockExport() {
        val export = exportOver(unlockedFakeCore(FakeScenario.GRACE_EXPIRED))
        export.onAcknowledgedChange(true)
        export.onFormatChange(ExportFormat.JSON)
        main.settle()
        assertTrue(export.state.value.locked)
        assertFalse(export.state.value.canExport)
    }

    @Test
    fun personalVaultExportsWithTheRightPassword() {
        val export = exportOver(unlockedFakeCore())
        assertFalse(export.state.value.forbidden)
        export.exportJson(MASTER_PASSWORD)
        val file = requireNotNull(export.state.value.file)
        assertTrue(file.fileName.endsWith(JSON_EXTENSION))
        assertEquals("", export.state.value.masterPassword)
    }

    @Test
    fun wrongMasterPasswordProducesNoFile() {
        val export = exportOver(unlockedFakeCore())
        export.exportJson(MASTER_PASSWORD + WRONG_SUFFIX)
        assertEquals(WRONG_PASSWORD, export.state.value.errorCode)
        assertNull(export.state.value.file)
    }

    @Test
    fun encryptedExportNeedsAFilePasswordOfEightCharacters() {
        val export = exportOver(unlockedFakeCore())
        export.onAcknowledgedChange(true)
        export.onFilePasswordChange(SHORT_FILE_PASSWORD)
        main.settle()
        assertTrue(export.state.value.needsFilePassword)
        assertFalse(export.state.value.canExport)
        export.onFilePasswordChange(FILE_PASSWORD)
        main.settle()
        assertTrue(export.state.value.canExport)
    }

    @Test
    fun exportNeedsTheRiskAcknowledged() {
        val export = exportOver(unlockedFakeCore())
        export.onFormatChange(ExportFormat.CSV)
        main.settle()
        assertFalse(export.state.value.canExport)
        export.onAcknowledgedChange(true)
        main.settle()
        assertTrue(export.state.value.canExport)
    }

    private companion object {
        const val EXPORT_FORBIDDEN = "export_forbidden_by_org"
        const val UPDATE_REQUIRED = "app_update_required"
        const val WRONG_PASSWORD = "wrong_password"
        const val WRONG_SUFFIX = "x"
        const val JSON_EXTENSION = ".json"
        val SHORT_FILE_PASSWORD = randomPassword(7)
        val FILE_PASSWORD = randomPassword(8)
    }
}

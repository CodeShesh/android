package net.shesh.android.ui.transfer

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.IOException
import kotlinx.coroutines.runBlocking
import net.shesh.android.core.ExportFile
import net.shesh.android.core.ExportFormat
import net.shesh.android.core.Reauth
import net.shesh.android.support.MASTER_PASSWORD
import net.shesh.android.support.unlockedFakeCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExportWriterTest {
    private val core = unlockedFakeCore()
    private val documents = MemoryDocuments()
    private val writer = ExportWriter(core, documents)
    private val uri = Uri.parse(DOCUMENT)

    @Test
    fun aCurrentExportIsWritten() = runBlocking {
        val file = exported()
        assertEquals(ExportOutcome.SAVED, writer.save(file, uri))
        assertEquals(file.bytes.toList(), documents.written?.toList())
    }

    @Test
    fun anExportFromBeforeALockIsNotWrittenAndTheEmptyDocumentIsRemoved() = runBlocking {
        val file = exported()
        core.lock()
        assertEquals(ExportOutcome.NOT_SAVED, writer.save(file, uri))
        assertEquals(null, documents.written)
        assertTrue(documents.deleted)
    }

    @Test
    fun aFailedWriteRemovesThePartialFile() = runBlocking {
        documents.failWrite = true
        assertEquals(ExportOutcome.FAILED_REMOVED, writer.save(exported(), uri))
        assertTrue(documents.deleted)
    }

    @Test
    fun aFailedWriteThatCannotBeRemovedSaysSo() = runBlocking {
        documents.failWrite = true
        documents.refuseDelete = true
        assertEquals(ExportOutcome.FAILED_PARTIAL_LEFT, writer.save(exported(), uri))
    }

    @Test
    fun aDocumentCreatedAfterTheExportWasForgottenIsRemoved() = runBlocking {
        writer.discard(uri)
        assertTrue(documents.deleted)
    }

    @Test
    fun aCancelledSaveDialogGivesNoDocument() {
        val returned = Intent().setData(uri)
        assertNull(SaveDocument().parseResult(Activity.RESULT_CANCELED, returned))
        assertEquals(uri, SaveDocument().parseResult(Activity.RESULT_OK, returned))
    }

    private suspend fun exported(): ExportFile = core.export(ExportFormat.JSON, null, Reauth.Password(MASTER_PASSWORD))

    private class MemoryDocuments : ExportWriter.Documents {
        var failWrite = false
        var refuseDelete = false
        var written: ByteArray? = null
        var deleted = false

        override fun write(uri: Uri, bytes: ByteArray) {
            if (failWrite) throw IOException()
            written = bytes.copyOf()
        }

        override fun delete(uri: Uri): Boolean {
            deleted = true
            return !refuseDelete
        }
    }

    private companion object {
        const val DOCUMENT = "content://documents/backup"
    }
}

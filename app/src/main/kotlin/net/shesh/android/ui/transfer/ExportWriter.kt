package net.shesh.android.ui.transfer

import android.app.Activity
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.result.contract.ActivityResultContract
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.shesh.android.core.ExportFile
import net.shesh.android.core.SheshCore

class SaveDocument : ActivityResultContract<ExportFile, Uri?>() {
    override fun createIntent(context: Context, input: ExportFile): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(input.mimeType)
            .putExtra(Intent.EXTRA_TITLE, input.fileName)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? = intent?.data.takeIf { resultCode == Activity.RESULT_OK }
}

enum class ExportOutcome { SAVED, NOT_SAVED, FAILED_REMOVED, FAILED_PARTIAL_LEFT }

class ExportWriter(private val core: SheshCore, private val documents: Documents) {
    interface Documents {
        fun write(uri: Uri, bytes: ByteArray)
        fun delete(uri: Uri): Boolean
    }

    suspend fun discard(uri: Uri) {
        withContext(Dispatchers.IO) { documents.delete(uri) }
    }

    suspend fun save(file: ExportFile, uri: Uri): ExportOutcome {
        val current = core.isCurrent(file.generation)
        return withContext(Dispatchers.IO) {
            if (!current) {
                documents.delete(uri)
                return@withContext ExportOutcome.NOT_SAVED
            }
            try {
                documents.write(uri, file.bytes)
                ExportOutcome.SAVED
            } catch (_: IOException) {
                if (documents.delete(uri)) ExportOutcome.FAILED_REMOVED else ExportOutcome.FAILED_PARTIAL_LEFT
            } catch (_: SecurityException) {
                if (documents.delete(uri)) ExportOutcome.FAILED_REMOVED else ExportOutcome.FAILED_PARTIAL_LEFT
            }
        }
    }
}

class ContentDocuments(private val resolver: ContentResolver) : ExportWriter.Documents {
    override fun write(uri: Uri, bytes: ByteArray) {
        val stream = resolver.openOutputStream(uri, WRITE_TRUNCATE) ?: throw IOException()
        stream.use { it.write(bytes) }
    }

    override fun delete(uri: Uri): Boolean =
        runCatching { DocumentsContract.deleteDocument(resolver, uri) }.getOrDefault(false)

    private companion object {
        const val WRITE_TRUNCATE = "wt"
    }
}

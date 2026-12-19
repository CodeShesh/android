package net.shesh.android.ui.transfer

import android.app.Activity
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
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

enum class ExportOutcome { SAVED, NOT_SAVED, FAILED }

class ExportWriter(private val core: SheshCore, private val documents: Documents) {
    interface Documents {
        fun write(uri: Uri, bytes: ByteArray)
    }

    suspend fun save(file: ExportFile, uri: Uri): ExportOutcome {
        if (!core.isCurrent(file.generation)) return ExportOutcome.NOT_SAVED
        return withContext(Dispatchers.IO) {
            try {
                documents.write(uri, file.bytes)
                ExportOutcome.SAVED
            } catch (_: IOException) {
                ExportOutcome.FAILED
            } catch (_: SecurityException) {
                ExportOutcome.FAILED
            }
        }
    }
}

class ContentDocuments(private val resolver: ContentResolver) : ExportWriter.Documents {
    override fun write(uri: Uri, bytes: ByteArray) {
        val stream = resolver.openOutputStream(uri, WRITE_TRUNCATE) ?: throw IOException()
        stream.use { it.write(bytes) }
    }

    private companion object {
        const val WRITE_TRUNCATE = "wt"
    }
}

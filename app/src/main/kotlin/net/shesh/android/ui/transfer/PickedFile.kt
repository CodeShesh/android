package net.shesh.android.ui.transfer

import android.content.ContentResolver
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import java.io.IOException
import java.io.InputStream
import net.shesh.android.core.CoreException
import net.shesh.android.navigation.PlatformKeys
import okio.buffer
import okio.source

class PickedFile(val bytes: ByteArray, val name: String)

object FileGate {
    const val MAX_BYTES = 10 * 1024 * 1024
    const val MAX_IMAGE_SIDE = 4096
    const val TOO_LARGE_ERROR = "import_file_too_large"
    const val IMAGE_TOO_LARGE_ERROR = "image_too_large"
    const val IMAGE_DECODE_FAILED = "image_decode_failed"
    private const val IMAGE_MIME_PREFIX = "image/"
    private const val IMAGE_NAME = "image."
    private const val TEXT_NAME = "import.txt"
    private val EXTENSION_BY_MIME = mapOf(
        "image/png" to "png",
        "image/jpeg" to "jpg",
        "image/jpg" to "jpg",
        "image/webp" to "webp",
        "image/bmp" to "bmp",
        "image/x-ms-bmp" to "bmp",
        "image/gif" to "gif",
    )
    private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp", "bmp", "gif")

    fun read(resolver: ContentResolver, uri: Uri): PickedFile {
        val name = displayName(resolver, uri)
        val bytes = try {
            resolver.openInputStream(uri)?.use(::readCapped) ?: throw CoreException(PlatformKeys.FILE_READ_FAILED)
        } catch (_: IOException) {
            throw CoreException(PlatformKeys.FILE_READ_FAILED)
        } catch (_: SecurityException) {
            throw CoreException(PlatformKeys.FILE_READ_FAILED)
        }
        return check(bytes, resolver.getType(uri), name, ::imageBounds)
    }

    fun check(bytes: ByteArray, mime: String?, name: String?, bounds: (ByteArray) -> Pair<Int, Int>?): PickedFile {
        if (bytes.size > MAX_BYTES) throw CoreException(TOO_LARGE_ERROR)
        val nameExtension = name?.substringAfterLast('.', "")?.lowercase()
        val isImage = mime?.lowercase()?.startsWith(IMAGE_MIME_PREFIX) == true || nameExtension in IMAGE_EXTENSIONS
        if (!isImage) return PickedFile(bytes, name?.takeIf { it.isNotBlank() } ?: TEXT_NAME)
        val extension = mime?.lowercase()?.let(EXTENSION_BY_MIME::get)
            ?: nameExtension?.takeIf { it in IMAGE_EXTENSIONS }
            ?: throw CoreException(IMAGE_DECODE_FAILED)
        val (width, height) = bounds(bytes) ?: throw CoreException(IMAGE_DECODE_FAILED)
        if (width <= 0 || height <= 0) throw CoreException(IMAGE_DECODE_FAILED)
        if (width > MAX_IMAGE_SIDE || height > MAX_IMAGE_SIDE) throw CoreException(IMAGE_TOO_LARGE_ERROR)
        return PickedFile(bytes, IMAGE_NAME + extension)
    }

    fun imageBounds(bytes: ByteArray): Pair<Int, Int>? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        return if (options.outWidth > 0 && options.outHeight > 0) options.outWidth to options.outHeight else null
    }

    private fun readCapped(input: InputStream): ByteArray {
        val source = input.source().buffer()
        if (source.request(MAX_BYTES + 1L)) throw CoreException(TOO_LARGE_ERROR)
        return source.readByteArray()
    }

    private fun displayName(resolver: ContentResolver, uri: Uri): String? =
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
}

package net.shesh.android.ui.transfer

import net.shesh.android.core.CoreException
import org.junit.Assert.assertEquals
import org.junit.Test

class FileGateTest {
    private val small = ByteArray(16)
    private val fits: (ByteArray) -> Pair<Int, Int>? = { SIDE to SIDE }

    @Test
    fun aFileOverTheLimitIsRefused() {
        assertEquals(FileGate.TOO_LARGE_ERROR, failureOf { FileGate.check(ByteArray(FileGate.MAX_BYTES + 1), TEXT_MIME, TEXT_FILE, fits) })
    }

    @Test
    fun aTextFileKeepsItsNameAndAnUnnamedOneGetsADefault() {
        assertEquals(TEXT_FILE, FileGate.check(small, TEXT_MIME, TEXT_FILE, fits).name)
        assertEquals(DEFAULT_TEXT_NAME, FileGate.check(small, null, null, fits).name)
    }

    @Test
    fun anImageIsNamedAfterItsType() {
        assertEquals(PNG_NAME, FileGate.check(small, PNG_MIME, ODD_IMAGE_FILE, fits).name)
        assertEquals(JPG_NAME, FileGate.check(small, JPEG_MIME, null, fits).name)
    }

    @Test
    fun anImageWithAGenericTypeIsRecognisedByItsName() {
        assertEquals(PNG_NAME, FileGate.check(small, GENERIC_MIME, PNG_FILE, fits).name)
    }

    @Test
    fun anUnreadableOrOversizedImageIsRefused() {
        assertEquals(FileGate.IMAGE_DECODE_FAILED, failureOf { FileGate.check(small, PNG_MIME, PNG_FILE) { null } })
        assertEquals(FileGate.IMAGE_TOO_LARGE_ERROR, failureOf { FileGate.check(small, PNG_MIME, PNG_FILE) { FileGate.MAX_IMAGE_SIDE + 1 to SIDE } })
        assertEquals(FileGate.IMAGE_DECODE_FAILED, failureOf { FileGate.check(small, UNKNOWN_IMAGE_MIME, null, fits) })
    }

    private fun failureOf(block: () -> Unit): String? = try {
        block()
        null
    } catch (e: CoreException) {
        e.code
    }

    private companion object {
        const val SIDE = 400
        const val TEXT_MIME = "text/plain"
        const val TEXT_FILE = "codes.txt"
        const val DEFAULT_TEXT_NAME = "import.txt"
        const val PNG_MIME = "image/png"
        const val JPEG_MIME = "image/jpeg"
        const val GENERIC_MIME = "application/octet-stream"
        const val UNKNOWN_IMAGE_MIME = "image/x-unknown"
        const val PNG_FILE = "screenshot.png"
        const val ODD_IMAGE_FILE = "photo"
        const val PNG_NAME = "image.png"
        const val JPG_NAME = "image.jpg"
    }
}

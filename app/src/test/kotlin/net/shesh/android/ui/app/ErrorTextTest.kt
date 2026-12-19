package net.shesh.android.ui.app

import java.io.File
import net.shesh.android.R
import net.shesh.android.navigation.PlatformKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorTextTest {
    private val sourceRoot = File(SOURCE_ROOT)

    @Test
    fun everyCoreErrorCodeHasAMessage() {
        val coreCodes = File(CORE_ERROR_CODES).readLines().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        assertTrue("no codes in $CORE_ERROR_CODES", coreCodes.isNotEmpty())
        assertTrue(WRONG_PASSWORD in coreCodes)
        assertEquals(emptySet<String>(), coreCodes - ErrorText.knownCodes)
    }

    @Test
    fun everyServerErrorCodeAPhoneCanReceiveHasAMessage() {
        val serverCodes = File(SERVER_ERROR_CODES).readLines().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        assertTrue(ANDROID_UNLINKED in serverCodes)
        assertEquals(emptySet<String>(), serverCodes - ErrorText.knownCodes)
    }

    @Test
    fun appSideErrorCodesHaveMessages() {
        assertEquals(emptySet<String>(), APP_SIDE_CODES - ErrorText.knownCodes)
    }

    @Test
    fun everyErrorCodeConstantInTheAppHasAMessage() {
        val constants = sourceRoot.walkTopDown().filter { it.isFile && it.extension == KOTLIN }
            .flatMap { file -> ERROR_CONSTANT.findAll(file.readText()).map { it.groupValues[1] } }
            .toSet()
        assertTrue(PlatformKeys.FILE_READ_FAILED in constants)
        assertEquals(emptySet<String>(), constants - ErrorText.knownCodes)
    }

    @Test
    fun platformErrorCodesHaveMessages() {
        val platformErrors = setOf(PlatformKeys.INVALID_LINK_ERROR, PlatformKeys.FILE_READ_FAILED)
        assertEquals(emptySet<String>(), platformErrors - ErrorText.knownCodes)
    }

    @Test
    fun unknownCodeShowsTheGenericMessage() {
        assertEquals(R.string.error_generic, ErrorText.of("no_such_error_code"))
        assertEquals(R.string.error_generic, ErrorText.of(""))
    }

    @Test
    fun everyKnownCodeShowsTheStringNamedAfterIt() {
        val mismatched = ErrorText.knownCodes.filter { code ->
            val expected = runCatching { R.string::class.java.getField(ERROR_PREFIX + code).getInt(null) }.getOrNull()
            expected != ErrorText.of(code)
        }
        assertEquals(emptyList<String>(), mismatched)
    }

    private companion object {
        const val SOURCE_ROOT = "src/main/kotlin/net/shesh/android"
        const val CORE_ERROR_CODES = "src/test/resources/core-error-codes.txt"
        const val SERVER_ERROR_CODES = "src/test/resources/server-error-codes.txt"
        const val ANDROID_UNLINKED = "android_unlinked"
        const val KOTLIN = "kt"
        const val ERROR_PREFIX = "error_"
        const val WRONG_PASSWORD = "wrong_password"
        val APP_SIDE_CODES = setOf(
            "account_suspended",
            "desktop_transport_token_stale",
            "internal_error",
            "import_file_too_large",
            "image_too_large",
            "image_decode_failed",
            "shortcut_unusable",
            "export_partial_file_left",
            "setting_not_saved",
        )
        val ERROR_CONSTANT = Regex("""const val \w*(?:ERROR|FAILED)\w* = "([a-z0-9_]+)"""")
    }
}

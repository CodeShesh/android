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
    fun everyCodeTheFakeCoreThrowsHasAMessage() {
        val thrown = THROWN_CODE.findAll(File(sourceRoot, FAKE_CORE).readText()).map { it.groupValues[1] }.toSet()
        assertTrue("no CoreException codes found in $FAKE_CORE", WRONG_PASSWORD in thrown)
        assertEquals(emptySet<String>(), thrown - ErrorText.knownCodes)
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
        val platformErrors = setOf(PlatformKeys.INVALID_LINK_ERROR, PlatformKeys.FILE_READ_FAILED, PlatformKeys.FILE_WRITE_FAILED)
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
        const val FAKE_CORE = "core/fake/FakeCore.kt"
        const val KOTLIN = "kt"
        const val ERROR_PREFIX = "error_"
        const val WRONG_PASSWORD = "wrong_password"
        val THROWN_CODE = Regex("""CoreException\("([a-z0-9_]+)"\)""")
        val ERROR_CONSTANT = Regex("""const val \w*(?:ERROR|FAILED)\w* = "([a-z0-9_]+)"""")
    }
}

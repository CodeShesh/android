package net.shesh.android.core.fake

import net.shesh.android.core.BulkAction
import net.shesh.android.core.CoreException
import net.shesh.android.support.blocking
import net.shesh.android.support.codes
import net.shesh.android.support.unlockedFakeCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FakeCoreTest {
    @Test
    fun linkCutInsideAPercentEscapeIsAnInvalidLink() {
        val core = unlockedFakeCore()
        val error = runCatching { blocking { core.parseOtpLink(CUT_LINK) } }.exceptionOrNull()
        assertEquals(INVALID_LINK, (error as CoreException).code)
    }

    @Test
    fun offlineDisconnectKeepsTheCodeThePreviewPromised() {
        val core = unlockedFakeCore(FakeScenario.DISCONNECT_OFFLINE)
        val preview = blocking { core.disconnectPreview() }
        val before = core.codes().size
        blocking { core.disconnect() }
        assertEquals(1, preview.unknownOutcomeKept)
        assertEquals(before - preview.accountCodesDeleted, core.codes().size)
    }

    @Test
    fun assigningCodesToAPhoneThatGetsEveryCodeKeepsEveryCode() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val everyCode = blocking { core.phones() }.first { it.codeIds == null }
        val ids = core.codes().filter { it.onAccount }.map { it.id }.take(1)
        blocking { core.bulkApply(BulkAction.ASSIGN_PHONE, ids, everyCode.id) }
        assertNull(blocking { core.phones() }.first { it.id == everyCode.id }.codeIds)
    }

    private companion object {
        const val CUT_LINK = "otpauth://totp/Example:alice%4"
        const val INVALID_LINK = "invalid_otpauth_link"
    }
}

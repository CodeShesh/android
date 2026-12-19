package net.shesh.android.core.ffi

import net.shesh.android.core.CoreException
import net.shesh.android.core.PhoneSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountJsonTest {
    private val localByServerId = mapOf(SERVER_A to LOCAL_A, SERVER_B to LOCAL_B)
    private val serverIdByLocal = localByServerId.entries.associate { (server, local) -> local to server }

    @Test
    fun theAccountIsReadAndUnknownFieldsAreIgnored() {
        val account = AccountJsonFormat.account(
            """{"email":"$EMAIL","organization_name":"Acme","plan_max_credentials":null,"plan_max_phones":3,"plan_icon":"Crown","future":{"x":1}}""",
        )
        assertEquals(EMAIL, account.email)
        assertEquals("Acme", account.organization)
        assertNull(account.maxCodes)
        assertEquals(3, account.maxPhones)
    }

    @Test
    fun anUnreadableAnswerIsAnError() {
        val code = try {
            AccountJsonFormat.phones("""{"not":"a list"}""")
            null
        } catch (e: CoreException) {
            e.code
        }
        assertEquals(AccountJsonFormat.BAD_ANSWER, code)
    }

    @Test
    fun allNoneAndChosenStayThreeDifferentValues() {
        val phones = AccountJsonFormat.phones(
            """[
              {"id":"p1","phone_e164":"+15555550100","is_primary":true,"has_pin":true,"totp_credential_ids":null,"created_at":"2026-01-01T00:00:00Z"},
              {"id":"p2","phone_e164":"+15555550101","totp_credential_ids":""},
              {"id":"p3","phone_e164":"+15555550102","is_disabled":true,"totp_credential_ids":"$SERVER_A"}
            ]""",
        ).map { PhoneCodeIds.view(it, localByServerId) }
        assertNull(phones[0].codeIds)
        assertTrue(phones[0].isPrimary)
        assertEquals(emptyList<String>(), phones[1].codeIds)
        assertEquals(listOf(LOCAL_A), phones[2].codeIds)
        assertTrue(phones[2].isDisabled)
        assertFalse(phones[1].isVerified)

        assertNull(PhoneCodeIds.csv(PhoneSelection.All, serverIdByLocal, emptyList()))
        assertEquals("", PhoneCodeIds.csv(PhoneSelection.None, serverIdByLocal, listOf(SERVER_OTHER)))
        assertEquals(SERVER_A, PhoneCodeIds.csv(PhoneSelection.Chosen(listOf(LOCAL_A)), serverIdByLocal, emptyList()))
    }

    @Test
    fun codesOfOtherDevicesSurviveAnEditOfThisPhonesChoice() {
        val phone = PhoneCodeIds.view(phoneListing("$SERVER_A,$SERVER_OTHER"), localByServerId)
        assertEquals(listOf(LOCAL_A), phone.codeIds)
        assertEquals(listOf(SERVER_OTHER), phone.codesNotOnThisPhone)

        val csv = PhoneCodeIds.csv(PhoneSelection.Chosen(listOf(LOCAL_B)), serverIdByLocal, phone.codesNotOnThisPhone)
        assertEquals("$SERVER_B,$SERVER_OTHER", csv)
    }

    @Test
    fun aListOfOnlyUnseenCodesStaysUntilNoneIsChosen() {
        val phone = PhoneCodeIds.view(phoneListing(SERVER_OTHER), localByServerId)
        assertEquals(emptyList<String>(), phone.codeIds)
        assertEquals(SERVER_OTHER, PhoneCodeIds.csv(PhoneSelection.Chosen(emptyList()), serverIdByLocal, phone.codesNotOnThisPhone))
        assertEquals("", PhoneCodeIds.csv(PhoneSelection.None, serverIdByLocal, phone.codesNotOnThisPhone))
    }

    @Test
    fun aCodeNotYetOnTheAccountIsNotSent() {
        val csv = PhoneCodeIds.csv(PhoneSelection.Chosen(listOf(LOCAL_A, LOCAL_UNSYNCED)), serverIdByLocal, emptyList())
        assertEquals(SERVER_A, csv)
    }

    private fun phoneListing(ids: String) = AccountJsonFormat.phones("""[{"id":"p1","phone_e164":"+15555550100","totp_credential_ids":"$ids"}]""").single()

    private companion object {
        const val EMAIL = "someone@example.com"
        const val SERVER_A = "7f9c1e1a-0000-4000-8000-00000000000a"
        const val SERVER_B = "7f9c1e1a-0000-4000-8000-00000000000b"
        const val SERVER_OTHER = "7f9c1e1a-0000-4000-8000-00000000000c"
        const val LOCAL_A = "local-a"
        const val LOCAL_B = "local-b"
        const val LOCAL_UNSYNCED = "local-unsynced"
    }
}

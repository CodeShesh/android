package net.shesh.android.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class DeleteAccountUrlTest {
    @Test
    fun aPhoneWithNoAccountOpensTheCodeSheshPage() {
        assertEquals("https://shesh.net/delete-account", deleteAccountUrl(null))
    }

    @Test
    fun anAccountOnCodeSheshOpensTheCodeSheshPage() {
        assertEquals("https://shesh.net/delete-account", deleteAccountUrl("https://shesh.net"))
    }

    @Test
    fun anAccountOnAnotherServerOpensThatServersPage() {
        assertEquals("https://codes.example.com/delete-account", deleteAccountUrl("https://codes.example.com/"))
    }
}

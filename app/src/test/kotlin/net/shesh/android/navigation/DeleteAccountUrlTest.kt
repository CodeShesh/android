package net.shesh.android.navigation

import net.shesh.android.settings.LanguageChoice
import org.junit.Assert.assertEquals
import org.junit.Test

class DeleteAccountUrlTest {
    @Test
    fun aPhoneWithNoAccountOpensTheCodeSheshPage() {
        assertEquals("https://shesh.net/pages/account-deletion", deleteAccountUrl(null, LanguageChoice.HEBREW))
    }

    @Test
    fun anAccountOnCodeSheshOpensTheCodeSheshPage() {
        assertEquals("https://shesh.net/pages/account-deletion", deleteAccountUrl("https://shesh.net", LanguageChoice.HEBREW))
    }

    @Test
    fun anAccountOnAnotherServerOpensThatServersPage() {
        assertEquals(
            "https://codes.example.com/pages/account-deletion",
            deleteAccountUrl("https://codes.example.com/", LanguageChoice.HEBREW),
        )
    }

    @Test
    fun anAppShownInEnglishOpensTheEnglishPage() {
        assertEquals("https://shesh.net/en/pages/account-deletion", deleteAccountUrl(null, LanguageChoice.ENGLISH))
        assertEquals(
            "https://codes.example.com/en/pages/account-deletion",
            deleteAccountUrl("https://codes.example.com/", LanguageChoice.ENGLISH),
        )
    }
}

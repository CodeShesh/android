package net.shesh.android.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OtpAuthTest {
    @Test
    fun otpauthAndSteamLinksAreRecognisedAndOtherTextIsNot() {
        assertTrue(OtpAuth.looksLikeLink(" otpauth://totp/Example?secret=ABC "))
        assertTrue(OtpAuth.looksLikeLink("STEAM://ABC"))
        assertFalse(OtpAuth.looksLikeLink("https://example.test"))
        assertFalse(OtpAuth.looksLikeLink("JBSWY3DPEHPK3PXP"))
    }
}

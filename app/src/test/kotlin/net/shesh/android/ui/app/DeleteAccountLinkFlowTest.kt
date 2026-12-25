package net.shesh.android.ui.app

import android.content.Intent
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.ui.codes.CodesAppTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class DeleteAccountLinkFlowTest : CodesAppTest() {
    @Test
    fun inEnglishDeleteAccountOpensTheEnglishPage() {
        assertEquals("https://shesh.net/en/pages/account-deletion", pageOpenedByDeleteAccount())
    }

    @Test
    @Config(qualifiers = "iw-w360dp-h800dp")
    fun inHebrewDeleteAccountOpensTheHebrewPage() {
        assertEquals("https://shesh.net/pages/account-deletion", pageOpenedByDeleteAccount())
    }

    private fun pageOpenedByDeleteAccount(): String? {
        open(FakeScenario.LINKED)
        compose.onNode(hasText(text(R.string.nav_account)) and isSelectable()).press()
        val started = shadowOf(compose.activity.application)
        started.clearNextStartedActivities()
        compose.onNode(hasText(text(R.string.account_delete)) and hasClickAction()).press()
        val opened = started.nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, opened?.action)
        return opened?.dataString
    }
}

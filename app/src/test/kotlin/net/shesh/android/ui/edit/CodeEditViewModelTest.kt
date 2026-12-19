package net.shesh.android.ui.edit

import net.shesh.android.core.AnalyticsEvent
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.MASTER_PASSWORD
import net.shesh.android.support.randomOtpSecret
import net.shesh.android.support.MainDispatcherRule
import net.shesh.android.support.blocking
import net.shesh.android.support.code
import net.shesh.android.support.codes
import net.shesh.android.support.unlockedFakeCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CodeEditViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private fun formOver(core: FakeCore, codeId: String? = null): CodeEditViewModel =
        main.track(CodeEditViewModel(core, main.accountSync(core))).also {
            it.load(codeId)
            main.settle()
        }

    @Test
    fun aRemoteUnlinkHidesARevealedSecret() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val form = formOver(core, core.code(GOOGLE).id)
        form.requestReveal()
        form.onReauthPasswordChange(MASTER_PASSWORD)
        form.reauthWithPassword()
        main.settle()
        assertTrue(form.state.value.revealedSecret.orEmpty().isNotEmpty())
        core.applyScenario(FakeScenario.UNLINKED_BY_SERVER)
        main.settle()
        assertNull(form.state.value.revealedSecret)
    }

    private fun CodeEditViewModel.fillValidCode(label: String = NEW_LABEL) {
        onLabelChange(label)
        onAccountChange(ACCOUNT)
        onSecretChange(SECRET)
    }

    private fun CodeEditViewModel.saveAndSettle() {
        save()
        main.settle()
    }

    @Test
    fun takingOneCodeOffAPhoneThatGetsEveryCodeKeepsTheOthers() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val google = core.code(GOOGLE)
        val form = formOver(core, google.id)
        val phone = form.state.value.phones.first { !it.isDisabled && it.codeIds == null }
        assertTrue(phone.id in form.state.value.phoneIds)

        form.togglePhone(phone.id)
        form.saveAndSettle()
        val accountCodes = requireNotNull(core.snapshot.value).codes.filter { it.onAccount }.map { it.id }
        assertEquals(accountCodes - google.id, blocking { core.phones() }.first { it.id == phone.id }.codeIds)
    }

    @Test
    fun onlyANewCodeCountsAsAdded() {
        val core = unlockedFakeCore()
        formOver(core).apply { fillValidCode() }.saveAndSettle()
        assertEquals(listOf(AnalyticsEvent.CODE_ADDED), core.tracked.map { it.first })
        formOver(core, core.code(GOOGLE).id).apply { onLabelChange(NEW_LABEL) }.saveAndSettle()
        assertEquals(listOf(AnalyticsEvent.CODE_ADDED), core.tracked.map { it.first })
    }

    @Test
    fun emptyNewFormRequiresLabelAndSecret() {
        val core = unlockedFakeCore()
        val form = formOver(core)
        form.saveAndSettle()
        assertEquals(setOf(FieldError.LABEL_REQUIRED, FieldError.SECRET_REQUIRED), form.state.value.fieldErrors)
        assertFalse(form.state.value.saved)
        assertEquals(3, core.codes().size)
    }

    @Test
    fun blankLabelIsRequired() {
        val form = formOver(unlockedFakeCore())
        form.fillValidCode(label = "   ")
        form.saveAndSettle()
        assertEquals(setOf(FieldError.LABEL_REQUIRED), form.state.value.fieldErrors)
    }

    @Test
    fun fixingAFieldClearsItsError() {
        val form = formOver(unlockedFakeCore())
        form.saveAndSettle()
        form.onLabelChange(NEW_LABEL)
        assertEquals(setOf(FieldError.SECRET_REQUIRED), form.state.value.fieldErrors)
        form.onSecretChange(SECRET)
        assertEquals(emptySet<FieldError>(), form.state.value.fieldErrors)
    }

    @Test
    fun digitsMustBeSixToEight() {
        val valid = CodeFormUiState(label = NEW_LABEL, secret = SECRET)
        listOf(6, 7, 8).forEach { assertEquals(emptySet<FieldError>(), CodeEditViewModel.validate(valid.copy(digits = it))) }
        listOf(0, 5, 9, 10).forEach {
            assertEquals(setOf(FieldError.DIGITS_INVALID), CodeEditViewModel.validate(valid.copy(digits = it)))
        }
    }

    @Test
    fun periodMustBeOneToOneHundredTwentySeconds() {
        val valid = CodeFormUiState(label = NEW_LABEL, secret = SECRET)
        listOf(1, 30, 60, 120).forEach { assertEquals(emptySet<FieldError>(), CodeEditViewModel.validate(valid.copy(period = it))) }
        listOf(-1, 0, 121).forEach {
            assertEquals(setOf(FieldError.PERIOD_INVALID), CodeEditViewModel.validate(valid.copy(period = it)))
        }
    }

    @Test
    fun invalidDigitsBlockSaving() {
        val core = unlockedFakeCore()
        val form = formOver(core)
        form.fillValidCode()
        form.onDigitsChange(9)
        form.saveAndSettle()
        assertEquals(setOf(FieldError.DIGITS_INVALID), form.state.value.fieldErrors)
        assertTrue(core.codes().none { it.label == NEW_LABEL })
    }

    @Test
    fun sharedCodeFormIsReadOnlyAndSkipsValidation() {
        val form = CodeFormUiState(codeId = SHARED_ID, isShared = true, label = "", digits = 99, period = 0)
        assertTrue(form.readOnly)
        assertEquals(emptySet<FieldError>(), CodeEditViewModel.validate(form))
    }

    @Test
    fun everyAlgorithmIsSavedWithTheChosenDigitsAndPeriod() {
        OtpAlgorithm.entries.forEach { algorithm ->
            val core = unlockedFakeCore()
            val form = formOver(core)
            form.fillValidCode()
            form.onAlgorithmChange(algorithm)
            form.onDigitsChange(8)
            form.onPeriodChange(60)
            form.saveAndSettle()
            assertTrue(form.state.value.saved)
            val saved = core.code(NEW_LABEL)
            assertEquals(algorithm, saved.algorithm)
            assertEquals(8, saved.digits)
            assertEquals(60, saved.period)
            assertEquals(ACCOUNT, saved.account)
        }
    }

    @Test
    fun editingAnExistingCodeDoesNotNeedTheSecretAgain() {
        val core = unlockedFakeCore()
        val form = formOver(core, core.code(GOOGLE).id)
        assertFalse(form.state.value.isNew)
        form.onLabelChange(RENAMED)
        form.saveAndSettle()
        assertTrue(form.state.value.saved)
        assertEquals(RENAMED, core.codes().first().label)
    }

    @Test
    fun loadingASharedCodeMakesTheFormReadOnly() {
        val core = unlockedFakeCore(FakeScenario.ORGANIZATION)
        val form = formOver(core, core.code(SLACK).id)
        assertTrue(form.state.value.readOnly)
        assertTrue(form.state.value.sharedBy != null)
    }

    @Test
    fun pastingAnOtpLinkFillsTheForm() {
        val form = formOver(unlockedFakeCore())
        form.onSecretChange(OTP_LINK)
        main.settle()
        val state = form.state.value
        assertEquals(ISSUER, state.label)
        assertEquals(LINK_ACCOUNT, state.account)
        assertEquals(SECRET, state.secret)
        assertEquals(OtpAlgorithm.SHA256, state.algorithm)
        assertEquals(8, state.digits)
        assertEquals(60, state.period)
    }

    @Test
    fun unsupportedOtpLinkReportsAnError() {
        val form = formOver(unlockedFakeCore())
        form.onSecretChange(HOTP_LINK)
        main.settle()
        assertEquals(INVALID_LINK, form.state.value.errorCode)
        assertEquals("", form.state.value.secret)
    }

    @Test
    fun aGoodLinkAfterARefusedOneClearsTheError() {
        val form = formOver(unlockedFakeCore())
        form.onSecretChange(HOTP_LINK)
        main.settle()
        form.onSecretChange(OTP_LINK)
        main.settle()
        assertNull(form.state.value.errorCode)
        assertEquals(SECRET, form.state.value.secret)
    }

    @Test
    fun addingPastThePlanLimitIsRefused() {
        val core = unlockedFakeCore(FakeScenario.QUOTA_REACHED)
        val form = formOver(core)
        form.fillValidCode()
        form.saveAndSettle()
        assertEquals(LIMIT_REACHED, form.state.value.errorCode)
        assertFalse(form.state.value.saved)
    }

    @Test
    fun revealNeedsTheRightMasterPassword() {
        val core = unlockedFakeCore()
        val form = formOver(core, core.code(GOOGLE).id)
        form.requestReveal()
        assertTrue(form.state.value.reauth.open)
        form.onReauthPasswordChange(MASTER_PASSWORD + WRONG_SUFFIX)
        form.reauthWithPassword()
        main.settle()
        assertEquals(WRONG_PASSWORD, form.state.value.reauth.errorCode)
        assertNull(form.state.value.revealedSecret)
        form.onReauthPasswordChange(MASTER_PASSWORD)
        form.reauthWithPassword()
        main.settle()
        assertTrue(form.state.value.revealedSecret.orEmpty().isNotEmpty())
        assertFalse(form.state.value.reauth.open)
        form.hideSecret()
        assertNull(form.state.value.revealedSecret)
    }

    @Test
    fun revealIsRefusedWhileCodesAreLockedByPolicy() {
        val core = unlockedFakeCore(FakeScenario.ORGANIZATION)
        val form = formOver(core, core.code(GOOGLE).id)
        core.applyScenario(FakeScenario.GRACE_EXPIRED)
        form.requestReveal()
        form.onReauthPasswordChange(MASTER_PASSWORD)
        form.reauthWithPassword()
        main.settle()
        assertEquals(SERVER_CHECK_REQUIRED, form.state.value.reauth.errorCode)
        assertNull(form.state.value.revealedSecret)
    }

    @Test
    fun revealIsRefusedOnceAnUpdateIsRequired() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val form = formOver(core, core.code(GOOGLE).id)
        core.requireUpdate()
        form.requestReveal()
        form.onReauthPasswordChange(MASTER_PASSWORD)
        form.reauthWithPassword()
        main.settle()
        assertEquals(UPDATE_REQUIRED, form.state.value.reauth.errorCode)
        assertNull(form.state.value.revealedSecret)
    }

    private companion object {
        const val NEW_LABEL = "Example"
        const val RENAMED = "Renamed"
        const val ACCOUNT = "someone@example.com"
        val SECRET = randomOtpSecret()
        const val SHARED_ID = "shared"
        const val GOOGLE = "Google"
        const val SLACK = "Slack"
        const val ISSUER = "Example"
        const val LINK_ACCOUNT = "alice@example.com"
        val OTP_LINK =
            "otpauth://totp/Example:alice%40example.com?secret=$SECRET&issuer=Example&algorithm=SHA256&digits=8&period=60"
        val HOTP_LINK = "otpauth://hotp/Example:alice%40example.com?secret=$SECRET&counter=1"
        const val WRONG_SUFFIX = "x"
        const val WRONG_PASSWORD = "wrong_password"
        const val INVALID_LINK = "invalid_otpauth_link"
        const val LIMIT_REACHED = "credential_limit_reached"
        const val SERVER_CHECK_REQUIRED = "server_check_required_by_org"
        const val UPDATE_REQUIRED = "app_update_required"
    }
}

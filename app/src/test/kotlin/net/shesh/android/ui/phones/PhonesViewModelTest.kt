package net.shesh.android.ui.phones

import kotlinx.coroutines.CompletableDeferred
import net.shesh.android.core.AccountInfo
import net.shesh.android.core.CodeDraft
import net.shesh.android.core.CoreException
import net.shesh.android.core.OtpAlgorithm
import net.shesh.android.core.Phone
import net.shesh.android.core.PhoneSelection
import net.shesh.android.core.SheshCore
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.MainDispatcherRule
import net.shesh.android.support.blocking
import net.shesh.android.support.codes
import net.shesh.android.support.randomOtpSecret
import net.shesh.android.support.randomPassword
import net.shesh.android.support.unlockedFakeCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PhonesViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private fun phonesOver(core: SheshCore): PhonesViewModel = main.track(PhonesViewModel(core)).also {
        it.load()
        main.settle()
    }

    @Test
    fun aRemoteUnlinkClearsThePhonesAndARevealedPin() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val phones = phonesOver(core)
        val phone = phones.state.value.phones.first { !it.isDisabled }
        phones.startRevealPin(phone)
        phones.onPasswordChange(randomPassword())
        phones.confirm()
        main.settle()
        assertNotNull(phones.state.value.revealedPin)

        core.applyScenario(FakeScenario.UNLINKED_BY_SERVER)
        main.settle()
        assertTrue(phones.state.value.phones.isEmpty())
        assertNull(phones.state.value.revealedPin)
    }

    @Test
    fun aDisconnectOnThisPhoneClearsThePhonesOfThatAccount() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val phones = phonesOver(core)
        assertTrue(phones.state.value.phones.isNotEmpty())

        blocking { core.disconnect(core.disconnectPreview()) }
        main.settle()
        assertTrue(phones.state.value.phones.isEmpty())
    }

    @Test
    fun aRemoteUnlinkClearsDraftsSaveErrorsAndTheLoadError() {
        val page = pageWithADraftASaveErrorAndALoadError()
        page.fake.applyScenario(FakeScenario.UNLINKED_BY_SERVER)
        main.settle()
        assertEquals(PhonesUiState(), page.state)
    }

    @Test
    fun aDisconnectOnThisPhoneClearsDraftsSaveErrorsAndTheLoadError() {
        val page = pageWithADraftASaveErrorAndALoadError()
        blocking { page.fake.disconnect(page.fake.disconnectPreview()) }
        main.settle()
        assertEquals(PhonesUiState(), page.state)
    }

    @Test
    fun aCardDiffersOnlyWhileItsValueIsNotTheStoredOne() {
        val page = Page { it.take(2) }
        assertFalse(page.differs(page.first))

        page.model.setAllCodes(page.first, true)
        assertTrue(page.differs(page.first))
        page.model.setAllCodes(page.first, false)
        assertFalse(page.differs(page.first))

        page.tick(page.first, page.ids[2])
        assertTrue(page.differs(page.first))
        page.tick(page.first, page.ids[2])
        assertFalse(page.differs(page.first))

        page.model.removeCode(page.first, page.ids[1])
        assertTrue(page.differs(page.first))
        page.tick(page.first, page.ids[1])
        assertFalse(page.differs(page.first))
    }

    @Test
    fun aCodeRemovedAndTickedAgainMovesToTheEndAndCanBeSaved() {
        val page = Page { it.take(3) }
        page.model.removeCode(page.first, page.ids[0])
        assertEquals(page.ids.subList(1, 3), page.shown(page.first).codeIds)

        page.tick(page.first, page.ids[0])
        val moved = listOf(page.ids[1], page.ids[2], page.ids[0])
        assertEquals(moved, page.shown(page.first).codeIds)
        assertTrue(page.differs(page.first))

        page.save(page.first)
        page.assertSavedOnce(PhoneSelection.Chosen(moved), stored = moved)
    }

    @Test
    fun aNewCodeIsSentAfterTheStoredOnesInTheirOrder() {
        listOf(false, true).forEach { switchTurnedOnAndOff ->
            val page = Page { it.take(3) }
            page.model.removeCode(page.first, page.ids[0])
            if (switchTurnedOnAndOff) {
                page.model.setAllCodes(page.first, true)
                page.model.setAllCodes(page.first, false)
            }
            page.tick(page.first, page.ids[3], page.ids[0])
            val chosen = listOf(page.ids[1], page.ids[2], page.ids[3], page.ids[0])
            assertEquals(chosen, page.shown(page.first).codeIds)

            page.save(page.first)
            assertEquals(listOf(PhoneSelection.Chosen(chosen)), page.sentSelections())
        }
    }

    @Test
    fun aPhoneStoredWithAllCodesRemembersTheTicksWhileTheSwitchIsOn() {
        val page = Page { null }
        page.model.setAllCodes(page.first, false)
        page.tick(page.first, page.ids[1], page.ids[0])
        val ticked = listOf(page.ids[1], page.ids[0])

        page.model.setAllCodes(page.first, true)
        assertFalse(page.differs(page.first))
        assertEquals(PhoneCodesDraft(all = true, codeIds = ticked), page.state.drafts[page.first])

        page.model.setAllCodes(page.first, false)
        assertEquals(PhoneCodesDraft(all = false, codeIds = ticked), page.shown(page.first))
        assertTrue(page.differs(page.first))
    }

    @Test
    fun theSwitchTurnedOnAndOffKeepsTheChosenCodesInOrder() {
        val page = Page { it.take(3).reversed() }
        page.model.setAllCodes(page.first, true)
        page.model.setAllCodes(page.first, false)
        assertEquals(PhoneCodesDraft(all = false, codeIds = page.ids.take(3).reversed()), page.shown(page.first))
    }

    @Test
    fun aPhoneWithOnlyCodesThisPhoneLacksShowsAnEmptyListNotAllCodes() {
        val page = Page(unseen = listOf(SERVER_ONLY_ID)) { listOf(SERVER_ONLY_ID) }
        assertEquals(PhoneCodesDraft(all = false, codeIds = listOf(SERVER_ONLY_ID)), page.shown(page.first))
        assertFalse(page.differs(page.first))

        page.save(page.first)
        assertTrue(page.core.sent.isEmpty())
    }

    @Test
    fun savingAllCodesSendsOneRequestWithTheCardsValue() {
        val page = Page { it.take(2) }
        page.model.setAllCodes(page.first, true)
        page.save(page.first)
        page.assertSavedOnce(PhoneSelection.All, stored = null)
    }

    @Test
    fun savingAListSendsOneRequestInTheCardsOrder() {
        val page = Page { emptyList() }
        page.tick(page.first, page.ids[2], page.ids[0])
        page.save(page.first)
        val chosen = listOf(page.ids[2], page.ids[0])
        page.assertSavedOnce(PhoneSelection.Chosen(chosen), stored = chosen)
    }

    @Test
    fun savingAnEmptyListSendsOneRequestWithAnEmptyChoice() {
        val page = Page { it.take(1) }
        page.model.removeCode(page.first, page.ids[0])
        page.save(page.first)
        page.assertSavedOnce(PhoneSelection.Chosen(emptyList()), stored = emptyList())
    }

    @Test
    fun nothingElseHappensWhileASaveIsOnItsWay() {
        openDialogs.forEach { openDialog ->
            val page = Page { it.take(2) }
            page.model.setAllCodes(page.first, true)
            page.tick(page.second, page.ids[4])
            page.openDialog()
            val gate = CompletableDeferred<Unit>()
            page.core.writeGate = gate
            page.model.saveCodes(page.first)
            main.settle()
            page.assertNothingCanStart()
            assertEquals(1, page.core.sent.size)
            assertEquals(1, page.core.reads)

            gate.complete(Unit)
            main.settle()
            assertFalse(page.state.working)
            assertEquals(1, page.core.sent.size)
            assertEquals(2, page.core.reads)
        }
    }

    @Test
    fun nothingElseHappensWhileAReadIsOnItsWay() {
        openDialogs.forEach { openDialog ->
            val page = Page { it.take(2) }
            page.model.setAllCodes(page.first, true)
            page.tick(page.second, page.ids[4])
            page.openDialog()
            val gate = CompletableDeferred<Unit>()
            page.core.readGate = gate
            page.model.load()
            main.settle()
            page.assertNothingCanStart()
            assertTrue(page.core.sent.isEmpty())
            assertEquals(2, page.core.reads)

            gate.complete(Unit)
            main.settle()
            assertFalse(page.state.working)
            assertTrue(page.core.sent.isEmpty())
            assertEquals(2, page.core.reads)
        }
    }

    @Test
    fun aSaveShowsItsValueAtOnceAndWorksUntilItsReadEnds() {
        val page = Page { it.take(2) }
        page.model.setAllCodes(page.first, true)
        val gate = CompletableDeferred<Unit>()
        page.core.readGate = gate
        page.save(page.first)
        assertTrue(page.state.working)
        assertNull(page.phone(page.first).codeIds)
        assertTrue(page.state.drafts.isEmpty())

        gate.complete(Unit)
        main.settle()
        assertFalse(page.state.working)
        assertNull(page.phone(page.first).codeIds)
    }

    @Test
    fun aFailedSaveKeepsTheDraftMarksOnlyThatPhoneAndReadsThePhonesAgain() {
        val page = Page { it.take(2) }
        page.model.setAllCodes(page.first, true)
        page.tick(page.second, page.ids[4])
        val drafts = page.state.drafts
        page.core.writeFails = true
        page.save(page.first)
        assertEquals(drafts, page.state.drafts)
        assertEquals(mapOf(page.first to NETWORK_ERROR), page.state.saveErrors)
        assertEquals(page.ids.take(2), page.phone(page.first).codeIds)
        assertNull(page.state.loadError)
        assertNull(page.state.errorCode)
        assertFalse(page.state.working)
        assertEquals(2, page.core.reads)
        assertEquals(1, page.core.sent.size)
    }

    @Test
    fun aSaveThatReachedTheAccountBeforeItsAnswerWasLostShowsAsSaved() {
        val page = Page { it.take(2) }
        page.model.setAllCodes(page.first, true)
        page.core.writeAnswerIsLost = true
        page.save(page.first)
        assertNull(page.phone(page.first).codeIds)
        assertTrue(page.state.drafts.isEmpty())
        assertTrue(page.state.saveErrors.isEmpty())
        assertNull(page.state.loadError)
        assertFalse(page.differs(page.first))
        assertEquals(1, page.core.sent.size)

        page.model.setAllCodes(page.first, false)
        assertTrue(page.differs(page.first))
    }

    @Test
    fun aFailedSaveWhoseReadAlsoFailsLeavesTheLoadErrorWhenTheCardIsPutBack() {
        val page = Page { it.take(2) }
        page.model.setAllCodes(page.first, true)
        page.core.writeAnswerIsLost = true
        page.core.readFails = true
        page.save(page.first)
        assertEquals(setOf(page.first), page.state.drafts.keys)
        assertEquals(mapOf(page.first to NETWORK_ERROR), page.state.saveErrors)
        assertEquals(NETWORK_ERROR, page.state.loadError)

        page.model.setAllCodes(page.first, false)
        assertFalse(page.differs(page.first))
        assertTrue(page.state.saveErrors.isEmpty())
        assertEquals(NETWORK_ERROR, page.state.loadError)

        page.core.readFails = false
        page.reload()
        assertNull(page.state.loadError)
        assertNull(page.phone(page.first).codeIds)
        assertEquals(1, page.core.sent.size)
    }

    @Test
    fun theNextChangeOfACardClearsItsSaveError() {
        val changes = listOf<Page.() -> Unit>(
            { model.setAllCodes(first, false) },
            { model.removeCode(first, ids[0]) },
            { tick(first, ids[2]) },
        )
        changes.forEach { change ->
            val page = Page { it.take(2) }
            page.model.setAllCodes(page.first, true)
            page.core.writeFails = true
            page.save(page.first)
            assertEquals(setOf(page.first), page.state.saveErrors.keys)

            page.change()
            assertTrue(page.state.saveErrors.isEmpty())
        }
    }

    @Test
    fun aSecondSaveClearsTheErrorWhenItStarts() {
        val page = Page { it.take(2) }
        page.model.setAllCodes(page.first, true)
        page.core.writeFails = true
        page.save(page.first)
        assertEquals(setOf(page.first), page.state.saveErrors.keys)

        val gate = CompletableDeferred<Unit>()
        page.core.writeFails = false
        page.core.writeGate = gate
        page.save(page.first)
        assertTrue(page.state.working)
        assertTrue(page.state.saveErrors.isEmpty())

        gate.complete(Unit)
        main.settle()
        assertTrue(page.state.saveErrors.isEmpty())
        assertNull(page.phone(page.first).codeIds)
        assertEquals(2, page.core.sent.size)
    }

    @Test
    fun aSavedChoiceStaysWhenTheReadAfterItFailsAndIsNotSentAgain() {
        val page = Page { it.take(2) }
        page.model.removeCode(page.first, page.ids[0])
        page.core.readFails = true
        page.save(page.first)
        assertEquals(listOf(page.ids[1]), page.phone(page.first).codeIds)
        assertTrue(page.state.drafts.isEmpty())
        assertTrue(page.state.saveErrors.isEmpty())
        assertEquals(NETWORK_ERROR, page.state.loadError)
        assertFalse(page.state.working)

        page.core.readFails = false
        page.reload()
        assertNull(page.state.loadError)
        assertEquals(listOf(page.ids[1]), page.phone(page.first).codeIds)
        assertEquals(1, page.core.sent.size)
    }

    @Test
    fun savingAllCodesForgetsTheCodesThisPhoneLacksEvenWhenTheReadFails() {
        val page = Page(unseen = listOf(SERVER_ONLY_ID)) { it.take(1) + SERVER_ONLY_ID }
        page.model.setAllCodes(page.first, true)
        page.core.readFails = true
        page.save(page.first)
        assertNull(page.phone(page.first).codeIds)
        assertEquals(emptyList<String>(), page.phone(page.first).codesNotOnThisPhone)
    }

    @Test
    fun savingAListKeepsTheCodesThisPhoneLacksInTheirPlace() {
        val page = Page(unseen = listOf(SERVER_ONLY_ID)) { listOf(SERVER_ONLY_ID) + it.take(1) }
        page.tick(page.first, page.ids[1])
        page.core.readFails = true
        page.save(page.first)
        assertEquals(listOf(SERVER_ONLY_ID), page.core.sent.single().first.codesNotOnThisPhone)
        assertEquals(listOf(SERVER_ONLY_ID), page.phone(page.first).codesNotOnThisPhone)

        val inTheCore = blocking { page.fake.phones() }.single { it.id == page.first }
        assertEquals(listOf(SERVER_ONLY_ID) + page.ids.take(2), inTheCore.codeIds)
        assertEquals(listOf(SERVER_ONLY_ID), inTheCore.codesNotOnThisPhone)
    }

    @Test
    fun savingOnePhoneLeavesTheDraftOfAnother() {
        val page = Page { it.take(2) }
        page.tick(page.second, page.ids[4])
        val draft = page.shown(page.second)
        page.model.setAllCodes(page.first, true)
        page.save(page.first)
        assertEquals(mapOf(page.second to draft), page.state.drafts)
        assertTrue(page.differs(page.second))
    }

    @Test
    fun settingAPersonalCodeKeepsADraft() {
        val page = Page { it.take(2) }
        page.tick(page.second, page.ids[4])
        val draft = page.shown(page.second)
        assertFalse(page.phone(page.second).hasPin)

        page.openSetPin(page.second)
        page.model.confirm()
        main.settle()
        assertEquals(PhoneDialog.None, page.state.dialog)
        assertTrue(page.phone(page.second).hasPin)
        assertEquals(mapOf(page.second to draft), page.state.drafts)
    }

    @Test
    fun aRefusedPersonalCodeStaysInItsDialog() {
        val page = Page { it.take(2) }
        page.model.startSetPin(page.phone(page.first))
        page.model.onPinChange(randomPin())
        page.model.confirm()
        main.settle()
        assertTrue(page.state.dialog is PhoneDialog.SetPin)
        assertNotNull(page.state.errorCode)
        assertNull(page.state.loadError)
        assertEquals(1, page.core.reads)
    }

    @Test
    fun theSetDialogCannotBeClosedBeforeItsAnswerAndThenShowsTheRefusal() {
        val page = Page { it.take(2) }
        page.openSetPin(page.first)
        val gate = CompletableDeferred<Unit>()
        page.core.pinGate = gate
        page.core.pinFails = true
        page.model.confirm()
        main.settle()
        val waiting = page.state
        assertTrue(waiting.busy)
        assertTrue(waiting.dialog is PhoneDialog.SetPin)

        page.model.dismiss()
        assertEquals(waiting, page.state)

        gate.complete(Unit)
        main.settle()
        assertEquals(waiting.copy(busy = false, errorCode = NETWORK_ERROR), page.state)

        page.model.dismiss()
        assertEquals(PhoneDialog.None, page.state.dialog)
        assertNull(page.state.errorCode)
    }

    @Test
    fun theRevealDialogCannotBeClosedBeforeItsAnswerAndThenShowsTheCode() {
        val page = Page { it.take(2) }
        page.openRevealPin(page.first)
        val gate = CompletableDeferred<Unit>()
        page.core.pinGate = gate
        page.model.confirm()
        main.settle()
        val waiting = page.state
        assertTrue(waiting.busy)
        assertTrue(waiting.dialog is PhoneDialog.RevealPin)

        page.model.dismiss()
        assertEquals(waiting, page.state)

        gate.complete(Unit)
        main.settle()
        assertFalse(page.state.busy)
        assertEquals(PhoneDialog.None, page.state.dialog)
        assertEquals(page.first, page.state.revealedPin?.first)
    }

    @Test
    fun aSavedPersonalCodeClosesItsDialogEvenWhenTheReadAfterItFails() {
        val page = Page { it.take(2) }
        page.openSetPin(page.first)
        page.core.readFails = true
        page.model.confirm()
        main.settle()
        assertEquals(PhoneDialog.None, page.state.dialog)
        assertEquals(NETWORK_ERROR, page.state.loadError)
        assertNull(page.state.errorCode)
        assertEquals(1, page.core.pinWrites)
    }

    @Test
    fun freshPhonesStayWhenTheAccountDetailsFail() {
        val page = Page { it.take(2) }
        page.tick(page.first, page.ids[2])
        page.tick(page.second, page.ids[4])
        val otherDraft = page.shown(page.second)
        page.changePhone(page.first) { it.copy(codeIds = listOf(page.ids[1])) }
        page.core.infoFails = true
        page.reload()
        assertEquals(listOf(page.ids[1]), page.phone(page.first).codeIds)
        assertEquals(mapOf(page.second to otherDraft), page.state.drafts)
        assertEquals(NETWORK_ERROR, page.state.loadError)
        assertFalse(page.state.working)
    }

    @Test
    fun aFailedReadLeavesThePhonesTheDraftsAndTheSheet() {
        val page = Page { it.take(2) }
        page.tick(page.first, page.ids[2])
        page.model.editCodes(page.first)
        val before = page.state
        page.core.readFails = true
        page.reload()
        assertEquals(before.copy(loadError = NETWORK_ERROR), page.state)
    }

    @Test
    fun aReadWithOtherCodesDropsTheDraft() = assertReadDropsTheDraft { it.copy(codeIds = it.codeIds.orEmpty().drop(1)) }

    @Test
    fun aReadWithTheSameCodesInAnotherOrderDropsTheDraft() =
        assertReadDropsTheDraft { it.copy(codeIds = it.codeIds.orEmpty().reversed()) }

    @Test
    fun aReadWithOtherCodesThisPhoneLacksDropsTheDraft() =
        assertReadDropsTheDraft { it.copy(codesNotOnThisPhone = listOf(SERVER_ONLY_ID)) }

    @Test
    fun aReadThatTurnsAllCodesIntoAnEmptyListDropsTheDraft() =
        assertReadDropsTheDraft(stored = { null }) { it.copy(codeIds = emptyList()) }

    @Test
    fun aReadThatTurnsAnEmptyListIntoAllCodesDropsTheDraft() =
        assertReadDropsTheDraft(stored = { emptyList() }) { it.copy(codeIds = null) }

    @Test
    fun aReadWithoutThePhoneDropsTheDraft() = assertReadDropsTheDraft { null }

    @Test
    fun aReadWithThePhoneDisabledDropsTheDraft() = assertReadDropsTheDraft { it.copy(isDisabled = true) }

    @Test
    fun aReadWithTheSameCodesKeepsTheDraftAndTheSheet() {
        val page = Page { it.take(2) }
        page.model.editCodes(page.first)
        page.model.toggleCode(page.ids[2])
        val drafts = page.state.drafts
        page.changePhone(page.first) { it.copy(hasPin = !it.hasPin) }
        page.reload()
        assertEquals(drafts, page.state.drafts)
        assertEquals(PhoneDialog.Codes(page.first), page.state.dialog)
    }

    @Test
    fun theSheetClosesWhenItsPhoneGetsOtherCodes() {
        listOf(false, true).forEach { withDraft ->
            val page = Page { it.take(2) }
            page.model.editCodes(page.first)
            if (withDraft) page.model.toggleCode(page.ids[2])
            assertEquals(withDraft, page.first in page.state.drafts)
            page.changePhone(page.first) { it.copy(codeIds = null) }
            page.reload()
            assertEquals(PhoneDialog.None, page.state.dialog)
            assertTrue(page.state.drafts.isEmpty())
        }
    }

    @Test
    fun aPersonalCodeDialogClosesWhenItsPhoneIsGoneOrDisabled() {
        val losses = listOf<(Phone) -> Phone?>({ null }, { it.copy(isDisabled = true) })
        personalCodeDialogs.forEach { openDialog ->
            losses.forEach { loss ->
                val page = Page { it.take(2) }
                page.openDialog()
                page.changePhone(page.second, loss)
                page.reload()
                assertEquals(PhoneDialog.None, page.state.dialog)
            }
        }
    }

    @Test
    fun aPersonalCodeDialogStaysWhenItsPhoneOnlyGetsOtherCodes() {
        personalCodeDialogs.forEach { openDialog ->
            val page = Page { it.take(2) }
            page.openDialog()
            val dialog = page.state.dialog
            page.changePhone(page.second) { it.copy(codeIds = null) }
            page.reload()
            assertEquals(dialog, page.state.dialog)
        }
    }

    @Test
    fun aCodeThatLeftTheAccountLeavesAKeptDraftAndIsNotSent() {
        val page = Page { it.take(1) }
        page.tick(page.first, page.ids[1], page.ids[2])
        blocking { page.fake.deleteCode(page.ids[1]) }
        page.model.setAllCodes(page.second, true)
        page.save(page.second)
        val remaining = listOf(page.ids[0], page.ids[2])
        assertEquals(remaining, page.shown(page.first).codeIds)

        page.save(page.first)
        assertEquals(listOf(PhoneSelection.All, PhoneSelection.Chosen(remaining)), page.sentSelections())
    }

    @Test
    fun aDraftLeftWithTheStoredCodesKeepsItsNewOrderAndStillDiffers() {
        val page = Page { it.take(2) }
        page.model.removeCode(page.first, page.ids[0])
        page.tick(page.first, page.ids[2], page.ids[0])
        assertEquals(listOf(page.ids[1], page.ids[2], page.ids[0]), page.shown(page.first).codeIds)
        assertTrue(page.differs(page.first))

        blocking { page.fake.deleteCode(page.ids[2]) }
        page.model.setAllCodes(page.second, true)
        page.save(page.second)
        assertEquals(listOf(page.ids[1], page.ids[0]), page.shown(page.first).codeIds)
        assertTrue(page.differs(page.first))
    }

    @Test
    fun aKeptDraftStillHoldsTheCodesThisPhoneLacksAfterARead() {
        val page = Page(unseen = listOf(SERVER_ONLY_ID)) { listOf(SERVER_ONLY_ID) + it.take(1) }
        page.tick(page.first, page.ids[1])
        page.reload()
        assertEquals(listOf(SERVER_ONLY_ID) + page.ids.take(2), page.shown(page.first).codeIds)
    }

    @Test
    fun aCodeThatIsNotOnTheAccountYetIsNotOffered() {
        val page = Page { it.take(2) }
        val codes = page.fake.codes()
        val draft = CodeDraft("Local", "", randomOtpSecret(), OtpAlgorithm.SHA1, digits = 6, period = 30, logo = null, folderIds = emptyList())
        blocking { page.fake.addCode(draft) }
        page.reload()
        assertEquals(codes.size + 1, page.fake.codes().size)
        assertEquals(page.ids, page.state.accountCodes.map { it.id })
    }

    @Test
    fun aSaveErrorGoesWhenACodeOfItsDraftLeavesTheAccount() {
        rereads.forEach { reread ->
            val page = pageWithARefusedDraftOfThreeCodes()
            blocking { page.fake.deleteCode(page.ids[1]) }
            page.reread()
            assertEquals(listOf(page.ids[0], page.ids[2]), page.shown(page.first).codeIds)
            assertTrue(page.differs(page.first))
            assertTrue(page.state.saveErrors.isEmpty())
        }
    }

    @Test
    fun aSaveErrorStaysWithItsDraftWhenAReadChangesNothingForItsCard() {
        rereads.forEach { reread ->
            val page = pageWithARefusedDraftOfThreeCodes()
            val refused = page.state
            val readsBefore = page.core.reads
            page.reread()
            assertEquals(readsBefore + 1, page.core.reads)
            assertEquals(refused.drafts, page.state.drafts)
            assertEquals(refused.saveErrors, page.state.saveErrors)
        }
    }

    @Test
    fun onlyASuccessfulReadClearsTheLoadError() {
        val page = Page { it.take(2) }
        page.model.editCodes(page.first)
        page.core.readFails = true
        page.reload()
        assertEquals(PhoneDialog.Codes(page.first), page.state.dialog)

        val steps = listOf<Page.() -> Unit>(
            { model.dismiss() },
            { model.editCodes(first) },
            { model.startSetPin(phone(first)) },
            { model.startRevealPin(phone(first)) },
            { model.dismiss() },
        )
        steps.forEach { step ->
            page.step()
            assertEquals(NETWORK_ERROR, page.state.loadError)
        }

        page.core.readFails = false
        val readsBefore = page.core.reads
        page.reload()
        assertEquals(readsBefore + 1, page.core.reads)
        assertNull(page.state.loadError)
    }

    @Test
    fun confirmDoesNothingWhileAReadIsOnItsWay() {
        val page = Page { it.take(2) }
        page.openSetPin(page.first)
        val dialog = page.state.dialog
        val gate = CompletableDeferred<Unit>()
        page.core.readGate = gate
        page.reload()
        page.model.confirm()
        main.settle()
        assertEquals(0, page.core.pinWrites)

        gate.complete(Unit)
        main.settle()
        assertEquals(0, page.core.pinWrites)
        assertEquals(dialog, page.state.dialog)
    }

    private fun assertReadDropsTheDraft(
        stored: (List<String>) -> List<String>? = { it.take(2) },
        change: (Phone) -> Phone?,
    ) {
        val page = Page(stored = stored)
        page.model.setAllCodes(page.first, !page.shown(page.first).all)
        page.core.writeFails = true
        page.save(page.first)
        assertEquals(setOf(page.first), page.state.drafts.keys)
        assertEquals(setOf(page.first), page.state.saveErrors.keys)

        page.changePhone(page.first, change)
        page.reload()
        assertTrue(page.state.drafts.isEmpty())
        assertTrue(page.state.saveErrors.isEmpty())
        assertEquals(blocking { page.fake.phones() }, page.state.phones)
    }

    private fun pageWithARefusedDraftOfThreeCodes(): Page {
        val page = Page { it.take(1) }
        page.tick(page.first, page.ids[1], page.ids[2])
        page.core.writeFails = true
        page.save(page.first)
        page.core.writeFails = false
        assertEquals(PhoneCodesDraft(all = false, codeIds = page.ids.take(3)), page.state.drafts[page.first])
        assertEquals(mapOf(page.first to NETWORK_ERROR), page.state.saveErrors)
        return page
    }

    private fun pageWithADraftASaveErrorAndALoadError(): Page {
        val page = Page { it.take(2) }
        page.model.setAllCodes(page.first, true)
        page.core.writeFails = true
        page.save(page.first)
        page.core.readFails = true
        page.reload()
        assertTrue(page.state.drafts.isNotEmpty())
        assertTrue(page.state.saveErrors.isNotEmpty())
        assertNotNull(page.state.loadError)
        return page
    }

    private fun Page.assertNothingCanStart() {
        assertTrue(state.working)
        val before = state
        val sentBefore = core.sent.size
        val readsBefore = core.reads
        val attempts = listOf<() -> Unit>(
            { model.setAllCodes(second, true) },
            { model.removeCode(second, ids[3]) },
            { model.toggleCode(ids[0]) },
            { model.editCodes(first) },
            { model.saveCodes(first) },
            { model.saveCodes(second) },
            { model.startSetPin(phone(first)) },
            { model.startRevealPin(phone(first)) },
            { model.confirm() },
            { model.load() },
        )
        attempts.forEach { attempt ->
            attempt()
            main.settle()
            assertEquals(before, state)
        }
        assertEquals(sentBefore, core.sent.size)
        assertEquals(readsBefore, core.reads)
        assertEquals(0, core.pinWrites)
        assertEquals(0, core.pinReveals)
    }

    private fun Page.assertSavedOnce(selection: PhoneSelection, stored: List<String>?) {
        assertEquals(listOf(selection), sentSelections())
        assertEquals(first, core.sent.single().first.id)
        assertEquals(stored, phone(first).codeIds)
        assertEquals(stored, blocking { fake.phones() }.single { it.id == first }.codeIds)
        assertTrue(state.drafts.isEmpty())
        assertFalse(differs(first))
        assertFalse(state.working)
    }

    private val rereads = listOf<Page.() -> Unit>(
        { reload() },
        {
            model.setAllCodes(second, true)
            save(second)
        },
    )

    private val personalCodeDialogs = listOf<Page.() -> Unit>(
        { openSetPin(second) },
        { openRevealPin(second) },
    )

    private val openDialogs = personalCodeDialogs + listOf<Page.() -> Unit>({ model.editCodes(second) })

    private inner class Page(unseen: List<String> = emptyList(), stored: (List<String>) -> List<String>?) {
        val fake = unlockedFakeCore(FakeScenario.ORGANIZATION)
        val ids: List<String> = fake.codes().filter { it.onAccount }.map { it.id }
        val core = WatchedCore(fake)
        val first: String
        val second: String
        val model: PhonesViewModel

        init {
            fake.changePhones { phone ->
                if (phone.isPrimary) {
                    phone.copy(codeIds = stored(ids), codesNotOnThisPhone = unseen)
                } else {
                    phone.copy(isDisabled = false, codeIds = listOf(ids[3]))
                }
            }
            val phones = blocking { fake.phones() }
            first = phones.single { it.isPrimary }.id
            second = phones.single { !it.isPrimary }.id
            model = phonesOver(core)
        }

        val state: PhonesUiState get() = model.state.value

        fun phone(phoneId: String): Phone = state.phones.single { it.id == phoneId }

        fun shown(phoneId: String): PhoneCodesDraft = state.codesOf(phone(phoneId))

        fun differs(phoneId: String): Boolean = state.differs(phone(phoneId))

        fun sentSelections(): List<PhoneSelection> = core.sent.map { it.second }

        fun tick(phoneId: String, vararg codeIds: String) {
            model.editCodes(phoneId)
            codeIds.forEach { model.toggleCode(it) }
            model.dismiss()
        }

        fun save(phoneId: String) {
            model.saveCodes(phoneId)
            main.settle()
        }

        fun reload() {
            model.load()
            main.settle()
        }

        fun changePhone(phoneId: String, change: (Phone) -> Phone?) = fake.changePhones { if (it.id == phoneId) change(it) else it }

        fun openSetPin(phoneId: String) {
            model.startSetPin(phone(phoneId))
            model.onPinChange(randomPin())
            model.onPasswordChange(randomPassword())
        }

        fun openRevealPin(phoneId: String) {
            model.startRevealPin(phone(phoneId))
            model.onPasswordChange(randomPassword())
        }
    }

    private class WatchedCore(private val fake: FakeCore) : SheshCore by fake {
        val sent = mutableListOf<Pair<Phone, PhoneSelection>>()
        var reads = 0
        var pinWrites = 0
        var pinReveals = 0
        var writeFails = false
        var writeAnswerIsLost = false
        var readFails = false
        var infoFails = false
        var pinFails = false
        var writeGate: CompletableDeferred<Unit>? = null
        var readGate: CompletableDeferred<Unit>? = null
        var pinGate: CompletableDeferred<Unit>? = null

        override suspend fun phones(): List<Phone> {
            reads++
            readGate?.await()
            if (readFails) throw CoreException(NETWORK_ERROR)
            return fake.phones()
        }

        override suspend fun setPhoneCodes(phone: Phone, selection: PhoneSelection) {
            sent += phone to selection
            writeGate?.await()
            if (writeFails) throw CoreException(NETWORK_ERROR)
            fake.setPhoneCodes(phone, selection)
            if (writeAnswerIsLost) throw CoreException(NETWORK_ERROR)
        }

        override suspend fun accountInfo(): AccountInfo {
            if (infoFails) throw CoreException(NETWORK_ERROR)
            return fake.accountInfo()
        }

        override suspend fun setPhonePin(phoneId: String, pin: String, accountPassword: String) {
            pinWrites++
            awaitPinAnswer()
            fake.setPhonePin(phoneId, pin, accountPassword)
        }

        override suspend fun revealPhonePin(phoneId: String, accountPassword: String): String {
            pinReveals++
            awaitPinAnswer()
            return fake.revealPhonePin(phoneId, accountPassword)
        }

        private suspend fun awaitPinAnswer() {
            pinGate?.await()
            if (pinFails) throw CoreException(NETWORK_ERROR)
        }
    }

    private companion object {
        const val SERVER_ONLY_ID = "server-only-code"
        const val NETWORK_ERROR = "network_error"
        const val FIRST_PIN = 1000
        const val LAST_PIN = 9999

        fun randomPin(): String = (FIRST_PIN..LAST_PIN).random().toString()
    }
}

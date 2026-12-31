package net.shesh.android.ui.codes

import net.shesh.android.core.AnalyticsEvent
import net.shesh.android.core.BulkAction
import net.shesh.android.core.CodeDraft
import net.shesh.android.core.CodesLock
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.settings.AppPreferences
import net.shesh.android.support.InMemorySharedPreferences
import net.shesh.android.support.MainDispatcherRule
import net.shesh.android.support.blocking
import net.shesh.android.support.code
import net.shesh.android.support.codes
import net.shesh.android.support.unlockedFakeCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CodesViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val preferences = AppPreferences(InMemorySharedPreferences())

    private fun viewModelOver(core: FakeCore): CodesViewModel =
        main.track(CodesViewModel(core, main.accountSync(core), preferences)).also { main.settle() }

    private fun CodesViewModel.labels(): List<String> {
        main.settle()
        return state.value.rows.map { it.code.label }
    }

    @Test
    fun leavingTheAccountDropsItsPhones() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val viewModel = viewModelOver(core)
        viewModel.startSelecting(core.code(GITHUB).id)
        viewModel.loadPhones()
        main.settle()
        assertTrue(viewModel.state.value.phones.isNotEmpty())

        blocking { core.disconnect(core.disconnectPreview()) }
        main.settle()
        assertTrue(viewModel.state.value.phones.isEmpty())
    }

    @Test
    fun copyingACodeCountsAsACopy() {
        val core = unlockedFakeCore()
        viewModelOver(core).onCopied(core.code(GOOGLE).id)
        assertEquals(listOf(AnalyticsEvent.CODE_COPIED), core.tracked.map { it.first })
    }

    @Test
    fun everyCodeIsListedWithItsCurrentValue() {
        val core = unlockedFakeCore()
        val viewModel = viewModelOver(core)
        assertEquals(listOf(GOOGLE, GITHUB, BANK), viewModel.labels())
        viewModel.state.value.rows.forEach { row ->
            val value = requireNotNull(row.value)
            assertEquals(row.code.digits, value.current.length)
        }
    }

    @Test
    fun searchMatchesTheLabelIgnoringCase() {
        val viewModel = viewModelOver(unlockedFakeCore())
        viewModel.onQueryChange("gIT")
        assertEquals(listOf(GITHUB), viewModel.labels())
    }

    @Test
    fun searchMatchesTheAccount() {
        val viewModel = viewModelOver(unlockedFakeCore())
        viewModel.onQueryChange("demo-user")
        assertEquals(listOf(GITHUB), viewModel.labels())
        viewModel.onQueryChange("@example.com")
        assertEquals(listOf(GOOGLE, BANK), viewModel.labels())
    }

    @Test
    fun closingSearchClearsTheQuery() {
        val viewModel = viewModelOver(unlockedFakeCore())
        viewModel.toggleSearch()
        viewModel.onQueryChange("nothing matches this")
        assertEquals(emptyList<String>(), viewModel.labels())
        viewModel.toggleSearch()
        assertEquals("", viewModel.state.value.query)
        assertEquals(3, viewModel.labels().size)
    }

    @Test
    fun folderFilterShowsOnlyCodesInThatFolder() {
        val core = unlockedFakeCore()
        val viewModel = viewModelOver(core)
        val work = viewModel.state.value.folders.single { it.name == WORK }
        viewModel.selectFilter(CodesFilter.InFolder(work.id))
        assertEquals(listOf(GITHUB), viewModel.labels())
        viewModel.selectFilter(CodesFilter.All)
        assertEquals(3, viewModel.labels().size)
    }

    @Test
    fun aCodeKeepsItsNumberInASearchAndInAFolder() {
        val core = unlockedFakeCore(FakeScenario.LINKED)
        val viewModel = viewModelOver(core)
        fun numbers(): Map<String, Int?> {
            main.settle()
            return viewModel.state.value.rows.associate { it.code.label to it.code.position }
        }
        val everyNumber = numbers()
        assertEquals(mapOf(GOOGLE to 1, GITHUB to 2, BANK to 3, LOCAL_ONLY to null), everyNumber)

        viewModel.onQueryChange("gIT")
        assertEquals(mapOf(GITHUB to everyNumber[GITHUB]), numbers())
        viewModel.onQueryChange("")
        viewModel.selectFilter(CodesFilter.InFolder(viewModel.state.value.folders.single { it.name == WORK }.id))
        assertEquals(mapOf(GITHUB to everyNumber[GITHUB]), numbers())
    }

    @Test
    fun collectionFilterShowsOnlySharedCodesInThatCollection() {
        val core = unlockedFakeCore(FakeScenario.ORGANIZATION)
        val viewModel = viewModelOver(core)
        val slack = core.code(SLACK)
        viewModel.selectFilter(CodesFilter.InCollection(slack.collectionIds.single()))
        assertEquals(listOf(SLACK), viewModel.labels())
    }

    @Test
    fun selectModeTracksTheChosenCodes() {
        val core = unlockedFakeCore()
        val viewModel = viewModelOver(core)
        val google = core.code(GOOGLE).id
        val github = core.code(GITHUB).id
        viewModel.startSelecting(google)
        assertTrue(viewModel.state.value.selecting)
        assertEquals(setOf(google), viewModel.state.value.selected)
        viewModel.toggleSelected(github)
        viewModel.toggleSelected(google)
        assertEquals(setOf(github), viewModel.state.value.selected)
        viewModel.selectAll()
        assertEquals(core.codes().map { it.id }.toSet(), viewModel.state.value.selected)
        viewModel.stopSelecting()
        assertFalse(viewModel.state.value.selecting)
        assertEquals(emptySet<String>(), viewModel.state.value.selected)
    }

    @Test
    fun selectAllTakesOnlyTheVisibleCodes() {
        val core = unlockedFakeCore()
        val viewModel = viewModelOver(core)
        viewModel.onQueryChange(GOOGLE)
        main.settle()
        val hidden = core.code(GITHUB).id
        viewModel.startSelecting(hidden)
        assertEquals(setOf(hidden), viewModel.state.value.selected)
        viewModel.selectAll()
        assertEquals(setOf(core.code(GOOGLE).id), viewModel.state.value.selected)
    }

    @Test
    fun addingToAFolderKeepsTheOtherFoldersOfEachCode() {
        val core = unlockedFakeCore()
        val personal = blocking { core.addFolder(PERSONAL) }
        val work = core.snapshot.value!!.folders.single { it.name == WORK }
        val viewModel = viewModelOver(core)
        viewModel.startSelecting(core.code(GITHUB).id)
        viewModel.toggleSelected(core.code(GOOGLE).id)
        viewModel.requestBulk(BulkAction.ADD_TO_FOLDER, personal.id)
        main.settle()
        assertNull(viewModel.state.value.pendingBulk)
        assertEquals(setOf(work.id, personal.id), core.code(GITHUB).folderIds.toSet())
        assertEquals(listOf(personal.id), core.code(GOOGLE).folderIds)
        assertEquals(emptyList<String>(), core.code(BANK).folderIds)
        assertEquals(2, viewModel.state.value.bulkResult?.done)
        assertFalse(viewModel.state.value.selecting)
    }

    @Test
    fun addingToAFolderTwiceDoesNotDuplicateIt() {
        val core = unlockedFakeCore()
        val work = core.snapshot.value!!.folders.single { it.name == WORK }
        val viewModel = viewModelOver(core)
        viewModel.requestBulk(BulkAction.ADD_TO_FOLDER, work.id, ids = listOf(core.code(GITHUB).id))
        main.settle()
        assertEquals(listOf(work.id), core.code(GITHUB).folderIds)
    }

    @Test
    fun bulkDeleteAsksToConfirmAndSkipsSharedCodes() {
        val core = unlockedFakeCore(FakeScenario.ORGANIZATION)
        val viewModel = viewModelOver(core)
        viewModel.startSelecting(core.code(GOOGLE).id)
        viewModel.selectAll()
        viewModel.requestBulk(BulkAction.DELETE)
        main.settle()
        val pending = requireNotNull(viewModel.state.value.pendingBulk)
        assertEquals(2, pending.preview.sharedSkipped)
        assertEquals(4, pending.preview.changed)
        assertEquals(6, core.codes().size)
        viewModel.confirmBulk()
        main.settle()
        assertEquals(setOf(SLACK, AWS), core.codes().map { it.label }.toSet())
        assertEquals(4, viewModel.state.value.bulkResult?.done)
        assertEquals(2, viewModel.state.value.bulkResult?.skipped)
        assertNull(viewModel.state.value.pendingBulk)
    }

    @Test
    fun cancellingBulkDeleteKeepsEveryCode() {
        val core = unlockedFakeCore()
        val viewModel = viewModelOver(core)
        viewModel.requestBulk(BulkAction.DELETE, ids = listOf(core.code(GOOGLE).id))
        main.settle()
        assertNotNull(viewModel.state.value.pendingBulk)
        viewModel.cancelBulk()
        assertNull(viewModel.state.value.pendingBulk)
        assertEquals(3, core.codes().size)
    }

    @Test
    fun sharedCodesOfferNoDelete() {
        val core = unlockedFakeCore(FakeScenario.ORGANIZATION)
        val viewModel = viewModelOver(core)
        val rows = viewModel.state.value.rows.associateBy { it.code.label }
        assertFalse(CardAction.DELETE in rows.getValue(SLACK).actions)
        assertTrue(CardAction.DELETE in rows.getValue(GOOGLE).actions)
        assertTrue(CardAction.ASSIGN_PHONES in rows.getValue(GOOGLE).actions)
    }

    @Test
    fun localVaultOffersNoPhoneAssignment() {
        val viewModel = viewModelOver(unlockedFakeCore())
        viewModel.state.value.rows.forEach { assertFalse(CardAction.ASSIGN_PHONES in it.actions) }
    }

    @Test
    fun reachingThePlanLimitIsReported() {
        val viewModel = viewModelOver(unlockedFakeCore(FakeScenario.QUOTA_REACHED))
        assertTrue(viewModel.state.value.atCodeLimit)
        assertEquals(0, viewModel.state.value.quota?.left)
    }

    @Test
    fun belowThePlanLimitIsNotReported() {
        val linked = viewModelOver(unlockedFakeCore(FakeScenario.LINKED))
        assertFalse(linked.state.value.atCodeLimit)
        assertNotNull(linked.state.value.quota)
        val local = viewModelOver(unlockedFakeCore())
        assertFalse(local.state.value.atCodeLimit)
        assertNull(local.state.value.quota)
    }

    @Test
    fun hidingCollectionsRemovesThemAndLeavesTheirFilter() {
        val core = unlockedFakeCore(FakeScenario.ORGANIZATION)
        val viewModel = viewModelOver(core)
        viewModel.selectFilter(CodesFilter.InCollection(core.code(SLACK).collectionIds.single()))
        main.settle()
        viewModel.setCollectionsHidden(true)
        main.settle()
        assertTrue(viewModel.state.value.collectionsHidden)
        assertEquals(emptyList<Any>(), viewModel.state.value.collections)
        assertEquals(CodesFilter.All, viewModel.state.value.filter)
        assertTrue(viewModel.state.value.rows.all { it.collectionNames.isEmpty() })
    }

    @Test
    fun theOnlySelectedCodeIsOfferedWithItsCurrentDigits() {
        val core = unlockedFakeCore()
        val viewModel = viewModelOver(core)
        val github = core.code(GITHUB)
        viewModel.startSelecting(github.id)
        main.settle()
        val selected = requireNotNull(viewModel.state.value.selectedCode)
        assertEquals(github, selected.code)
        assertEquals(viewModel.state.value.rows.single { it.code.id == github.id }.value, selected.value)
        assertEquals(github.digits, selected.value?.current?.length)
    }

    @Test
    fun noSingleCodeIsOfferedForNoneOrSeveralSelectedCodes() {
        val core = unlockedFakeCore()
        val viewModel = viewModelOver(core)
        val github = core.code(GITHUB).id
        viewModel.startSelecting(github)
        main.settle()
        assertNotNull(viewModel.state.value.selectedCode)
        viewModel.toggleSelected(github)
        main.settle()
        assertTrue(viewModel.state.value.selecting)
        assertEquals(emptySet<String>(), viewModel.state.value.selected)
        assertNull(viewModel.state.value.selectedCode)
        viewModel.toggleSelected(github)
        viewModel.toggleSelected(core.code(GOOGLE).id)
        main.settle()
        assertNull(viewModel.state.value.selectedCode)
        viewModel.stopSelecting()
        main.settle()
        assertNull(viewModel.state.value.selectedCode)
    }

    @Test
    fun theSelectedCodeStaysOfferedWhenSearchOrAFolderHidesItsRow() {
        val core = unlockedFakeCore()
        val viewModel = viewModelOver(core)
        val google = core.code(GOOGLE)
        viewModel.startSelecting(google.id)
        viewModel.onQueryChange(GITHUB)
        assertEquals(listOf(GITHUB), viewModel.labels())
        assertEquals(google, viewModel.state.value.selectedCode?.code)
        viewModel.onQueryChange("")
        viewModel.selectFilter(CodesFilter.InFolder(viewModel.state.value.folders.single { it.name == WORK }.id))
        assertEquals(listOf(GITHUB), viewModel.labels())
        assertEquals(google, viewModel.state.value.selectedCode?.code)
        assertNotNull(viewModel.state.value.selectedCode?.value)
    }

    @Test
    fun theSelectedCodeFollowsLaterChangesToItsRecord() {
        val core = unlockedFakeCore()
        val viewModel = viewModelOver(core)
        val github = core.code(GITHUB)
        viewModel.startSelecting(github.id)
        blocking {
            core.updateCode(
                github.id,
                CodeDraft(RENAMED, github.account, secret = "", github.algorithm, github.digits, github.period, github.logo, github.folderIds),
            )
        }
        main.settle()
        assertEquals(RENAMED, viewModel.state.value.selectedCode?.code?.label)
    }

    @Test
    fun aSelectedCodeThatDisappearsIsNoLongerOffered() {
        val core = unlockedFakeCore()
        val viewModel = viewModelOver(core)
        val github = core.code(GITHUB)
        viewModel.startSelecting(github.id)
        blocking { core.deleteCode(github.id) }
        main.settle()
        assertNull(viewModel.state.value.selectedCode)
        assertEquals(emptySet<String>(), viewModel.state.value.selected)
        assertTrue(viewModel.state.value.selecting)
    }

    @Test
    fun codesLockedByTheOrganizationOfferNoSelectedCode() {
        val core = unlockedFakeCore(FakeScenario.ORGANIZATION)
        val viewModel = viewModelOver(core)
        viewModel.startSelecting(core.code(GOOGLE).id)
        main.settle()
        assertNotNull(viewModel.state.value.selectedCode)
        core.applyScenario(FakeScenario.GRACE_EXPIRED)
        main.settle()
        assertEquals(CodesLock.NEEDS_CONNECTION, viewModel.state.value.codesLock)
        assertNull(viewModel.state.value.selectedCode)
    }

    @Test
    fun theSelectedCodeHasNoDigitsUntilTheFirstOnesArrive() {
        val core = unlockedFakeCore()
        core.codeValuesWithheld = true
        val viewModel = viewModelOver(core)
        viewModel.startSelecting(core.code(GITHUB).id)
        main.settle()
        val selected = requireNotNull(viewModel.state.value.selectedCode)
        assertEquals(GITHUB, selected.code.label)
        assertNull(selected.value)
    }

    @Test
    fun lockedByPolicyShowsNoCodes() {
        val viewModel = viewModelOver(unlockedFakeCore(FakeScenario.GRACE_EXPIRED))
        assertEquals(emptyList<String>(), viewModel.labels())
        assertEquals(CodesLock.NEEDS_CONNECTION, viewModel.state.value.codesLock)
    }

    private companion object {
        const val LOCAL_ONLY = "Router"
        const val NOW = 1_800_000_000_000L
        const val GOOGLE = "Google"
        const val GITHUB = "GitHub"
        const val BANK = "Example Bank"
        const val SLACK = "Slack"
        const val AWS = "AWS"
        const val WORK = "Work"
        const val PERSONAL = "Personal"
        const val RENAMED = "GitHub Enterprise"
    }
}

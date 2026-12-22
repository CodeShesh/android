package net.shesh.android.ui.codes

import android.os.Looper
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import net.shesh.android.MainActivity
import net.shesh.android.R
import net.shesh.android.TestSheshApplication
import net.shesh.android.core.AnalyticsEvent
import net.shesh.android.core.Code
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.MASTER_PASSWORD
import org.junit.Rule
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@Config(qualifiers = "w360dp-h800dp")
abstract class CodesAppTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app: TestSheshApplication get() = compose.activity.application as TestSheshApplication

    protected val core: FakeCore get() = app.fakeCore

    protected fun text(@StringRes id: Int, vararg args: Any): String = compose.activity.getString(id, *args)

    protected fun plural(@PluralsRes id: Int, count: Int): String = compose.activity.resources.getQuantityString(id, count, count)

    protected fun open(scenario: FakeScenario) {
        runBlocking { core.createVault(MASTER_PASSWORD) }
        core.applyScenario(scenario)
        compose.waitForIdle()
    }

    protected fun row(label: String): SemanticsNodeInteraction =
        compose.onNode(hasContentDescription(label, substring = true) and hasClickAction())

    protected fun barAction(@StringRes id: Int): SemanticsNodeInteraction =
        compose.onNode(hasText(text(id)) and isButton and !hasAnyAncestor(isDialog()))

    protected fun dialogButton(@StringRes id: Int): SemanticsNodeInteraction =
        compose.onNode(hasText(text(id)) and hasClickAction() and hasAnyAncestor(isDialog()))

    protected fun selectionTitle(count: Int): SemanticsNodeInteraction =
        compose.onNode(hasText(plural(R.plurals.codes_bulk_selected, count)) and isHeading())

    protected fun tabBar(): SemanticsNodeInteraction = compose.onNode(hasText(text(R.string.nav_account)) and isSelectable())

    protected fun SemanticsNodeInteraction.press() {
        performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    protected fun longPress(label: String) {
        row(label).performSemanticsAction(SemanticsActions.OnLongClick)
        compose.waitForIdle()
    }

    protected fun search(query: String) {
        compose.onNode(hasSetTextAction()).performSemanticsAction(SemanticsActions.SetText) { it(AnnotatedString(query)) }
        compose.waitForIdle()
    }

    protected fun goBack() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    protected fun passOneTick() {
        shadowOf(Looper.getMainLooper()).idleFor(CodesViewModel.TICK_MILLIS, TimeUnit.MILLISECONDS)
        compose.waitForIdle()
    }

    protected fun barActions(): List<String> {
        val barTop = barAction(R.string.codes_bulk_delete).fetchSemanticsNode().boundsInRoot.top
        return compose.onAllNodes(isButton and hasClickAction()).fetchSemanticsNodes()
            .filter { it.boundsInRoot.top == barTop }
            .sortedBy { it.boundsInRoot.left }
            .map { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString("") { it.text } }
    }

    protected fun clipboardText(): String? = app.container.clipboard.readText()

    protected fun recentDigitsOf(code: Code): Set<String> {
        val now = System.currentTimeMillis()
        return setOf(now - code.period * MILLIS_PER_SECOND, now).map { core.codeValuesAt(it).getValue(code.id).current }.toSet()
    }

    protected fun copiesCounted(): Int = core.tracked.count { it.first == AnalyticsEvent.CODE_COPIED }

    protected companion object {
        const val GOOGLE = "Google"
        const val GITHUB = "GitHub"
        const val BANK = "Example Bank"
        const val ROUTER = "Router"
        const val SLACK = "Slack"
        const val ORGANIZATION = "Acme"
        const val MILLIS_PER_SECOND = 1000L
        val isButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    }
}

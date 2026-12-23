package net.shesh.android.ui.settings

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction

private fun SemanticsNode.firstText(): String = config[SemanticsProperties.Text].first().text

fun SemanticsNodeInteractionsProvider.settingRowsByGroup(): List<List<String>> {
    val rows = onAllNodes(hasClickAction() and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().sortedBy { it.positionInRoot.y }
    val groups = mutableListOf<MutableList<String>>()
    var previousBottom: Float? = null
    rows.forEach { row ->
        if (row.positionInRoot.y != previousBottom) groups += mutableListOf<String>()
        groups.last() += row.firstText()
        previousBottom = row.positionInRoot.y + row.size.height
    }
    return groups
}

fun SemanticsNodeInteractionsProvider.lowestTextOnThePage(): String =
    onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes().maxBy { it.positionInRoot.y }.firstText()

package net.shesh.android.ui.transfer

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.shesh.android.R
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.support.unlockedFakeCore
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExportScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun show(scenario: FakeScenario): ExportViewModel {
        val vm = ExportViewModel(unlockedFakeCore(scenario))
        compose.setContent {
            val state by vm.state.collectAsState()
            SheshTheme(dark = false) {
                ExportScreen(
                    state = state,
                    actions = ExportActions(
                        onFormatChange = vm::onFormatChange,
                        onAcknowledgedChange = vm::onAcknowledgedChange,
                        onFilePasswordChange = vm::onFilePasswordChange,
                        onMasterPasswordChange = vm::onMasterPasswordChange,
                        onExportWithPassword = vm::exportWithPassword,
                        onExportWithShortcut = {},
                        onDismissSaved = vm::clearSaved,
                        onBack = {},
                    ),
                )
            }
        }
        return vm
    }

    @Test
    fun anAccountThatIsNotActiveIsTheReasonShownWhenTheServerDeniedIt() {
        val vm = show(FakeScenario.DENIED)

        compose.onNodeWithText(context.getString(R.string.codes_locked_denied_title)).assertExists()
        compose.onNodeWithText(context.getString(R.string.error_server_check_required_by_org)).assertDoesNotExist()
        assertFalse(vm.state.value.canExport)
    }

    @Test
    fun aMissingServerCheckIsTheReasonShownWhenTheGraceTimeRanOut() {
        val vm = show(FakeScenario.GRACE_EXPIRED)

        compose.onNodeWithText(context.getString(R.string.error_server_check_required_by_org)).assertExists()
        compose.onNodeWithText(context.getString(R.string.codes_locked_denied_title)).assertDoesNotExist()
        assertFalse(vm.state.value.canExport)
    }
}

package net.shesh.android.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.shesh.android.core.AppWall
import net.shesh.android.core.SheshCore
import net.shesh.android.core.VaultState
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeScenario
import net.shesh.android.crash.CrashReports
import net.shesh.android.settings.AppPreferences
import net.shesh.android.settings.CrashConsent
import net.shesh.android.settings.LanguageController
import net.shesh.android.settings.ThemeChoice

data class AppUiState(
    val vaultState: VaultState = VaultState.NO_VAULT,
    val linked: Boolean = false,
    val wall: AppWall = AppWall.NONE,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val askCrashConsent: Boolean = false,
)

class AppViewModel(
    private val core: SheshCore,
    private val crashReports: CrashReports,
    private val preferences: AppPreferences,
    private val language: LanguageController,
    private val fake: FakeCore?,
) : ViewModel() {

    val state: StateFlow<AppUiState> = combine(
        core.vaultState,
        core.link,
        core.wall,
        preferences.theme,
        combine(crashReports.reportWaiting, preferences.crashConsent) { waiting, consent -> waiting to consent },
    ) { vault, link, wall, theme, (waiting, consent) ->
        AppUiState(
            vaultState = vault,
            linked = link != null,
            wall = wall,
            theme = theme,
            askCrashConsent = waiting && consent == CrashConsent.UNASKED,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState())

    init {
        viewModelScope.launch { core.link.collect { language.onAccountLanguage(it?.language) } }
        viewModelScope.launch {
            combine(crashReports.reportWaiting, preferences.crashConsent) { w, c -> w to c }.collect { (waiting, consent) ->
                if (!waiting) return@collect
                when (consent) {
                    CrashConsent.SEND -> crashReports.send()
                    CrashConsent.DONT_SEND -> crashReports.discard()
                    CrashConsent.UNASKED -> Unit
                }
            }
        }
    }

    val scenarios: List<FakeScenario> = if (fake != null) FakeScenario.entries else emptyList()

    fun applyScenario(scenario: FakeScenario) = fake?.applyScenario(scenario)

    fun closeUpdateWall() {
        fake?.applyScenario(FakeScenario.LOCAL)
    }

    fun lock() = viewModelScope.launch { core.lock() }

    fun dismissWall() = viewModelScope.launch { core.dismissWall() }

    fun answerCrashConsent(send: Boolean) = preferences.setCrashConsent(if (send) CrashConsent.SEND else CrashConsent.DONT_SEND)
}

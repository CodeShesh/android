package net.shesh.android.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import net.shesh.android.core.LinkInfo
import net.shesh.android.core.PolicyStatus
import net.shesh.android.core.SecuritySettings
import net.shesh.android.core.SheshCore
import net.shesh.android.core.ShortcutState
import net.shesh.android.settings.AppPreferences
import net.shesh.android.settings.CrashConsent
import net.shesh.android.settings.LanguageChoice
import net.shesh.android.settings.LanguageController
import net.shesh.android.settings.ThemeChoice
import net.shesh.android.ui.app.launchCore

data class ChangePasswordUiState(
    val current: String = "",
    val new: String = "",
    val confirmation: String = "",
    val mismatch: Boolean = false,
    val done: Boolean = false,
)

data class SettingsUiState(
    val security: SecuritySettings? = null,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val language: LanguageChoice = LanguageChoice.FOLLOW_ACCOUNT,
    val analyticsEnabled: Boolean = true,
    val crashConsent: CrashConsent = CrashConsent.UNASKED,
    val shortcut: ShortcutState = ShortcutState.OFF,
    val shortcutExplainOpen: Boolean = false,
    val link: LinkInfo? = null,
    val policy: PolicyStatus? = null,
    val changePassword: ChangePasswordUiState = ChangePasswordUiState(),
    val appVersion: String = "",
    val installId: String = "",
    val busy: Boolean = false,
    val errorCode: String? = null,
)

class SettingsViewModel(
    private val core: SheshCore,
    private val preferences: AppPreferences,
    private val language: LanguageController,
    appVersion: String,
) : ViewModel() {
    private val local = MutableStateFlow(SettingsUiState(appVersion = appVersion, installId = core.installId()))

    val state: StateFlow<SettingsUiState> = combine(
        local,
        combine(preferences.theme, language.choice, preferences.crashConsent) { t, l, c -> Triple(t, l, c) },
        combine(core.analyticsEnabled, core.shortcut) { a, s -> a to s },
        core.link,
        core.policy,
    ) { ui, (theme, lang, crash), (analytics, shortcut), link, policy ->
        ui.copy(
            theme = theme,
            language = lang,
            crashConsent = crash,
            analyticsEnabled = analytics,
            shortcut = shortcut,
            link = link,
            policy = policy,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, local.value)

    fun load() = launchCore(::setBusy, ::setError) {
        val security = core.securitySettings()
        local.update { it.copy(security = security) }
    }

    fun setTheme(choice: ThemeChoice) = preferences.setTheme(choice)
    fun setLanguage(choice: LanguageChoice) = language.select(choice)
    fun setAnalytics(enabled: Boolean) = launchCore(::setBusy, ::setError) { core.setAnalyticsEnabled(enabled) }
    fun setCrashReports(enabled: Boolean) = preferences.setCrashConsent(if (enabled) CrashConsent.SEND else CrashConsent.DONT_SEND)

    fun setAutoLock(minutes: Int?) = launchCore(::setBusy, ::setError) {
        core.setAutoLock(minutes)
        local.update { it.copy(security = core.securitySettings()) }
    }

    fun setClipboardClear(seconds: Int?) = launchCore(::setBusy, ::setError) {
        core.setClipboardClear(seconds)
        local.update { it.copy(security = core.securitySettings()) }
    }

    fun requestShortcut(enabled: Boolean) {
        if (enabled) local.update { it.copy(shortcutExplainOpen = true) } else applyShortcut(false)
    }
    fun cancelShortcut() = local.update { it.copy(shortcutExplainOpen = false) }
    fun confirmShortcut() {
        local.update { it.copy(shortcutExplainOpen = false) }
        applyShortcut(true)
    }

    fun onCurrentPasswordChange(value: String) = updatePassword { it.copy(current = value) }
    fun onNewPasswordChange(value: String) = updatePassword { it.copy(new = value, mismatch = false) }
    fun onConfirmPasswordChange(value: String) = updatePassword { it.copy(confirmation = value, mismatch = false) }
    fun changePassword() {
        val form = local.value.changePassword
        if (form.new != form.confirmation) return updatePassword { it.copy(mismatch = true) }
        launchCore(::setBusy, ::setError) {
            core.changeMasterPassword(form.current, form.new)
            updatePassword { ChangePasswordUiState(done = true) }
        }
    }
    fun resetChangePassword() = updatePassword { ChangePasswordUiState() }

    fun clearError() = local.update { it.copy(errorCode = null) }

    private fun applyShortcut(enabled: Boolean) = launchCore(::setBusy, ::setError) { core.setShortcutEnabled(enabled) }
    private fun updatePassword(change: (ChangePasswordUiState) -> ChangePasswordUiState) {
        local.update { it.copy(changePassword = change(it.changePassword), errorCode = null) }
    }
    private fun setBusy(busy: Boolean) = local.update { it.copy(busy = busy) }
    private fun setError(code: String) = local.update { it.copy(errorCode = code) }
}

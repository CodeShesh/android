package net.shesh.android.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeChoice { SYSTEM, LIGHT, DARK }

enum class CrashConsent { UNASKED, SEND, DONT_SEND }

const val DEFAULT_CLIPBOARD_CLEAR_SECONDS = 30

class AppPreferences(private val prefs: SharedPreferences) {

    constructor(context: Context) : this(context.getSharedPreferences(FILE, Context.MODE_PRIVATE))

    private val _theme = MutableStateFlow(readTheme())
    val theme: StateFlow<ThemeChoice> = _theme.asStateFlow()

    private val _crashConsent = MutableStateFlow(readConsent())
    val crashConsent: StateFlow<CrashConsent> = _crashConsent.asStateFlow()

    private val _hiddenCollectionAccounts = MutableStateFlow(prefs.getStringSet(KEY_HIDE_COLLECTIONS, emptySet()).orEmpty())
    val hiddenCollectionAccounts: StateFlow<Set<String>> = _hiddenCollectionAccounts.asStateFlow()

    private val _clipboardClearSeconds = MutableStateFlow(readClipboardClear())
    val clipboardClearSeconds: StateFlow<Int?> = _clipboardClearSeconds.asStateFlow()

    private val _allowScreenCapture = MutableStateFlow(prefs.getBoolean(KEY_ALLOW_SCREEN_CAPTURE, false))
    val allowScreenCapture: StateFlow<Boolean> = _allowScreenCapture.asStateFlow()

    var followAccountLanguage: Boolean
        get() = prefs.getBoolean(KEY_FOLLOW_ACCOUNT_LANGUAGE, true)
        set(value) = prefs.edit { putBoolean(KEY_FOLLOW_ACCOUNT_LANGUAGE, value) }

    var linkedServerUrl: String?
        get() = prefs.getString(KEY_LINKED_SERVER_URL, null)
        set(value) = prefs.edit { if (value == null) remove(KEY_LINKED_SERVER_URL) else putString(KEY_LINKED_SERVER_URL, value) }

    var lastAppliedLocale: String?
        get() = prefs.getString(KEY_LAST_APPLIED_LOCALE, null)
        set(value) = prefs.edit { putString(KEY_LAST_APPLIED_LOCALE, value) }

    fun setTheme(choice: ThemeChoice) {
        prefs.edit { putString(KEY_THEME, choice.name) }
        _theme.value = choice
    }

    fun setCrashConsent(consent: CrashConsent) {
        prefs.edit { putString(KEY_CRASH_CONSENT, consent.name) }
        _crashConsent.value = consent
    }

    fun setClipboardClear(seconds: Int?) {
        prefs.edit { putInt(KEY_CLIPBOARD_CLEAR, seconds ?: CLIPBOARD_CLEAR_NEVER) }
        _clipboardClearSeconds.value = seconds
    }

    fun setAllowScreenCapture(allow: Boolean): Boolean {
        val saved = prefs.edit().putBoolean(KEY_ALLOW_SCREEN_CAPTURE, allow).commit()
        if (!saved) prefs.edit { putBoolean(KEY_ALLOW_SCREEN_CAPTURE, false) }
        _allowScreenCapture.value = allow && saved
        return saved
    }

    fun setCollectionsHidden(account: String, hidden: Boolean) {
        val updated = if (hidden) _hiddenCollectionAccounts.value + account else _hiddenCollectionAccounts.value - account
        prefs.edit { putStringSet(KEY_HIDE_COLLECTIONS, updated) }
        _hiddenCollectionAccounts.value = updated
    }

    private fun readTheme(): ThemeChoice =
        prefs.getString(KEY_THEME, null)?.let { runCatching { ThemeChoice.valueOf(it) }.getOrNull() } ?: ThemeChoice.SYSTEM

    private fun readClipboardClear(): Int? =
        prefs.getInt(KEY_CLIPBOARD_CLEAR, DEFAULT_CLIPBOARD_CLEAR_SECONDS).takeIf { it > 0 }

    private fun readConsent(): CrashConsent =
        prefs.getString(KEY_CRASH_CONSENT, null)?.let { runCatching { CrashConsent.valueOf(it) }.getOrNull() } ?: CrashConsent.UNASKED

    private companion object {
        const val FILE = "app_preferences"
        const val KEY_THEME = "theme"
        const val KEY_CRASH_CONSENT = "crash_consent"
        const val KEY_FOLLOW_ACCOUNT_LANGUAGE = "follow_account_language"
        const val KEY_LAST_APPLIED_LOCALE = "last_applied_locale"
        const val KEY_LINKED_SERVER_URL = "linked_server_url"
        const val KEY_HIDE_COLLECTIONS = "hide_collections"
        const val KEY_CLIPBOARD_CLEAR = "clipboard_clear_seconds"
        const val KEY_ALLOW_SCREEN_CAPTURE = "allow_screen_capture"
        const val CLIPBOARD_CLEAR_NEVER = 0
    }
}

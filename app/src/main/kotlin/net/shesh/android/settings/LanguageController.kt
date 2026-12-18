package net.shesh.android.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LanguageChoice(val tag: String?) {
    FOLLOW_ACCOUNT(null),
    HEBREW(TAG_HEBREW),
    ENGLISH(TAG_ENGLISH),
}

interface AppLocales {
    fun current(): String
    fun effective(): String
    fun apply(tag: String)
}

class LanguageController(
    private val prefs: AppPreferences,
    private val locales: AppLocales,
) {
    private val _choice = MutableStateFlow(readChoice())
    val choice: StateFlow<LanguageChoice> = _choice.asStateFlow()

    private var accountLanguage: String? = null

    fun onStart() {
        val current = locales.current()
        val applied = prefs.lastAppliedLocale ?: SYSTEM
        if (normalize(current) != normalize(applied)) {
            prefs.followAccountLanguage = false
            prefs.lastAppliedLocale = current
            _choice.value = readChoice()
        }
    }

    fun onAccountLanguage(language: String?) {
        accountLanguage = language?.let(::normalize)
        if (prefs.followAccountLanguage) applyTag(accountLanguage ?: SYSTEM)
    }

    fun select(choice: LanguageChoice) {
        prefs.followAccountLanguage = choice == LanguageChoice.FOLLOW_ACCOUNT
        applyTag(choice.tag ?: accountLanguage ?: SYSTEM)
        _choice.value = choice
    }

    private fun applyTag(tag: String) {
        prefs.lastAppliedLocale = tag
        if (normalize(locales.current()) != normalize(tag)) locales.apply(tag)
    }

    private fun readChoice(): LanguageChoice = when {
        prefs.followAccountLanguage -> LanguageChoice.FOLLOW_ACCOUNT
        normalize(prefs.lastAppliedLocale.orEmpty()) == TAG_HEBREW -> LanguageChoice.HEBREW
        normalize(prefs.lastAppliedLocale.orEmpty()) == TAG_ENGLISH -> LanguageChoice.ENGLISH
        normalize(locales.effective()) == TAG_HEBREW -> LanguageChoice.HEBREW
        else -> LanguageChoice.ENGLISH
    }

    companion object {
        const val SYSTEM = ""
        fun normalize(tag: String): String = when (tag.substringBefore('-').lowercase()) {
            TAG_HEBREW, LEGACY_HEBREW -> TAG_HEBREW
            TAG_ENGLISH -> TAG_ENGLISH
            else -> tag
        }
    }
}

private const val TAG_HEBREW = "he"
private const val LEGACY_HEBREW = "iw"
private const val TAG_ENGLISH = "en"

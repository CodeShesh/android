package net.shesh.android.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

class AppCompatLocales : AppLocales {
    override fun current(): String = AppCompatDelegate.getApplicationLocales().toLanguageTags()

    override fun apply(tag: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }
}

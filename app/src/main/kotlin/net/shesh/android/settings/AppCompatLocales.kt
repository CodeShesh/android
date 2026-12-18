package net.shesh.android.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

class AppCompatLocales : AppLocales {
    override fun current(): String = AppCompatDelegate.getApplicationLocales().toLanguageTags()

    override fun effective(): String = current().ifEmpty { Locale.getDefault().language }

    override fun apply(tag: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }
}

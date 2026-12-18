package net.shesh.android.support

import net.shesh.android.settings.AppLocales

class RecordingLocales(var currentTag: String = "", var systemTag: String = "en") : AppLocales {
    val applied = mutableListOf<String>()

    override fun current(): String = currentTag

    override fun effective(): String = currentTag.ifEmpty { systemTag }

    override fun apply(tag: String) {
        applied += tag
        currentTag = tag
    }
}

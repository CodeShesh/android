package net.shesh.android.ui.app

import net.shesh.android.core.ImportPreview
import net.shesh.android.core.OtpLink

class CodeHandoff {
    sealed interface Item {
        class Link(val text: String) : Item
        class Fields(val link: OtpLink) : Item
        class Several(val preview: ImportPreview) : Item
    }

    @Volatile private var item: Item? = null

    fun put(value: Item) {
        item = value
    }

    fun take(): Item? = item.also { item = null }

    fun clear() {
        item = null
    }
}

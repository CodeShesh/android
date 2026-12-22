package net.shesh.android.navigation

object Routes {
    const val CODES = "codes"
    const val PHONES = "phones"
    const val ACCOUNT = "account"
    const val CONNECT = "connect"
    const val SCAN = "scan"
    const val EDIT = "edit"
    const val ARG_CODE_ID = "codeId"
    const val EDIT_PATTERN = "edit?codeId={codeId}"
    const val FOLDERS = "folders"
    const val IMPORT = "import"
    const val EXPORT = "export"
    const val SETTINGS = "settings"
    const val ARG_TOPIC = "topic"
    const val SETTINGS_TOPIC_PATTERN = "settings/{topic}"
    const val CHANGE_PASSWORD = "change-password"
    const val POLICY = "policy"
    const val ABOUT = "about"
    const val LICENCES = "licences"

    fun edit(codeId: String? = null): String = EDIT + "?" + ARG_CODE_ID + "=" + codeId.orEmpty()

    fun settingsTopic(topic: String): String = SETTINGS + "/" + topic
}

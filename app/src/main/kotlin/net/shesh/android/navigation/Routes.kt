package net.shesh.android.navigation

object Routes {
    const val CODES = "codes"
    const val PHONES = "phones"
    const val ACCOUNT = "account"
    const val CONNECT = "connect"
    const val ADD = "add"
    const val SCAN = "scan"
    const val EDIT = "edit"
    const val ARG_CODE_ID = "codeId"
    const val ARG_LINK = "link"
    const val EDIT_PATTERN = "edit?codeId={codeId}&link={link}"
    const val FOLDERS = "folders"
    const val IMPORT = "import"
    const val EXPORT = "export"
    const val SETTINGS = "settings"
    const val CHANGE_PASSWORD = "change-password"
    const val POLICY = "policy"
    const val ABOUT = "about"

    fun edit(codeId: String? = null, link: String? = null): String = buildString {
        append(EDIT)
        append("?")
        append(ARG_CODE_ID).append("=").append(codeId.orEmpty())
        append("&")
        append(ARG_LINK).append("=").append(android.net.Uri.encode(link.orEmpty()))
    }
}

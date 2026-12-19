package net.shesh.android.core

enum class AnalyticsEvent(val key: String) {
    APP_OPENED("app_opened"),
    APP_LOCKED("app_locked"),
    VAULT_CREATED("vault_created"),
    ACCOUNT_LINKED("account_linked"),
    CODE_ADDED("code_added"),
    CODE_COPIED("code_copied"),
    CODES_IMPORTED("codes_imported"),
    QR_SCANNED("qr_scanned"),
    SYNC_COMPLETED("sync_completed"),
    ADD_CHOOSER_OPENED("add_chooser_opened"),
}

enum class AnalyticsScreen(val key: String) {
    FIRSTRUN("firstrun"),
    CONNECT("connect"),
    CREATE("create"),
    UNLOCK("unlock"),
    MAIN("main"),
    EDIT("edit"),
    SETTINGS("settings"),
    PHONES("phones"),
    ACCOUNT("account"),
}

object AnalyticsFields {
    const val COUNT = "count"
    const val PULLED = "pulled"
    const val PUSHED = "pushed"
    const val DELETED = "deleted"
}

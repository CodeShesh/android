package net.shesh.android.core.fake

data class FakeConditions(
    val linked: Boolean = false,
    val organization: Boolean = false,
    val graceExpired: Boolean = false,
    val denied: Boolean = false,
    val failClosed: Boolean = false,
    val forbidExport: Boolean = false,
    val autoLockCeilingMinutes: Int? = null,
    val updateRequired: Boolean = false,
    val unlinkedByServer: Boolean = false,
    val needsReauth: Boolean = false,
    val linkOutcome: LinkOutcome = LinkOutcome.APPROVED,
    val offline: Boolean = false,
    val syncErrorOnCode: Boolean = false,
    val quotaReached: Boolean = false,
    val phonesHoldChosenCodes: Boolean = false,
    val disconnect: DisconnectOutcome = DisconnectOutcome.SYNCED,
    val shortcutInvalidated: Boolean = false,
    val crashReportWaiting: Boolean = false,
    val revokeFails: Boolean = false,
)

enum class LinkOutcome { APPROVED, EXPIRED, ACCOUNT_MISMATCH, ACCOUNT_UNKNOWN, OFFLINE }

enum class DisconnectOutcome { SYNCED, PENDING_CHANGES, OFFLINE_UNKNOWN_KEPT, SERVER_UNREACHABLE, SAVE_FAILS }

enum class FakeScenario(val conditions: FakeConditions) {
    LOCAL(FakeConditions()),
    LINKED(FakeConditions(linked = true)),
    ORGANIZATION(FakeConditions(linked = true, organization = true)),
    ORGANIZATION_AUTOLOCK_7(FakeConditions(linked = true, organization = true, autoLockCeilingMinutes = 7)),
    ORGANIZATION_EXPORT_FORBIDDEN(FakeConditions(linked = true, organization = true, forbidExport = true)),
    GRACE_EXPIRED(FakeConditions(linked = true, organization = true, graceExpired = true)),
    DENIED(FakeConditions(linked = true, organization = true, denied = true)),
    FAIL_CLOSED(FakeConditions(linked = true, organization = true, failClosed = true)),
    UPDATE_REQUIRED(FakeConditions(linked = true, updateRequired = true)),
    UPDATE_REQUIRED_PENDING_CHANGES(FakeConditions(linked = true, updateRequired = true, disconnect = DisconnectOutcome.PENDING_CHANGES)),
    UPDATE_REQUIRED_SAVE_FAILS(FakeConditions(linked = true, updateRequired = true, disconnect = DisconnectOutcome.SAVE_FAILS)),
    UNLINKED_BY_SERVER(FakeConditions(linked = true, unlinkedByServer = true)),
    NEEDS_REAUTH(FakeConditions(linked = true, needsReauth = true)),
    LINK_EXPIRED(FakeConditions(linkOutcome = LinkOutcome.EXPIRED)),
    LINK_ACCOUNT_MISMATCH(FakeConditions(linkOutcome = LinkOutcome.ACCOUNT_MISMATCH)),
    LINK_OFFLINE(FakeConditions(linkOutcome = LinkOutcome.OFFLINE)),
    RELINK_ACCOUNT_UNKNOWN(FakeConditions(linked = true, needsReauth = true, linkOutcome = LinkOutcome.ACCOUNT_UNKNOWN)),
    OFFLINE(FakeConditions(linked = true, offline = true)),
    SYNC_ERROR_ON_CODE(FakeConditions(linked = true, syncErrorOnCode = true)),
    QUOTA_REACHED(FakeConditions(linked = true, quotaReached = true)),
    PHONES_HOLD_CHOSEN_CODES(FakeConditions(linked = true, phonesHoldChosenCodes = true)),
    DISCONNECT_PENDING_CHANGES(FakeConditions(linked = true, disconnect = DisconnectOutcome.PENDING_CHANGES)),
    DISCONNECT_OFFLINE(FakeConditions(linked = true, disconnect = DisconnectOutcome.OFFLINE_UNKNOWN_KEPT)),
    DISCONNECT_SERVER_UNREACHABLE(FakeConditions(linked = true, disconnect = DisconnectOutcome.SERVER_UNREACHABLE)),
    REVOKE_FAILS(FakeConditions(linked = true, revokeFails = true)),
    SHORTCUT_INVALIDATED(FakeConditions(shortcutInvalidated = true)),
    CRASH_REPORT_WAITING(FakeConditions(crashReportWaiting = true)),
}

package net.shesh.android.ui.settings

import androidx.annotation.StringRes
import net.shesh.android.R
import net.shesh.android.core.fake.FakeScenario

@StringRes
fun scenarioTitle(scenario: FakeScenario): Int = when (scenario) {
    FakeScenario.LOCAL -> R.string.scenario_local
    FakeScenario.LINKED -> R.string.scenario_linked
    FakeScenario.ORGANIZATION -> R.string.scenario_organization
    FakeScenario.ORGANIZATION_AUTOLOCK_7 -> R.string.scenario_organization_autolock_7
    FakeScenario.ORGANIZATION_EXPORT_FORBIDDEN -> R.string.scenario_organization_export_forbidden
    FakeScenario.GRACE_EXPIRED -> R.string.scenario_grace_expired
    FakeScenario.DENIED -> R.string.scenario_denied
    FakeScenario.FAIL_CLOSED -> R.string.scenario_fail_closed
    FakeScenario.REVOKED -> R.string.scenario_revoked
    FakeScenario.UPDATE_REQUIRED -> R.string.scenario_update_required
    FakeScenario.UNLINKED_BY_SERVER -> R.string.scenario_unlinked_by_server
    FakeScenario.NEEDS_REAUTH -> R.string.scenario_needs_reauth
    FakeScenario.LINK_EXPIRED -> R.string.scenario_link_expired
    FakeScenario.LINK_ACCOUNT_MISMATCH -> R.string.scenario_link_account_mismatch
    FakeScenario.LINK_OFFLINE -> R.string.scenario_link_offline
    FakeScenario.OFFLINE -> R.string.scenario_offline
    FakeScenario.SYNC_ERROR_ON_CODE -> R.string.scenario_sync_error_on_code
    FakeScenario.QUOTA_REACHED -> R.string.scenario_quota_reached
    FakeScenario.DISCONNECT_SYNC_FAILED -> R.string.scenario_disconnect_sync_failed
    FakeScenario.DISCONNECT_OFFLINE -> R.string.scenario_disconnect_offline
    FakeScenario.DISCONNECT_SERVER_UNREACHABLE -> R.string.scenario_disconnect_server_unreachable
    FakeScenario.REVOKE_FAILS -> R.string.scenario_revoke_fails
    FakeScenario.SHORTCUT_INVALIDATED -> R.string.scenario_shortcut_invalidated
    FakeScenario.CRASH_REPORT_WAITING -> R.string.scenario_crash_report_waiting
}

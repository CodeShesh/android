package net.shesh.android.ui.app

import androidx.annotation.StringRes
import net.shesh.android.R

object ErrorText {
    private val messages: Map<String, Int> = mapOf(
        "wrong_password" to R.string.error_wrong_password,
        "corrupt_vault" to R.string.error_corrupt_vault,
        "not_found" to R.string.error_not_found,
        "invalid_secret" to R.string.error_invalid_secret,
        "invalid_totp_period" to R.string.error_invalid_totp_period,
        "qr_decode_failed" to R.string.error_qr_decode_failed,
        "password_too_short" to R.string.error_password_too_short,
        "secret_required" to R.string.error_secret_required,
        "label_required" to R.string.error_label_required,
        "folder_name_empty" to R.string.error_folder_name_empty,
        "folder_name_too_long" to R.string.error_folder_name_too_long,
        "folder_name_taken" to R.string.error_folder_name_taken,
        "locked" to R.string.error_locked,
        "network_error" to R.string.error_network_error,
        "link_init_failed" to R.string.error_link_init_failed,
        "server_url_insecure" to R.string.error_server_url_insecure,
        "server_url_invalid" to R.string.error_server_url_invalid,
        "not_linked" to R.string.error_not_linked,
        "reauth_required" to R.string.error_reauth_required,
        "request_failed" to R.string.error_request_failed,
        "too_many_requests" to R.string.error_too_many_requests,
        "rate_limited" to R.string.error_rate_limited,
        "fetch_failed" to R.string.error_fetch_failed,
        "current_password_verification_failed" to R.string.error_current_password_verification_failed,
        "no_personal_code_for_phone" to R.string.error_no_personal_code_for_phone,
        "personal_code_length_invalid" to R.string.error_personal_code_length_invalid,
        "phone_disabled" to R.string.error_phone_disabled,
        "credential_limit_reached" to R.string.error_credential_limit_reached,
        "credential_read_only" to R.string.error_credential_read_only,
        "generic" to R.string.error_generic,
        "aegis_invalid_file" to R.string.error_aegis_invalid_file,
        "aegis_not_encrypted" to R.string.error_aegis_not_encrypted,
        "aegis_unsupported_version" to R.string.error_aegis_unsupported_version,
        "aegis_wrong_password" to R.string.error_aegis_wrong_password,
        "export_password_too_short" to R.string.error_export_password_too_short,
        "import_password_required" to R.string.error_import_password_required,
        "export_forbidden_by_org" to R.string.error_export_forbidden_by_org,
        "account_link_required_by_org" to R.string.error_account_link_required_by_org,
        "app_update_required" to R.string.error_app_update_required,
        "server_check_required_by_org" to R.string.error_server_check_required_by_org,
        "account_access_denied" to R.string.error_account_access_denied,
        "invalid_otpauth_link" to R.string.error_invalid_otpauth_link,
        "invalid_digits" to R.string.error_invalid_digits,
        "shortcut_unavailable" to R.string.error_shortcut_unavailable,
        "device_is_current" to R.string.error_device_is_current,
        "link_account_mismatch" to R.string.error_link_account_mismatch,
        "credential_in_trash" to R.string.error_credential_in_trash,
        "file_read_failed" to R.string.error_file_read_failed,
        "file_write_failed" to R.string.error_file_write_failed,
    )

    val knownCodes: Set<String> get() = messages.keys

    @StringRes
    fun of(code: String): Int = messages[code] ?: R.string.error_generic
}

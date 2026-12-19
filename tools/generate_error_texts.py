import json, sys, os
desk = sys.argv[1]; repo = sys.argv[2]
en = json.load(open(os.path.join(desk, 'en.json'), encoding='utf-8'))['errors']
he = json.load(open(os.path.join(desk, 'he.json'), encoding='utf-8'))['errors']
from_desktop = ['wrong_password','corrupt_vault','not_found','invalid_secret','invalid_totp_period','qr_decode_failed','password_too_short',
  'secret_required','label_required','folder_name_empty','folder_name_too_long','folder_name_taken','locked','network_error','link_init_failed',
  'server_url_insecure','server_url_invalid','not_linked','reauth_required','request_failed','too_many_requests','rate_limited','fetch_failed',
  'current_password_verification_failed','no_personal_code_for_phone','personal_code_length_invalid','phone_disabled','credential_limit_reached',
  'credential_read_only','generic','aegis_invalid_file','aegis_not_encrypted','aegis_unsupported_version','aegis_wrong_password',
  'export_password_too_short','import_password_required','export_forbidden_by_org','account_link_required_by_org','app_update_required',
  'server_check_required_by_org','account_access_denied','vault_exists','vault_not_found','io_error','kdf_error','crypto_error',
  'serialization_error','lock_error','no_pending_link','invalid_export_format']
new = {
 'invalid_otpauth_link': ("That link isn't a code setup link. It should start with otpauth://", "הקישור הזה אינו קישור להגדרת קוד. הוא צריך להתחיל ב-otpauth://"),
 'invalid_digits': ("A code can have 6, 7 or 8 digits", "קוד יכול להיות באורך 6, 7 או 8 ספרות"),
 'shortcut_unavailable': ("Unlocking with your fingerprint or screen lock isn't available. Use your vault password.", "פתיחה בטביעת אצבע או בנעילת המסך אינה זמינה. השתמשו בסיסמת הכספת."),
 'link_account_mismatch': ("The browser approved a different account than the one this phone is connected to. Nothing was changed. Sign in to the right account and try again.", "בדפדפן אושר חשבון אחר מזה שהטלפון מחובר אליו. לא שונה דבר. התחברו לחשבון הנכון ונסו שוב."),
 'credential_in_trash': ("This code is in the account's trash on the website. Restore it there, or delete it from this phone.", "הקוד הזה נמצא בסל המיחזור של החשבון באתר. שחזרו אותו שם, או מחקו אותו מהטלפון הזה."),
 'file_read_failed': ("Couldn't open that file. Try another one.", "לא הצלחנו לפתוח את הקובץ. נסו קובץ אחר."),
 'android_unlinked': ("The account was disconnected from the website. The synced codes were removed from this phone.", "החשבון נותק מהאתר. הקודים המסונכרנים הוסרו מהטלפון הזה."),
 'android_transport_key_required': ("This phone needs to be connected to the account again. Connect it from the Account tab.", "צריך לחבר את הטלפון הזה לחשבון מחדש. חברו אותו בלשונית החשבון."),
 'android_transport_token_stale': ("This phone's connection to the account was replaced. Connect it again from the Account tab.", "החיבור של הטלפון הזה לחשבון הוחלף. חברו אותו מחדש בלשונית החשבון."),
 'desktop_transport_token_stale': ("This phone's connection to the account was replaced. Connect it again from the Account tab.", "החיבור של הטלפון הזה לחשבון הוחלף. חברו אותו מחדש בלשונית החשבון."),
 'account_suspended': ("This account is suspended. Contact whoever manages your account.", "החשבון הזה מושעה. פנו למי שמנהל את החשבון שלכם."),
 'organization_suspended': ("Your organization is suspended, so its accounts cannot be used right now. Contact whoever manages your organization.", "הארגון שלכם מושעה, ולכן אי אפשר להשתמש כרגע בחשבונות שלו. פנו למי שמנהל את הארגון שלכם."),
 'cancelled': ("The request was stopped. Try again.", "הבקשה הופסקה. נסו שוב."),
 'config_fetch_failed': ("Couldn't load the app's settings from the server. Check your internet connection.", "לא הצלחנו לטעון מהשרת את הגדרות האפליקציה. בדקו את החיבור לאינטרנט."),
 'config_skipped': ("The server wasn't contacted this time. Try again in a moment.", "לא פנינו לשרת הפעם. נסו שוב בעוד רגע."),
 'link_transport_failed': ("The connection to the account couldn't be secured. Start connecting again.", "לא ניתן היה לאבטח את החיבור לחשבון. התחילו להתחבר מחדש."),
 'sync_transport_failed': ("The connection to the server couldn't be secured, so nothing was synced. Try again later.", "לא ניתן היה לאבטח את החיבור לשרת, ולכן לא סונכרן דבר. נסו שוב מאוחר יותר."),
 'sync_pull_failed': ("Couldn't get the latest codes from the server. The codes on this phone are unchanged. Try again later.", "לא הצלחנו לקבל מהשרת את הקודים העדכניים. הקודים בטלפון הזה לא השתנו. נסו שוב מאוחר יותר."),
 'folder_push_failed': ("Couldn't save some folder changes to the account. Try syncing again.", "לא הצלחנו לשמור בחשבון חלק משינויי התיקיות. נסו לסנכרן שוב."),
 'folder_delete_failed': ("Couldn't delete a folder from the account. Try syncing again.", "לא הצלחנו למחוק תיקייה מהחשבון. נסו לסנכרן שוב."),
 'cred_push_failed': ("Couldn't save some code changes to the account. Try syncing again.", "לא הצלחנו לשמור בחשבון חלק משינויי הקודים. נסו לסנכרן שוב."),
 'cred_delete_failed': ("Couldn't delete a code from the account. Try syncing again.", "לא הצלחנו למחוק קוד מהחשבון. נסו לסנכרן שוב."),
 'invalid_totp_algorithm': ("This code uses an algorithm Code Shesh doesn't support. It must be SHA1, SHA256 or SHA512.", "הקוד הזה משתמש באלגוריתם ש-Code Shesh אינו תומך בו. הוא צריך להיות SHA1, SHA256 או SHA512."),
 'invalid_totp_digits': ("A code can have 6, 7 or 8 digits", "קוד יכול להיות באורך 6, 7 או 8 ספרות"),
 'internal_error': ("Something went wrong inside the app. Try again, and if it happens again, restart the app.", "משהו השתבש בתוך האפליקציה. נסו שוב, ואם זה חוזר, הפעילו את האפליקציה מחדש."),
 'import_file_too_large': ("This file is larger than 10 MB. Choose a smaller file.", "הקובץ הזה גדול מ-10 MB. בחרו קובץ קטן יותר."),
 'image_too_large': ("This image is larger than 4096 pixels on a side. Use a smaller image.", "התמונה הזו גדולה מ-4096 פיקסלים באחד הצדדים. השתמשו בתמונה קטנה יותר."),
 'image_decode_failed': ("Couldn't read this image. Use a PNG, JPEG, WebP, BMP or GIF image.", "לא הצלחנו לקרוא את התמונה. השתמשו בתמונה מסוג PNG, JPEG, WebP, BMP או GIF."),
 'shortcut_unusable': ("Couldn't unlock with your fingerprint or screen lock. Use your vault password. You can turn this on again in Settings.", "לא ניתן היה לפתוח בטביעת אצבע או בנעילת המסך. השתמשו בסיסמת הכספת. אפשר להפעיל את האפשרות שוב בהגדרות."),
 'link_expired': ("The connection was declined or its link expired. Start connecting again.", "החיבור נדחה או שתוקף הקישור פג. התחילו להתחבר מחדש."),
 'link_in_progress': ("This phone is in the middle of connecting to an account. Finish connecting or cancel it, then try again.", "הטלפון הזה נמצא באמצע חיבור לחשבון. סיימו את החיבור או בטלו אותו, ואז נסו שוב."),
 'link_account_unknown': ("Couldn't identify the account for this connection. Start connecting again.", "לא הצלחנו לזהות את החשבון לחיבור הזה. התחילו להתחבר מחדש."),
 'operation_skipped': ("This action stopped because something else changed in the meantime. Try again.", "הפעולה הופסקה כי משהו אחר השתנה בינתיים. נסו שוב."),
 'shared_code_unavailable': ("This shared code isn't available on this phone right now. Sync and try again.", "הקוד המשותף הזה אינו זמין כרגע בטלפון הזה. סנכרנו ונסו שוב."),
 'unsupported_otp_type': ("This kind of code isn't supported. You can add only standard time-based (TOTP) codes, not HOTP or Steam codes.", "סוג הקוד הזה אינו נתמך. אפשר להוסיף רק קודים רגילים מבוססי זמן (TOTP), לא קודי HOTP או Steam."),
 'export_partial_file_left': ("Couldn't finish saving the file. A partial file may be left where you chose to save it, and a file you chose to replace may now be incomplete. Export again under a new name.", "לא הצלחנו לסיים לשמור את הקובץ. ייתכן שנשאר קובץ חלקי במקום שבחרתם, וקובץ שבחרתם להחליף עלול להיות עכשיו לא שלם. ייצאו שוב בשם חדש."),
 'setting_not_saved': ("Couldn't confirm that this setting was saved. Screen capture may be allowed the next time you open the app.", "לא ניתן לוודא שההגדרה נשמרה. ייתכן שצילום המסך יהיה מותר בפתיחה הבאה."),
 'session_expired': ('The connection to the account expired. Sign in on the website, then connect this phone again.', 'החיבור לחשבון פג. התחברו באתר, ואז חברו את הטלפון הזה מחדש.'),
 'android_transport_nonce_required': ("The server couldn't read this phone's secure request. Update the app and try again.", 'השרת לא הצליח לקרוא את הבקשה המאובטחת של הטלפון. עדכנו את האפליקציה ונסו שוב.'),
 'android_transport_required': ("The server couldn't read this phone's secure request. Update the app and try again.", 'השרת לא הצליח לקרוא את הבקשה המאובטחת של הטלפון. עדכנו את האפליקציה ונסו שוב.'),
 'android_transport_request_invalid': ("The server couldn't read this phone's secure request. Update the app and try again.", 'השרת לא הצליח לקרוא את הבקשה המאובטחת של הטלפון. עדכנו את האפליקציה ונסו שוב.'),
 'android_transport_replay': ('This request was already received. Try again.', 'הבקשה הזו כבר התקבלה. נסו שוב.'),
 'android_transport_replay_check_failed': ("The server couldn't check this request. Try again in a moment.", 'השרת לא הצליח לבדוק את הבקשה. נסו שוב בעוד רגע.'),
 'android_transport_encryption_failed': ("The server couldn't secure its answer. Try again later.", 'השרת לא הצליח לאבטח את התשובה שלו. נסו שוב מאוחר יותר.'),
 'invalid_android_transport_key': ("The server refused this phone's security key. Start connecting again.", 'השרת דחה את מפתח האבטחה של הטלפון. התחילו להתחבר מחדש.'),
 'not_authenticated': ("This phone's connection to the account is no longer valid. Connect it again from the Account tab.", 'החיבור של הטלפון הזה לחשבון כבר לא תקף. חברו אותו מחדש בלשונית החשבון.'),
 'invalid_token': ("This phone's connection to the account is no longer valid. Connect it again from the Account tab.", 'החיבור של הטלפון הזה לחשבון כבר לא תקף. חברו אותו מחדש בלשונית החשבון.'),
 'android_token_required': ("This phone's connection to the account is no longer valid. Connect it again from the Account tab.", 'החיבור של הטלפון הזה לחשבון כבר לא תקף. חברו אותו מחדש בלשונית החשבון.'),
 'crash_log_too_large': ('The crash report was too large to send.', 'דוח הקריסה גדול מדי לשליחה.'),
 'crash_store_failed': ("The server couldn't save the crash report. It will be sent again next time.", 'השרת לא הצליח לשמור את דוח הקריסה. הוא יישלח שוב בפעם הבאה.'),
 'android_sync_credential_unreadable': ("Some codes in the account couldn't be read on the server, so nothing was synced. Try again later.", 'חלק מהקודים בחשבון לא נקראו בשרת, ולכן לא סונכרן דבר. נסו שוב מאוחר יותר.'),
 'android_device_not_found': ('That device is no longer connected to the account.', 'המכשיר הזה כבר לא מחובר לחשבון.'),
 'device_not_found': ('That device is no longer connected to the account.', 'המכשיר הזה כבר לא מחובר לחשבון.'),
 'device_is_this_device': ("This is the phone you're using. To remove it, disconnect it from the Account tab.", 'זה הטלפון שבו אתם משתמשים. כדי להסיר אותו, נתקו אותו בלשונית החשבון.'),
 'vault_credential_label_read_only': ("You don't have permission to rename this organization code or change its logo.", 'אין לכם הרשאה לשנות את השם או הלוגו של קוד הארגון הזה.'),
 'vault_credential_read_only': ("You don't have permission to change this organization code.", 'אין לכם הרשאה לשנות את קוד הארגון הזה.'),
 'credential_not_found': ('This code is no longer in the account. Sync and try again.', 'הקוד הזה כבר לא נמצא בחשבון. סנכרנו ונסו שוב.'),
 'invalid_base32_secret': ("The secret key isn't valid. Check it and try again.", 'המפתח הסודי אינו תקין. בדקו אותו ונסו שוב.'),
 'not_allowed_to_share_vault_codes': ("You don't have permission to change your organization's shared codes.", 'אין לכם הרשאה לשנות את הקודים המשותפים של הארגון.'),
 'vault_entry_not_found': ('This organization code is no longer available. Sync and try again.', 'קוד הארגון הזה כבר לא זמין. סנכרנו ונסו שוב.'),
 'not_allowed_to_edit_collection': ("You don't have permission to edit codes in this collection.", 'אין לכם הרשאה לערוך קודים באוסף הזה.'),
 'org_vault_not_initialized': ("Your organization's shared codes aren't set up yet. Contact whoever manages your organization.", 'הקודים המשותפים של הארגון עדיין לא הוגדרו. פנו למי שמנהל את הארגון שלכם.'),
 'too_many_password_attempts': ('Too many password attempts. Wait 15 minutes and try again.', 'יותר מדי ניסיונות סיסמה. המתינו 15 דקות ונסו שוב.'),
 'personal_code_decrypt_error': ("Couldn't read the PIN of this phone number. Set a new PIN.", 'לא הצלחנו לקרוא את קוד ה-PIN של מספר הטלפון הזה. הגדירו PIN חדש.'),
 'invalid_credential_ids': ("Some of the chosen codes aren't valid. Refresh and try again.", 'חלק מהקודים שנבחרו אינם תקינים. רעננו ונסו שוב.'),
 'android_route_not_allowed': ("This action isn't available in the app. Use the website.", 'הפעולה הזו אינה זמינה באפליקציה. השתמשו באתר.'),
 'invalid_or_expired_link_android': ('The connection was declined or its link expired. Start connecting again.', 'החיבור נדחה או שתוקף הקישור פג. התחילו להתחבר מחדש.'),
 'no_active_android_connection': ("This phone isn't connected to the account. Connect it from the Account tab.", 'הטלפון הזה לא מחובר לחשבון. חברו אותו בלשונית החשבון.'),
 'server_unreachable': ("Couldn't reach the server. Check your internet connection.", 'לא הצלחנו להגיע לשרת. בדקו את החיבור לאינטרנט.'),
 'bad_server_answer': ("The server sent an answer the app couldn't read. Try again later.", 'השרת שלח תשובה שהאפליקציה לא הצליחה לקרוא. נסו שוב מאוחר יותר.'),
 'codes_locked': ("Your codes are locked right now, so this can't be done. The codes screen says why.", 'הקודים נעולים כרגע, ולכן אי אפשר לעשות את זה. מסך הקודים מסביר למה.'),
 'invalid_value': ("The account didn't accept a value in this change. Edit the code and try again.", 'החשבון לא קיבל את אחד הערכים בשינוי הזה. ערכו את הקוד ונסו שוב.'),
 'sync_in_progress': ('A sync is running right now. Try again in a moment.', 'סנכרון רץ כרגע. נסו שוב בעוד רגע.'),
 'analytics_send_failed': ("Usage data couldn't be sent. The app tries again later.", 'לא הצלחנו לשלוח את נתוני השימוש. האפליקציה תנסה שוב מאוחר יותר.'),
 'credential_not_synced': ("This code isn't on the account yet. Sync first, then try again.", 'הקוד הזה עוד לא בחשבון. סנכרנו קודם ונסו שוב.'),
 'analytics_rejected': ("The stats server didn't accept the usage data, so it was dropped.", 'שרת הסטטיסטיקה לא קיבל את נתוני השימוש, ולכן הם לא נשמרו.'),
}
app_side = ['account_suspended','desktop_transport_token_stale','internal_error','import_file_too_large','image_too_large','image_decode_failed','shortcut_unusable','export_partial_file_left','setting_not_saved']
phone_wording = {
 'request_failed': (None, "הבקשה נכשלה. נסו שוב."),
 'current_password_verification_failed': (None, "אימות הסיסמה נכשל. נסו שוב."),
 'credential_limit_reached': (None, "הגעתם למגבלת הקודים של התוכנית שלכם"),
 'generic': (None, "משהו השתבש. נסו שוב."),
 'export_forbidden_by_org': ("Your organization does not allow exporting codes from this phone.", "הארגון שלכם אינו מתיר ייצוא קודים מהטלפון הזה."),
 'account_link_required_by_org': ("Your organization requires this phone to stay connected to the account.", "הארגון שלכם מחייב שהטלפון הזה יישאר מחובר לחשבון."),
 'app_update_required': (None, "הארגון שלכם מחייב גרסה חדשה יותר של האפליקציה."),
 'server_check_required_by_org': (None, "הארגון שלכם מתיר להשתמש באפליקציה רק כל עוד היא מצליחה להגיע לשרת. התחברו לאינטרנט ונסו שוב. שום דבר לא נמחק."),
}
for k, (e, h) in phone_wording.items():
    if e: en[k] = e
    if h: he[k] = h
pairs = [(k, en[k], he[k]) for k in from_desktop] + [(k, v[0], v[1]) for k, v in new.items()]
codes = [p[0] for p in pairs]
duplicated = sorted({c for c in codes if codes.count(c) > 1})
if duplicated: raise SystemExit(f'codes with two texts: {duplicated}')
core_codes = open(os.path.join(repo, 'app/src/test/resources/core-error-codes.txt'), encoding='utf-8').read().split()
if not core_codes: raise SystemExit('core-error-codes.txt is empty')
missing = sorted(set(core_codes + app_side) - set(codes))
if missing: raise SystemExit(f'codes without a text: {missing}')
def esc(t):
    t = t.replace('\\','\\\\').replace("'", "\\'").replace('"','\\"').replace('&','&amp;').replace('<','&lt;')
    if t[:1] in '@?': t = '\\' + t
    return t
def name(k): return 'error_' + k
for lang, idx in (('values', 1), ('values-iw', 2)):
    d = os.path.join(repo, 'app/src/main/res', lang); os.makedirs(d, exist_ok=True)
    with open(os.path.join(d, 'errors.xml'), 'w', encoding='utf-8', newline='\n') as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n')
        for p in pairs: f.write(f'    <string name="{name(p[0])}">{esc(p[idx])}</string>\n')
        f.write('</resources>\n')
kt = os.path.join(repo, 'app/src/main/kotlin/net/shesh/android/ui/app/ErrorText.kt')
with open(kt, 'w', encoding='utf-8', newline='\n') as f:
    f.write('package net.shesh.android.ui.app\n\nimport androidx.annotation.StringRes\nimport net.shesh.android.R\n\nobject ErrorText {\n    private val messages: Map<String, Int> = mapOf(\n')
    for c in codes: f.write(f'        "{c}" to R.string.{name(c)},\n')
    f.write('    )\n\n    val knownCodes: Set<String> get() = messages.keys\n\n    @StringRes\n    fun of(code: String): Int = messages[code] ?: R.string.error_generic\n}\n')
print(len(codes))

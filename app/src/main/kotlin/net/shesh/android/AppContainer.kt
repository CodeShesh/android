package net.shesh.android

import android.content.Context
import android.os.Build
import android.os.SystemClock
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import net.shesh.android.core.SheshCore
import net.shesh.android.core.VaultState
import net.shesh.android.core.ffi.FfiCore
import net.shesh.android.core.ffi.OkHttpHost
import net.shesh.android.core.shortcut.KeystoreShortcutKeys
import net.shesh.android.crash.CrashReports
import net.shesh.android.crash.NoCrashReports
import net.shesh.android.security.AutoLock
import net.shesh.android.security.SensitiveClipboard
import net.shesh.android.security.SystemClipboard
import net.shesh.android.settings.AppCompatLocales
import net.shesh.android.settings.AppPreferences
import net.shesh.android.settings.LanguageController
import net.shesh.android.ui.app.CodeHandoff
import uniffi.shesh_core.ClientKind
import uniffi.shesh_core.DeviceInfo
import uniffi.shesh_core.HostConfig

class AppContainer(
    context: Context,
    val core: SheshCore,
    val crashReports: CrashReports = NoCrashReports,
    elapsedRealtime: () -> Long = SystemClock::elapsedRealtime,
) {
    val accountFeatures: Boolean = false
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val preferences = AppPreferences(context)
    val language = LanguageController(preferences, AppCompatLocales())
    val appVersion: String = versionName(context)
    val autoLock = AutoLock(core, scope, elapsedRealtime).also { it.start() }
    val handoff = CodeHandoff()
    val clipboard = SensitiveClipboard(SystemClipboard(context.applicationContext), scope, elapsedRealtime) { preferences.clipboardClearSeconds.value }

    init {
        scope.launch { core.vaultState.collect { if (it != VaultState.UNLOCKED) handoff.clear() } }
    }

    companion object {
        private const val SHORTCUT_FILE = "shortcut.bin"

        fun create(context: Context): AppContainer {
            val dataDir = context.noBackupFilesDir
            val config = HostConfig(
                client = ClientKind.ANDROID,
                dataDir = dataDir.absolutePath,
                appVersion = versionName(context),
                device = DeviceInfo(Build.MODEL, Build.VERSION.RELEASE, Build.SUPPORTED_ABIS.firstOrNull().orEmpty()),
            )
            val core = FfiCore(config, KeystoreShortcutKeys(File(dataDir, SHORTCUT_FILE)), OkHttpHost.client())
            return AppContainer(context, core)
        }

        private fun versionName(context: Context): String =
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
}

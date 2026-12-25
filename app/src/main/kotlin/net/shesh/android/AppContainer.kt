package net.shesh.android

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.SystemClock
import java.io.File
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.shesh.android.account.AccountSync
import net.shesh.android.core.SheshCore
import net.shesh.android.core.VaultState
import net.shesh.android.core.ffi.FfiCore
import net.shesh.android.core.ffi.OkHttpHost
import net.shesh.android.core.shortcut.KeystoreShortcutKeys
import net.shesh.android.crash.CrashDevice
import net.shesh.android.crash.CrashFile
import net.shesh.android.crash.CrashReports
import net.shesh.android.crash.FileCrashReports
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
    foreground: Flow<Boolean>,
    elapsedRealtime: () -> Long = SystemClock::elapsedRealtime,
) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val preferences = AppPreferences(context)
    val language = LanguageController(preferences, AppCompatLocales())
    val appVersion: String = versionName(context)
    val autoLock = AutoLock(core, scope, elapsedRealtime).also { it.start() }
    val handoff = CodeHandoff()
    val clipboard = SensitiveClipboard(SystemClipboard(context.applicationContext), scope, elapsedRealtime) { preferences.clipboardClearSeconds.value }
    private val appContext = context.applicationContext
    private val inFront = foreground.stateIn(scope, SharingStarted.Eagerly, false)
    val accountSync = AccountSync(core, scope, inFront).also { it.start() }

    init {
        scope.launch { sendUsageWhileOpen(core, inFront) }
        scope.launch { core.vaultState.collect { if (it != VaultState.UNLOCKED) handoff.clear() } }
        scope.launch {
            combine(core.vaultState, core.link) { vault, link -> vault to link }.collect { (vault, link) ->
                val url = link?.serverUrl
                if (vault == VaultState.UNLOCKED && preferences.linkedServerUrl != url) preferences.linkedServerUrl = url
            }
        }
    }

    fun deleteAppData(): Boolean = try {
        appContext.getSystemService(ActivityManager::class.java)?.clearApplicationUserData() == true
    } catch (_: SecurityException) {
        false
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
            val client = OkHttpHost.client()
            val core = FfiCore(config, KeystoreShortcutKeys(File(dataDir, SHORTCUT_FILE)), { OkHttpHost(client) })
            val crashReports = FileCrashReports(CrashFile(File(dataDir, FileCrashReports.FILE_NAME)), client)
            val foreground = ProcessLifecycleOwner.get().lifecycle.currentStateFlow.map { it.isAtLeast(Lifecycle.State.STARTED) }
            val container = AppContainer(context, core, crashReports, foreground)
            val device = CrashDevice(core::installId, versionName(context), "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})", Build.MODEL)
            crashReports.installHandler({ container.preferences.linkedServerUrl ?: FileCrashReports.BUILT_IN_SERVER }, device)
            return container
        }

        private fun versionName(context: Context): String =
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
}

internal suspend fun sendUsageWhileOpen(core: SheshCore, foreground: Flow<Boolean>) {
    var opened = false
    combine(foreground, core.vaultState) { front, vault -> front && vault != VaultState.LOCKED }
        .distinctUntilChanged()
        .filter { it }
        .collect {
            core.sendUsage(appOpened = !opened)
            opened = true
        }
}

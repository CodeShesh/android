package net.shesh.android

import android.content.Context
import net.shesh.android.core.SheshCore
import net.shesh.android.core.fake.FakeCore
import net.shesh.android.core.fake.FakeCrashReports
import net.shesh.android.crash.CrashReports
import net.shesh.android.settings.AppCompatLocales
import net.shesh.android.settings.AppPreferences
import net.shesh.android.settings.LanguageController

class AppContainer(context: Context) {
    val fakeCore = FakeCore()
    val core: SheshCore = fakeCore
    val crashReports: CrashReports = FakeCrashReports(fakeCore)
    val preferences = AppPreferences(context)
    val language = LanguageController(preferences, AppCompatLocales())
    val appVersion: String = BuildConfigValues.versionName(context)
}

private object BuildConfigValues {
    fun versionName(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
}

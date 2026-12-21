package net.shesh.android.packaging

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VersionTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
    private val version = File(VERSION_FILE).readText().trim()

    @Test
    fun theVersionNameIsTheVersionFile() {
        assertEquals(version, packageInfo.versionName)
    }

    @Test
    fun theVersionCodeGrowsWithEveryPartOfTheVersion() {
        val (major, minor, patch) = version.split('.').map(String::toLong)
        assertEquals(major * 1_000_000 + minor * 1_000 + patch, packageInfo.longVersionCode)
    }

    private companion object {
        const val VERSION_FILE = "../VERSION"
    }
}

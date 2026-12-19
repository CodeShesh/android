package net.shesh.android.packaging

import java.io.File
import java.util.zip.ZipFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkContentsTest {
    private val apks: List<File> = System.getProperty(APK_DIRS_PROPERTY).orEmpty()
        .split(File.pathSeparatorChar)
        .filter { it.isNotBlank() }
        .flatMap { dir -> File(dir).listFiles { file -> file.extension == APK_EXTENSION }.orEmpty().toList() }

    @Test
    fun theDebugAndTheReleaseApkAreChecked() {
        assertEquals(2, apks.size)
    }

    @Test
    fun everyApkCarriesTheCoreForExactlyTheTwoSupportedAbis() {
        apks.forEach { apk ->
            val libraries = entries(apk).filter { it.startsWith(LIB_PREFIX) }.map { it.removePrefix(LIB_PREFIX).split('/') }
            val byAbi = libraries.groupBy({ it[0] }, { it[1] })
            assertEquals(apk.name, SUPPORTED_ABIS, byAbi.keys)
            byAbi.forEach { (abi, names) ->
                assertTrue("$apk $abi: $names", REQUIRED_LIBRARIES.all { it in names })
                assertTrue("$apk $abi: $names", UNWANTED_LIBRARY !in names)
            }
        }
    }

    @Test
    fun everyApkBundlesTheThirdPartyNotices() {
        apks.forEach { apk -> assertTrue(apk.name, NOTICES_ENTRY in entries(apk)) }
    }

    private fun entries(apk: File): List<String> = ZipFile(apk).use { zip -> zip.entries().toList().map { it.name } }

    private companion object {
        const val APK_DIRS_PROPERTY = "shesh.apkDirs"
        const val APK_EXTENSION = "apk"
        const val LIB_PREFIX = "lib/"
        const val NOTICES_ENTRY = "assets/THIRD_PARTY_NOTICES.md"
        const val UNWANTED_LIBRARY = "libshesh_ffi.so"
        val SUPPORTED_ABIS = setOf("arm64-v8a", "x86_64")
        val REQUIRED_LIBRARIES = setOf("libshesh_android.so", "libjnidispatch.so")
    }
}

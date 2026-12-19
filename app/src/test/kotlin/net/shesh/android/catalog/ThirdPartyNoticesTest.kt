package net.shesh.android.catalog

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThirdPartyNoticesTest {
    private val notices = File(NOTICES).readText()
    private val lockedCrates = Regex("""\[\[package]]\s*\nname = "([^"]+)"\s*\nversion = "[^"]+"\s*\nsource = "registry\+[^"]+"""")
        .findAll(File(CARGO_LOCK).readText())
        .map { it.groupValues[1] }
        .toList()

    @Test
    fun theCrateCountMatchesTheLockFile() {
        val stated = Regex("""`rust/Cargo.lock` holds (\d+) crates from crates.io""").find(notices)?.groupValues?.get(1)?.toInt()
        assertEquals(lockedCrates.size, stated)
    }

    @Test
    fun everyLicenceRowAddsUpToTheCrateCount() {
        val section = notices.substringAfter(CRATES_HEADING).substringBefore(UNIFFI_HEADING)
        val rows = Regex("""^\| (\d+) \|""", RegexOption.MULTILINE).findAll(section).sumOf { it.groupValues[1].toInt() }
        assertEquals(lockedCrates.size, rows)
    }

    @Test
    fun everyUniffiCrateInTheLockFileIsNamed() {
        val missing = lockedCrates.filter { it.startsWith(UNIFFI_PREFIX) }.filterNot { "`$it`" in notices }
        assertTrue(lockedCrates.any { it.startsWith(UNIFFI_PREFIX) })
        assertEquals(emptyList<String>(), missing)
    }

    private companion object {
        const val NOTICES = "../THIRD_PARTY_NOTICES.md"
        const val CARGO_LOCK = "../rust/Cargo.lock"
        const val CRATES_HEADING = "Licences, as each crate declares them:"
        const val UNIFFI_HEADING = "### UniFFI"
        const val UNIFFI_PREFIX = "uniffi"
    }
}

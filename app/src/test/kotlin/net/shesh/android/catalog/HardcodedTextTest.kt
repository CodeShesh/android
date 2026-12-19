package net.shesh.android.catalog

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HardcodedTextTest {
    private val sourceRoot = File(SOURCE_ROOT)

    @Test
    fun sourcesAreFound() {
        assertTrue("no Kotlin sources under ${sourceRoot.absolutePath}", kotlinFiles().isNotEmpty())
    }

    @Test
    fun noKotlinSourceHoldsLiteralTextOutsideTheAllowlist() {
        val offenders = kotlinFiles()
            .filterKeys { it !in DATA_AND_IDENTIFIER_FILES }
            .flatMap { (path, file) ->
                KotlinStringLiterals(file.readText()).scan()
                    .filter { literal -> literal.text.any(Char::isLetter) }
                    .filterNot { literal -> literal.text in IDENTIFIER_LITERALS_IN_SCREEN_FILES[path].orEmpty() }
                    .map { "$path:${it.line}: \"${it.text}\"" }
            }
        assertEquals("Move user-facing text to the string resources", emptyList<String>(), offenders)
    }

    @Test
    fun everyAllowlistedFileStillExists() {
        val missing = (DATA_AND_IDENTIFIER_FILES + IDENTIFIER_LITERALS_IN_SCREEN_FILES.keys) - kotlinFiles().keys
        assertEquals(emptySet<String>(), missing)
    }

    @Test
    fun everyAllowlistedIdentifierLiteralIsStillInItsFile() {
        val stale = IDENTIFIER_LITERALS_IN_SCREEN_FILES.flatMap { (path, allowed) ->
            val texts = kotlinFiles()[path]?.let { file -> KotlinStringLiterals(file.readText()).scan().map { it.text } }.orEmpty()
            (allowed - texts.toSet()).map { "$path: \"$it\"" }
        }
        assertEquals(emptyList<String>(), stale)
    }

    @Test
    fun scannerSeparatesTemplateCodeFromLiteralText() {
        val source = "val a = \"id_\${user.name}\" + \"\$count\"\nval b = 'x'\nval c = \"\"\"Hello \"\"\"\nval d = \"\\u05D0\""
        val literals = KotlinStringLiterals(source).scan()
        assertEquals(listOf("id_", "", "Hello ", "\u05D0"), literals.map { it.text })
        assertEquals(listOf(1, 1, 3, 4), literals.map { it.line })
    }

    @Test
    fun scannerFindsLiteralsNestedInsideTemplates() {
        val literals = KotlinStringLiterals("val a = \"\${if (x) \"Yes\" else \"No\"}!\"").scan()
        assertEquals(setOf("Yes", "No", "!"), literals.map { it.text }.toSet())
    }

    private fun kotlinFiles(): Map<String, File> = sourceRoot.walkTopDown()
        .filter { it.isFile && it.extension == KOTLIN }
        .associateBy { it.relativeTo(sourceRoot).invariantSeparatorsPath }

    private companion object {
        const val SOURCE_ROOT = "src/main/kotlin/net/shesh/android"
        const val KOTLIN = "kt"

        val DATA_AND_IDENTIFIER_FILES = setOf(
            "AppContainer.kt",
            "account/AccountSync.kt",
            "core/Analytics.kt",
            "core/ffi/AccountJson.kt",
            "core/ffi/FfiCore.kt",
            "crash/CrashReport.kt",
            "crash/FileCrashReports.kt",
            "core/ffi/OkHttpHost.kt",
            "core/shortcut/KeystoreShortcutKeys.kt",
            "ui/transfer/ExportWriter.kt",
            "ui/transfer/PickedFile.kt",
            "navigation/Routes.kt",
            "navigation/PlatformKeys.kt",
            "settings/AppPreferences.kt",
            "settings/LanguageController.kt",
            "settings/AppCompatLocales.kt",
            "core/OtpAuth.kt",
            "ui/app/ErrorText.kt",
            "ui/components/BrandLogos.kt",
            "ui/icons/IconBuilders.kt",
            "ui/icons/ManageIcons.kt",
            "ui/icons/SetupIcons.kt",
            "ui/icons/SheshIcons.kt",
        )

        val IDENTIFIER_LITERALS_IN_SCREEN_FILES = mapOf(
            "ui/account/AccountScreen.kt" to setOf("not_linked"),
            "ui/phones/PhonesScreen.kt" to setOf("not_linked"),
            "ui/codes/CodesScreen.kt" to setOf("folder:", "collection:"),
            "ui/start/StartScreens.kt" to setOf("he", "iw"),
            "ui/theme/Type.kt" to setOf("tnum"),
            "ui/app/AppRoot.kt" to setOf("THIRD_PARTY_NOTICES.md"),
            "ui/edit/QrCamera.kt" to setOf("frame.jpg"),
            "ui/transfer/ExportViewModel.kt" to setOf("export_partial_file_left"),
            "ui/settings/SettingsViewModel.kt" to setOf("setting_not_saved"),
            "ui/transfer/ImportViewModel.kt" to setOf("pasted.txt"),
            "security/SensitiveClipboard.kt" to setOf("android.content.extra.IS_SENSITIVE"),
        )
    }
}

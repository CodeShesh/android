package net.shesh.android.catalog

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class SecretWordingTest {
    private data class ShownText(val language: String, val key: String, val text: String)

    private val shownTexts = LANGUAGE_DIRECTORIES.flatMap(::textsIn)

    @Test
    fun everyLanguageHasTexts() {
        assertEquals(LANGUAGE_DIRECTORIES.toSet(), shownTexts.map { it.language }.toSet())
    }

    @Test
    fun noTextCallsAKeyASecretOrAPersonalCodeAPin() {
        val offenders = shownTexts.filter { usesARetiredName(it.text) }.map { "${it.language} ${it.key}: ${it.text}" }
        assertEquals("Say setup key and personal code", emptyList<String>(), offenders)
    }

    @Test
    fun theRetiredNamesAreFoundInAnyFormAndLetterCase() {
        listOf("Your PIN", "a pin code", "ה-PIN שלכם", "Secret key", "two SECRETS", HEBREW_SECRET, "ה${HEBREW_SECRET}ת").forEach {
            assertTrue(it, usesARetiredName(it))
        }
        listOf("Stop typing", "Shopping", "Setup key", "Personal code").forEach { assertFalse(it, usesARetiredName(it)) }
    }

    private fun usesARetiredName(text: String): Boolean =
        PIN.containsMatchIn(text) || text.contains(SECRET, ignoreCase = true) || HEBREW_SECRET in text

    private fun textsIn(directory: String): List<ShownText> =
        File(RES_DIR, directory).listFiles { file -> file.extension == XML && file.name != GENERATED_FILE }.orEmpty()
            .sortedBy { it.name }
            .flatMap { file ->
                DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement.childElements().flatMap { element ->
                    val key = "${file.name} ${element.getAttribute(NAME)}"
                    when (element.tagName) {
                        STRING_TAG -> listOf(ShownText(directory, key, element.textContent))
                        PLURALS_TAG -> element.childElements().map { ShownText(directory, "$key ${it.getAttribute(QUANTITY)}", it.textContent) }
                        else -> emptyList()
                    }
                }
            }

    private fun Element.childElements(): List<Element> =
        (0 until childNodes.length).map { childNodes.item(it) }.filterIsInstance<Element>()

    private companion object {
        const val RES_DIR = "src/main/res"
        const val GENERATED_FILE = "errors.xml"
        const val XML = "xml"
        const val STRING_TAG = "string"
        const val PLURALS_TAG = "plurals"
        const val NAME = "name"
        const val QUANTITY = "quantity"
        const val SECRET = "secret"
        const val HEBREW_SECRET = "סודי"
        val LANGUAGE_DIRECTORIES = listOf("values", "values-iw")
        val PIN = Regex("""\bpin\b""", RegexOption.IGNORE_CASE)
    }
}

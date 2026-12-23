package net.shesh.android.catalog

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class StringCatalogTest {
    private val english = loadCatalog(File(RES_DIR, "values"))
    private val hebrew = loadCatalog(File(RES_DIR, "values-iw"))

    @Test
    fun catalogsAreFound() {
        assertTrue("no string files found under ${File(RES_DIR).absolutePath}", english.isNotEmpty())
        assertTrue(STRINGS_FILE in english.keys)
    }

    @Test
    fun everyEnglishStringFileHasAHebrewFileWithTheSameKeys() {
        assertEquals(english.keys, hebrew.keys)
        english.forEach { (file, entries) ->
            val hebrewKeys = hebrew[file].orEmpty().keys
            assertEquals("keys only in English $file", emptySet<String>(), entries.keys - hebrewKeys)
            assertEquals("keys only in Hebrew $file", emptySet<String>(), hebrewKeys - entries.keys)
        }
    }

    @Test
    fun placeholdersMatchBetweenLanguages() {
        val mismatches = english.flatMap { (file, entries) ->
            entries.mapNotNull { (key, englishEntry) ->
                val hebrewEntry = hebrew[file]?.get(key) ?: return@mapNotNull null
                val englishSet = placeholders(englishEntry.comparableText())
                val hebrewSet = placeholders(hebrewEntry.comparableText())
                if (englishSet == hebrewSet) null else "$file $key: en=$englishSet iw=$hebrewSet"
            }
        }
        assertEquals(emptyList<String>(), mismatches)
    }

    @Test
    fun pluralQuantitiesUseOnlyPlaceholdersOfTheirOtherQuantity() {
        val violations = allEntries().filter { it.entry.isPlural }.flatMap { located ->
            val other = placeholders(located.entry.comparableText())
            located.entry.quantities.mapNotNull { (quantity, text) ->
                val extra = placeholders(text) - other
                if (extra.isEmpty()) null else "${located.language} ${located.key} $quantity adds $extra"
            }
        }
        assertEquals(emptyList<String>(), violations)
    }

    @Test
    fun everyPluralHasAnOtherQuantity() {
        val missing = allEntries().filter { it.entry.isPlural && OTHER !in it.entry.quantities }
            .map { "${it.language} ${it.key}" }
        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun everyHebrewPluralHasOneAndOther() {
        val missing = hebrew.values.flatMap { it.entries }
            .filter { (_, entry) -> entry.isPlural && !entry.quantities.keys.containsAll(listOf(ONE, OTHER)) }
            .map { it.key }
        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun noStringContainsADashLikeCharacter() {
        val offenders = allEntries().flatMap { located ->
            located.entry.quantities.values
                .filter { text -> text.any { it in DASH_LIKE } }
                .map { "${located.language} ${located.key}: $it" }
        }
        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun englishNamesTheProductInFull() {
        assertEquals(emptyList<String>(), handWrittenTexts(english).filter { BARE_PRODUCT_NAME.containsMatchIn(it) })
    }

    @Test
    fun hebrewNeverCarriesTheLatinProductName() {
        assertEquals(emptyList<String>(), handWrittenTexts(hebrew).filter { LATIN_PRODUCT_NAME in it })
    }

    @Test
    fun englishSaysSignInOnlyAboutAnotherServiceInTheDeleteConfirmations() {
        val keysThatSaySignIn = english.filterKeys { it != GENERATED_FILE }.values.flatMap { entries ->
            entries.filterValues { entry -> entry.quantities.values.any(SIGN_IN::containsMatchIn) }.keys
        }
        assertEquals(DELETE_CONFIRMATIONS_ABOUT_SIGNING_IN_TO_ANOTHER_SERVICE, keysThatSaySignIn.toSet())
    }

    @Test
    fun noKeyIsDefinedInTwoFiles() {
        val duplicates = listOf(ENGLISH to english, HEBREW to hebrew).flatMap { (language, catalog) ->
            catalog.flatMap { (file, entries) -> entries.keys.map { it to file } }
                .groupBy({ it.first }, { it.second })
                .filterValues { it.size > 1 }
                .map { (key, files) -> "$language $key in $files" }
        }
        assertEquals(emptyList<String>(), duplicates)
    }

    @Test
    fun placeholderParserReadsPositionalAndPlainForms() {
        assertEquals(setOf(Placeholder(1, 's'), Placeholder(2, 'd')), placeholders("%s and %d"))
        assertEquals(setOf(Placeholder(1, 's'), Placeholder(2, 'd')), placeholders("%2\$d then %1\$s"))
        assertEquals(emptySet<Placeholder>(), placeholders("100%% sure"))
    }

    private fun allEntries(): List<LocatedEntry> = listOf(ENGLISH to english, HEBREW to hebrew).flatMap { (language, catalog) ->
        catalog.values.flatMap { entries -> entries.map { (key, entry) -> LocatedEntry(language, key, entry) } }
    }

    private fun handWrittenTexts(catalog: Map<String, Map<String, CatalogEntry>>): List<String> =
        catalog.filterKeys { it != GENERATED_FILE }.values.flatMap { entries -> entries.values.flatMap { it.quantities.values } }

    private data class LocatedEntry(val language: String, val key: String, val entry: CatalogEntry)

    private data class CatalogEntry(val quantities: Map<String, String>, val isPlural: Boolean) {
        fun comparableText(): String = if (isPlural) quantities[OTHER].orEmpty() else quantities.getValue(SINGLE)
    }

    private data class Placeholder(val index: Int, val conversion: Char)

    private fun placeholders(text: String): Set<Placeholder> {
        var nextPlainIndex = 0
        return PLACEHOLDER.findAll(text).mapNotNull { match ->
            val conversion = match.groupValues[2].single()
            if (conversion == '%') return@mapNotNull null
            val index = match.groupValues[1].toIntOrNull() ?: ++nextPlainIndex
            Placeholder(index, conversion)
        }.toSet()
    }

    private fun loadCatalog(directory: File): Map<String, Map<String, CatalogEntry>> =
        directory.listFiles { file -> file.extension == XML }.orEmpty().sortedBy { it.name }
            .associate { it.name to readEntries(it) }
            .filterValues { it.isNotEmpty() }

    private fun readEntries(file: File): Map<String, CatalogEntry> {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        return root.childElements().mapNotNull { element ->
            when (element.tagName) {
                STRING_TAG -> element.getAttribute(NAME) to CatalogEntry(mapOf(SINGLE to element.textContent), isPlural = false)
                PLURALS_TAG -> element.getAttribute(NAME) to CatalogEntry(
                    element.childElements().associate { it.getAttribute(QUANTITY) to it.textContent },
                    isPlural = true,
                )
                else -> null
            }
        }.toMap()
    }

    private fun Element.childElements(): List<Element> =
        (0 until childNodes.length).map { childNodes.item(it) }.filterIsInstance<Element>()

    private companion object {
        const val RES_DIR = "src/main/res"
        const val STRINGS_FILE = "strings.xml"
        const val GENERATED_FILE = "errors.xml"
        const val LATIN_PRODUCT_NAME = "Shesh"
        const val XML = "xml"
        const val STRING_TAG = "string"
        const val PLURALS_TAG = "plurals"
        const val NAME = "name"
        const val QUANTITY = "quantity"
        const val SINGLE = ""
        const val ONE = "one"
        const val OTHER = "other"
        const val ENGLISH = "en"
        const val HEBREW = "iw"
        val PLACEHOLDER = Regex("""%(?:(\d+)\$)?[-#+ 0,(]*\d*(?:\.\d+)?([a-zA-Z%])""")
        val BARE_PRODUCT_NAME = Regex("(?<!Code )Shesh")
        val SIGN_IN = Regex("sign.in", RegexOption.IGNORE_CASE)
        val DELETE_CONFIRMATIONS_ABOUT_SIGNING_IN_TO_ANOTHER_SERVICE = setOf(
            "codes_bulk_delete_confirm",
            "codes_bulk_delete_confirm_synced",
            "codes_bulk_delete_confirm_mixed",
            "edit_delete_confirm",
            "edit_delete_confirm_synced",
        )
        val DASH_LIKE: Set<Char> = (0x2010..0x2015).map { it.toChar() }.toSet() +
            setOf('\u2212', '\uFE58', '\uFE63', '\uFF0D')
    }
}

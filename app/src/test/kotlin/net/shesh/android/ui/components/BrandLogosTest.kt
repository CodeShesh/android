package net.shesh.android.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.PathParser
import java.io.File
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrandLogosTest {
    @Test
    fun catalogHoldsEveryIconTheDesktopShipsAndTheMicrosoftDrawing() {
        assertEquals(DESKTOP_ICON_COUNT + 1, catalog.size)
        assertEquals(catalog.slugs.sorted(), catalog.slugs)
        assertEquals(catalog.slugs.size, catalog.slugs.toSet().size)
        listOf("2fas", "google", "github", "x", "icloud", "wise", "microsoft").forEach { assertTrue(it, it in catalog) }
        val microsoft = catalog.slugs.indexOf("microsoft")
        assertEquals(listOf("micropython", "microsoft", "microstation"), catalog.slugs.subList(microsoft - 1, microsoft + 2))
    }

    @Test
    fun everyIconHasItsBrandColour() {
        assertEquals(emptyList<String>(), catalog.slugs.filter { slug -> layersOf(slug).any { it.colour == null } })
    }

    @Test
    fun aLogoIsDrawnInItsOwnColourUnlessThatColourDisappearsInTheTheme() {
        val expected = mapOf(
            "github" to (GITHUB_BLACK to INK),
            "x" to (Color.Black to INK),
            "snapchat" to (INK to SNAPCHAT_YELLOW),
            "paypal" to (PAYPAL_BLUE to INK),
            "gmail" to (GMAIL_RED to GMAIL_RED),
        )
        assertEquals(expected, expected.mapValues { (slug, _) -> coloursOf(slug, dark = false).single() to coloursOf(slug, dark = true).single() })
    }

    @Test
    fun theGoogleAndMicrosoftDrawingsKeepTheirFourColoursInBothThemes() {
        val expected = mapOf("google" to GOOGLE_COLOURS, "microsoft" to MICROSOFT_COLOURS)
        listOf(false, true).forEach { dark ->
            assertEquals("dark $dark", expected, expected.mapValues { (slug, _) -> coloursOf(slug, dark) })
        }
    }

    @Test
    fun aLayerWithoutAColourIsDrawnInTheTextColour() {
        val plain = BrandLogo(listOf(BrandLayer(SQUARE, colour = null)))
        listOf(false, true).forEach { dark -> assertEquals(listOf(INK), coloursOf(plain, dark)) }
    }

    @Test
    fun layersWithColoursKeepThemWhenTheLogoHasNoFlags() {
        val drawing = BrandLogo(listOf(BrandLayer(SQUARE, GMAIL_RED), BrandLayer(SQUARE, PAYPAL_BLUE)))
        listOf(false, true).forEach { dark -> assertEquals(listOf(GMAIL_RED, PAYPAL_BLUE), coloursOf(drawing, dark)) }
    }

    @Test
    fun aDrawingReplacesTheIconOfTheSameNameAndNewNamesLandInOrder() {
        val merged = BrandLogos.parse(
            icons = StringReader("alpha\t$SQUARE\nbeta\t$SQUARE\ndelta\t$SQUARE\n"),
            colours = StringReader("alpha\tea4335\tL\nbeta\t002991\tD\n"),
            fullColour = StringReader("beta\tea4335\t$SQUARE\t002991\t$SQUARE\ncharlie\t002991\t$SQUARE\n"),
        )
        assertEquals(listOf("alpha", "beta", "charlie", "delta"), merged.slugs)
        assertEquals(listOf(INK), coloursOf(requireNotNull(merged.logo("alpha")), dark = false))
        assertEquals(listOf(GMAIL_RED), coloursOf(requireNotNull(merged.logo("alpha")), dark = true))
        assertEquals(listOf(GMAIL_RED, PAYPAL_BLUE), coloursOf(requireNotNull(merged.logo("beta")), dark = true))
        assertEquals(listOf(PAYPAL_BLUE), coloursOf(requireNotNull(merged.logo("charlie")), dark = false))
        assertEquals(listOf(INK), coloursOf(requireNotNull(merged.logo("delta")), dark = false))
    }

    @Test
    fun everyPathParsesIntoNodesThatStartWithAMove() {
        val failures = catalog.slugs.flatMap { slug -> layersOf(slug).map { slug to it.pathData } }.mapNotNull { (slug, data) ->
            val nodes = runCatching { PathParser().parsePathString(data).toNodes() }
            when {
                nodes.isFailure -> "$slug: ${nodes.exceptionOrNull()}"
                nodes.getOrThrow().isEmpty() -> "$slug: no nodes"
                nodes.getOrThrow().first() !is PathNode.MoveTo && nodes.getOrThrow().first() !is PathNode.RelativeMoveTo -> "$slug: ${nodes.getOrThrow().first()}"
                else -> null
            }
        }
        assertEquals(emptyList<String>(), failures)
    }

    @Test
    fun everyArcInTheCatalogReachesTheDrawnPath() {
        val lost = catalog.slugs.flatMap { slug -> layersOf(slug).map { slug to it.pathData } }.mapNotNull { (slug, data) ->
            val arcs = ARC_SEGMENT.findAll(data).flatMap { NUMBER.findAll(it.groupValues[1]).map { n -> n.value }.chunked(ARC_ARGUMENTS) }.toList()
            val explicit = arcs.all { it.size == ARC_ARGUMENTS && it[LARGE_ARC_FLAG] in FLAGS && it[SWEEP_FLAG] in FLAGS }
            val drawn = PathParser().parsePathString(data).toNodes().count { it is PathNode.ArcTo || it is PathNode.RelativeArcTo }
            if (explicit && arcs.size == drawn) null else "$slug: ${arcs.size} arcs written, $drawn drawn, explicit flags $explicit"
        }
        assertEquals(emptyList<String>(), lost)
    }

    @Test
    fun autoLogoFollowsTheDesktopRulesInOrder() {
        val expected = mapOf(
            "Google" to "google",
            "  GITHUB  " to "github",
            "Gmail" to "gmail",
            "Google Workspace (Gmail)" to "google",
            "Office 365" to "microsoft",
            "Azure DevOps" to "microsoft",
            "My fb page" to "facebook",
            "AWS root" to "amazon",
            "Apple ID" to "apple",
            "iCloud" to "icloud",
            "Apple iCloud" to "icloud",
            "x.com" to "twitter",
            "Epic Games" to "epicgames",
            "ProtonVPN" to "protonvpn",
            "protonmail" to "protonmail",
            "Proton Mail" to "proton",
            "TransferWise" to "wise",
            "PayPal: shop@example.com" to "paypal",
            "Digital Ocean" to "digitalocean",
            "גוגל" to "google",
            "ג׳ימייל" to "gmail",
            "את'ריום" to "ethereum",
        )
        expected.forEach { (label, slug) -> assertEquals(label, slug, BrandLogos.autoLogo(label)) }
    }

    @Test
    fun autoLogoGivesNullWhenNoRuleMatches() {
        listOf(null, "", "   ", "Example Bank", "Router", "fbook", "eth wallet").forEach { label ->
            assertNull(label, BrandLogos.autoLogo(label))
        }
    }

    @Test
    fun aStoredLogoWinsOverTheLabel() {
        assertEquals("github", BrandLogos.resolve(" GitHub ", "Google"))
        assertEquals("google", BrandLogos.resolve("generic", "Google"))
        assertEquals("google", BrandLogos.resolve("", "Google"))
        assertNull(BrandLogos.resolve(null, null))
    }

    @Test
    fun logoForShowsOnlyIconsTheCatalogHolds() {
        assertEquals("icloud", catalog.logoFor(null, "iCloud"))
        assertEquals("x", catalog.logoFor("X", "Twitter"))
        assertEquals("2fas", catalog.logoFor("2fas", "Example Bank"))
        assertEquals("microsoft", catalog.logoFor(null, "Office 365"))
        assertNull(catalog.logoFor(null, "Slack"))
        assertNull(catalog.logoFor(null, "Twitter"))
        assertNull(catalog.logoFor("slack", "Google"))
        assertNull(catalog.logoFor(null, "Example Bank"))
    }

    @Test
    fun pickerShowsTheShortListUntilTheUserSearches() {
        val shortList = BrandLogos.PICKER_SLUGS.filter { it in catalog }
        assertEquals(shortList, catalog.pickerSlugs("", null))
        assertEquals(listOf("google", "microsoft", "github"), shortList.take(3))
        assertEquals(listOf("2fas") + shortList, catalog.pickerSlugs("  ", "2fas"))
        assertEquals(shortList, catalog.pickerSlugs("", "google"))
        assertEquals(shortList, catalog.pickerSlugs("", "slack"))
    }

    @Test
    fun pickerSearchMatchesSlugsAcrossTheWholeCatalog() {
        val found = catalog.pickerSlugs(" Proton ", null)
        assertTrue(found.containsAll(listOf("proton", "protonmail", "protonvpn")))
        assertTrue(found.all { "proton" in it })
        assertEquals(catalog.slugs.filter { "a" in it }, catalog.pickerSlugs("A", null))
        assertEquals(emptyList<String>(), catalog.pickerSlugs("no such logo", null))
    }

    private fun layersOf(slug: String): List<BrandLayer> = requireNotNull(catalog.logo(slug)).layers

    private fun coloursOf(logo: BrandLogo, dark: Boolean): List<Color> = logo.layers.map { logo.colourOf(it, dark, INK) }

    private fun coloursOf(slug: String, dark: Boolean): List<Color> = coloursOf(requireNotNull(catalog.logo(slug)), dark)

    private companion object {
        const val DESKTOP_ICON_COUNT = 3221
        const val SQUARE = "M0 0h24v24H0z"
        val INK = Color.Magenta
        val GITHUB_BLACK = Color(0xFF181717)
        val SNAPCHAT_YELLOW = Color(0xFFFFFC00)
        val PAYPAL_BLUE = Color(0xFF002991)
        val GMAIL_RED = Color(0xFFEA4335)
        val GOOGLE_COLOURS = listOf(Color(0xFF4285F4), Color(0xFF34A853), Color(0xFFFBBC05), Color(0xFFEA4335))
        val MICROSOFT_COLOURS = listOf(Color(0xFFF25022), Color(0xFF7FBA00), Color(0xFF00A1F1), Color(0xFFFFB900))
        const val ARC_ARGUMENTS = 7
        const val LARGE_ARC_FLAG = 3
        const val SWEEP_FLAG = 4
        val FLAGS = setOf("0", "1")
        val ARC_SEGMENT = Regex("[Aa]([^MmLlHhVvCcSsQqTtAaZz]*)")
        val NUMBER = Regex("[-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?")
        val catalog: BrandCatalog by lazy {
            BrandLogos.load { File("src/main/assets/$it").reader(Charsets.UTF_8) }
        }
    }
}

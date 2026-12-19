package net.shesh.android.ui.components

import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.PathParser
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrandLogosTest {
    @Test
    fun catalogHoldsEveryIconTheDesktopShips() {
        assertEquals(DESKTOP_ICON_COUNT, catalog.size)
        assertEquals(catalog.slugs.sorted(), catalog.slugs)
        assertEquals(catalog.slugs.size, catalog.slugs.toSet().size)
        listOf("2fas", "google", "github", "x", "icloud", "wise").forEach { assertTrue(it, it in catalog) }
    }

    @Test
    fun everyPathParsesIntoNodesThatStartWithAMove() {
        val failures = catalog.slugs.mapNotNull { slug ->
            val nodes = runCatching { PathParser().parsePathString(catalog.pathFor(slug).orEmpty()).toNodes() }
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
        val lost = catalog.slugs.mapNotNull { slug ->
            val data = catalog.pathFor(slug).orEmpty()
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
        assertNull(catalog.logoFor(null, "Slack"))
        assertNull(catalog.logoFor(null, "Twitter"))
        assertNull(catalog.logoFor("slack", "Google"))
        assertNull(catalog.logoFor(null, "Example Bank"))
    }

    @Test
    fun pickerShowsTheShortListUntilTheUserSearches() {
        val shortList = BrandLogos.PICKER_SLUGS.filter { it in catalog }
        assertEquals(shortList, catalog.pickerSlugs("", null))
        assertTrue("microsoft" !in shortList)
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

    private companion object {
        const val DESKTOP_ICON_COUNT = 3221
        const val ARC_ARGUMENTS = 7
        const val LARGE_ARC_FLAG = 3
        const val SWEEP_FLAG = 4
        val FLAGS = setOf("0", "1")
        val ARC_SEGMENT = Regex("[Aa]([^MmLlHhVvCcSsQqTtAaZz]*)")
        val NUMBER = Regex("[-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?")
        val catalog: BrandCatalog by lazy {
            File("src/main/assets/" + BrandLogos.ASSET_PATH).reader(Charsets.UTF_8).use(BrandLogos::parse)
        }
    }
}

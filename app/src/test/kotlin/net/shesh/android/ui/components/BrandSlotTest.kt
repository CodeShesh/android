package net.shesh.android.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import net.shesh.android.support.WithFontScale
import net.shesh.android.support.blocking
import net.shesh.android.ui.theme.DesignTokens
import net.shesh.android.ui.theme.SheshTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BrandSlotTest {
    @get:Rule
    val compose = createComposeRule()

    private data class Tile(val label: String, val logo: String? = null)

    private var tile by mutableStateOf(Tile(WIDE_PAIRS.first().first))
    private var size by mutableStateOf(TILE_SIZES.first())
    private var fontScale by mutableFloatStateOf(1f)
    private var dark by mutableStateOf(false)

    private val assets = ApplicationProvider.getApplicationContext<Context>().assets

    private class RunsOnlyItsFirstTask : CoroutineDispatcher() {
        private val started = AtomicBoolean()

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            if (started.compareAndSet(false, true)) block.run()
        }
    }

    @Before
    fun loadTheCatalog() = blocking { BrandCatalogStore.load(assets) }

    private fun show() = compose.setContent {
        WithFontScale(fontScale) {
            SheshTheme(dark = dark) {
                Box(Modifier.background(PARENT)) {
                    BrandSlot(logo = tile.logo, label = tile.label, modifier = Modifier.testTag(TILE), size = size)
                }
            }
        }
    }

    private fun slotPixels(): PixelMap {
        compose.waitForIdle()
        return compose.onNodeWithTag(TILE, useUnmergedTree = true).captureToImage().toPixelMap()
    }

    private fun pointUnderTheTopEdge(): Color {
        val pixels = slotPixels()
        return pixels[pixels.width / 2, with(compose.density) { UNDER_THE_EDGE.roundToPx() }]
    }

    private fun paintedWidth(): Int {
        val pixels = slotPixels()
        val painted = (0 until pixels.width).filter { x -> (0 until pixels.height).any { y -> pixels[x, y] != PARENT } }
        return if (painted.isEmpty()) 0 else painted.last() - painted.first() + 1
    }

    private fun paintedColours(): Set<Color> {
        val pixels = slotPixels()
        return (0 until pixels.width).flatMap { x -> (0 until pixels.height).map { y -> pixels[x, y] } }.toSet() - PARENT
    }

    private fun quadrantColours(): List<Color> {
        val pixels = slotPixels()
        val near = pixels.width * QUADRANT_NEAR
        val far = pixels.width * QUADRANT_FAR
        return listOf(near to near, far to near, near to far, far to far).map { (x, y) -> pixels[x.toInt(), y.toInt()] }
    }

    private fun letters(label: String): List<String> = brandInitials(label).letters

    private fun assertInitials(expected: Map<String, String>) =
        assertEquals(expected, expected.mapValues { (label, _) -> brandInitials(label).text })

    private fun logoOf(shown: Tile): String? = requireNotNull(BrandCatalogStore.catalog.value).logoFor(shown.logo, shown.label)

    @Test
    fun twoWordsGiveTheFirstLetterOfEachOfTheFirstTwo() {
        assertInitials(
            mapOf(
                "Blue Harbor Bank" to "BH",
                "  Blue   Harbor" to "BH",
                "Blue\u00A0Harbor" to "BH",
                "בנק הפועלים" to "בה",
                "(Work) mail" to "WM",
                "2 Bank" to "2B",
            ),
        )
    }

    @Test
    fun oneWordGivesItsFirstTwoLettersOrItsOnlyOne() {
        assertInitials(mapOf("Lumaport" to "LU", "x" to "X", "לאומי" to "לא", "ßeta" to "ßE"))
    }

    @Test
    fun anEmptyNameGivesAQuestionMark() {
        assertInitials(mapOf("" to "?", "   " to "?"))
    }

    @Test
    fun directionControlsAreNotLetters() {
        assertInitials(mapOf("\u202BBlue Harbor\u202C" to "BH", "\u05DC\u200F\u05D0\u05D5\u05DE\u05D9" to "\u05DC\u05D0"))
    }

    @Test
    fun aLetterWithItsMarksCountsAsOne() {
        assertEquals(listOf(SHIN_WITH_ITS_MARKS, "\u05DC"), letters("$SHIN_WITH_ITS_MARKS\u05DC\u05D5\u05B9\u05DD"))
    }

    @Test
    fun aWordWithoutALetterOrDigitIsSkipped() {
        assertInitials(mapOf("Acme - Work" to "AW"))
    }

    @Test
    fun aSignBeforeTheLetterOfAWordIsSkipped() {
        assertInitials(mapOf("(Acme) Work" to "AW"))
    }

    @Test
    fun signsBeforeHebrewLettersAreSkipped() {
        assertInitials(mapOf("מפעל - (הים)" to "מה"))
    }

    @Test
    fun aDigitCountsAsALetter() {
        assertInitials(mapOf("#1 Bank" to "1B"))
    }

    @Test
    fun oneWordInBracketsGivesItsFirstTwoLetters() {
        assertInitials(mapOf("(Acme)" to "AC"))
    }

    @Test
    fun oneWordWithASignInsideGivesItsFirstTwoLettersOrDigits() {
        assertInitials(mapOf("A-1" to "A1"))
    }

    @Test
    fun oneWordBesideASeparatorGivesItsFirstTwoLetters() {
        assertInitials(mapOf("- Acme" to "AC"))
    }

    @Test
    fun aNameOfSignsOnlyGivesAQuestionMark() {
        assertInitials(mapOf("*** -:" to "?", "*** -" to "?"))
    }

    @Test
    fun aNameOfEmojiOnlyGivesAQuestionMark() {
        assertInitials(mapOf("$ROCKET $LOCK" to "?", FAMILY to "?", FLAG to "?"))
    }

    @Test
    fun anEmojiBeforeTheNameIsSkipped() {
        assertInitials(mapOf("$ROCKET Acme Work" to "AW", "$FLAG Bank" to "BA", "${FLAG}Bank" to "BA"))
    }

    @Test
    fun aJoinedEmojiIsSkippedAsAWhole() {
        assertInitials(mapOf("$FAMILY Club" to "CL", "${FAMILY}Club" to "CL"))
    }

    @Test
    fun aLetterOutsideTheBasicPlaneIsNotCutInHalf() {
        assertInitials(mapOf("${DESERET_LETTER}ship" to "${DESERET_LETTER}S"))
    }

    @Test
    fun theDirectionFollowsTheFirstStrongLetterOfTheName() {
        val expected = mapOf("1.בנק" to true, "בנק 1" to true, "Bank בנק" to false, "12345" to false, "" to false)
        assertEquals(expected, expected.mapValues { (label, _) -> brandInitials(label).rightToLeft })
    }

    @Test
    fun aSkippedFlagDoesNotSetTheDirection() {
        assertEquals(BrandInitials(listOf("1", "ב"), rightToLeft = true), brandInitials("$FLAG 1 בנק"))
    }

    @Test
    fun theWidestLettersStayWholeInsideEveryTile() {
        show()
        TILE_SIZES.forEach { shownSize ->
            FONT_SCALES.forEach { scale ->
                WIDE_PAIRS.forEach { (label, initials) ->
                    tile = Tile(label)
                    size = shownSize
                    fontScale = scale
                    compose.waitForIdle()
                    val case = "$initials in $shownSize at font scale $scale"
                    compose.onNodeWithTag(TILE, useUnmergedTree = true).assertWidthIsEqualTo(shownSize).assertHeightIsEqualTo(shownSize)
                    val node = compose.onNodeWithText(initials, useUnmergedTree = true).fetchSemanticsNode()
                    val results = mutableListOf<TextLayoutResult>()
                    compose.runOnIdle { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) }
                    val layout = results.single()
                    val drawnWidth = layout.getLineRight(0) - layout.getLineLeft(0)
                    assertEquals("$case: lines", 1, layout.lineCount)
                    assertFalse("$case: cut", layout.isLineEllipsized(0) || layout.getLineEnd(0, visibleEnd = true) < initials.length)
                    assertTrue("$case: $drawnWidth in ${node.size.width}", drawnWidth <= node.size.width + PIXEL)
                    assertTrue("$case: wider than the tile", drawnWidth <= with(compose.density) { shownSize.toPx() })
                }
            }
        }
    }

    @Test
    fun aLoadWhoseCallerNeverRunsAgainDoesNotHoldTheNextLoad() {
        val store = BrandCatalogLoader()
        CoroutineScope(RunsOnlyItsFirstTask()).launch { store.load(assets) }
        val loadedInTime = blocking {
            withTimeoutOrNull(LOAD_LIMIT_MILLIS) {
                store.load(assets)
                store.catalog.value
            }
        }
        assertNotNull(loadedInTime)
    }

    @Test
    fun aKnownBrandAndAStoredBundledLogoDrawTheirMarkWithoutLetters() {
        show()
        listOf(Tile(KNOWN_BRAND), Tile(UNKNOWN_BRAND, logo = "github")).forEach { shown ->
            tile = shown
            compose.waitForIdle()
            assertNotNull("$shown", logoOf(shown))
            compose.onNodeWithTag(TILE, useUnmergedTree = true).assertExists()
            compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true).assertCountEquals(0)
        }
    }

    @Test
    fun aLogoIsDrawnStraightOnTheSurfaceAndLettersKeepTheirTile() {
        show()
        TILE_SIZES.forEach { shownSize ->
            size = shownSize
            tile = Tile(UNKNOWN_BRAND, logo = FULL_WIDTH_LOGO)
            assertEquals("logo at $shownSize", PARENT, pointUnderTheTopEdge())
            compose.onNodeWithTag(TILE, useUnmergedTree = true).assertWidthIsEqualTo(shownSize).assertHeightIsEqualTo(shownSize)
            tile = Tile(UNKNOWN_BRAND)
            assertEquals("letters at $shownSize", DesignTokens.Light.tile, pointUnderTheTopEdge())
        }
    }

    @Test
    fun aLogoSpansThreeQuartersOfItsSlot() {
        show()
        TILE_SIZES.forEach { shownSize ->
            size = shownSize
            tile = Tile(UNKNOWN_BRAND, logo = FULL_WIDTH_LOGO)
            val expected = with(compose.density) { (shownSize * LOGO_SHARE).toPx() }
            assertEquals("logo at $shownSize", expected, paintedWidth().toFloat(), PIXEL)
        }
    }

    @Test
    fun theMicrosoftDrawingShowsItsFourColoursAcrossThreeQuartersOfTheSlot() {
        show()
        TILE_SIZES.forEach { shownSize ->
            size = shownSize
            tile = Tile(MICROSOFT_SERVICE)
            val expected = with(compose.density) { (shownSize * LOGO_SHARE).toPx() }
            assertEquals("colours at $shownSize", MICROSOFT_COLOURS, quadrantColours())
            assertEquals("width at $shownSize", expected, paintedWidth().toFloat(), PIXEL)
        }
    }

    @Test
    fun aChangedLogoIsDrawnInPlaceOfThePreviousOne() {
        show()
        tile = Tile(MICROSOFT_SERVICE)
        assertEquals(MICROSOFT_COLOURS, quadrantColours())
        tile = Tile(UNKNOWN_BRAND, logo = FULL_WIDTH_LOGO)
        assertEquals(setOf(GITHUB_BLACK), paintedColours() intersect (MICROSOFT_COLOURS + GITHUB_BLACK).toSet())
        assertEquals(with(compose.density) { (size * LOGO_SHARE).toPx() }, paintedWidth().toFloat(), PIXEL)
    }

    @Test
    fun aDarkLogoTurnsToTheTextColourWhenTheThemeTurnsDark() {
        show()
        tile = Tile(UNKNOWN_BRAND, logo = FULL_WIDTH_LOGO)
        assertTrue("light", GITHUB_BLACK in paintedColours())
        dark = true
        val inDark = paintedColours()
        assertTrue("dark", DesignTokens.Dark.ink in inDark)
        assertFalse("dark", GITHUB_BLACK in inDark)
    }

    @Test
    fun aPaleLogoIsDrawnInTheTextColourOnlyInTheLightTheme() {
        show()
        tile = Tile(UNKNOWN_BRAND, logo = PALE_LOGO)
        assertTrue("light", DesignTokens.Light.ink in paintedColours())
        dark = true
        assertTrue("dark", SNAPCHAT_YELLOW in paintedColours())
    }

    @Test
    fun aStoredLogoThatIsNotBundledDrawsTheLetters() {
        show()
        mapOf(Tile(KNOWN_BRAND, logo = "slack") to "GO", Tile(UNKNOWN_BRAND, logo = "slack") to "EB").forEach { (shown, initials) ->
            tile = shown
            compose.waitForIdle()
            assertNull("$shown", logoOf(shown))
            compose.onNodeWithText(initials, useUnmergedTree = true).assertExists()
        }
    }

    private companion object {
        const val TILE = "tile"
        const val KNOWN_BRAND = "Google"
        const val FULL_WIDTH_LOGO = "github"
        const val PALE_LOGO = "snapchat"
        const val MICROSOFT_SERVICE = "Outlook"
        const val LOGO_SHARE = 0.75f
        const val QUADRANT_NEAR = 0.3f
        const val QUADRANT_FAR = 0.7f
        val GITHUB_BLACK = Color(0xFF181717)
        val SNAPCHAT_YELLOW = Color(0xFFFFFC00)
        val MICROSOFT_COLOURS = listOf(Color(0xFFF25022), Color(0xFF7FBA00), Color(0xFF00A1F1), Color(0xFFFFB900))
        val PARENT = Color.Magenta
        val UNDER_THE_EDGE = 2.dp
        const val UNKNOWN_BRAND = "Example Bank"
        const val SHIN_WITH_ITS_MARKS = "\u05E9\u05C1\u05B8"
        const val FAMILY = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67"
        const val FLAG = "\uD83C\uDDEE\uD83C\uDDF1"
        const val ROCKET = "\uD83D\uDE80"
        const val LOCK = "\uD83D\uDD12"
        const val DESERET_LETTER = "\uD801\uDC00"
        const val PIXEL = 1f
        const val LOAD_LIMIT_MILLIS = 10_000L
        val WIDE_PAIRS = listOf("Wide Web" to "WW", "Mint Works" to "MW")
        val TILE_SIZES = listOf(40.dp, 52.dp)
        val FONT_SCALES = listOf(1f, 2f)
    }
}

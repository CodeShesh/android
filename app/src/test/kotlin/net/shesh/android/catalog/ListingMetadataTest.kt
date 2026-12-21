package net.shesh.android.catalog

import java.io.File
import javax.imageio.ImageIO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ListingMetadataTest {
    private val root = File(LISTING_DIR)
    private val locales = root.listFiles { file -> file.isDirectory }.orEmpty().associateBy { it.name }

    @Test
    fun theListingHasEnglishAndHebrew() {
        assertEquals(LOCALES, locales.keys)
    }

    @Test
    fun everyLocaleHasTheSameTextFiles() {
        val files = locales.mapValues { (_, dir) -> textFiles(dir).keys }
        files.values.forEach { assertEquals(files.getValue(ENGLISH), it) }
        assertTrue(REQUIRED_TEXT.all { it in files.getValue(ENGLISH) })
    }

    @Test
    fun everyTextFitsPlayLimits() {
        val offenders = locales.values.flatMap { dir ->
            textFiles(dir).mapNotNull { (path, file) ->
                val text = file.readText().trim()
                val limit = LIMITS[path] ?: if (path.startsWith(CHANGELOGS)) CHANGELOG_LIMIT else return@mapNotNull "${dir.name}/$path: unknown file"
                val length = text.codePointCount(0, text.length)
                when {
                    length == 0 -> "${dir.name}/$path: empty"
                    length > limit -> "${dir.name}/$path: $length characters, limit $limit"
                    else -> null
                }
            }
        }
        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun noTextHasADashLikeCharacter() {
        val offenders = locales.values.flatMap { dir ->
            textFiles(dir).filter { (_, file) -> file.readText().any { it in DASH_LIKE } }.map { "${dir.name}/${it.key}" }
        }
        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun everyLocaleHasTheImagesPlayRequires() {
        locales.values.forEach { dir ->
            val images = File(dir, IMAGES)
            assertSize(File(images, ICON), ICON_SIZE, ICON_SIZE, alphaAllowed = true)
            assertSize(File(images, FEATURE_GRAPHIC), FEATURE_WIDTH, FEATURE_HEIGHT, alphaAllowed = false)
            val screenshots = File(images, PHONE_SCREENSHOTS).listFiles { file -> file.extension == PNG }.orEmpty()
            assertTrue("${dir.name}: ${screenshots.size} phone screenshots", screenshots.size in MIN_SCREENSHOTS..MAX_SCREENSHOTS)
            screenshots.forEach { screenshot ->
                val image = ImageIO.read(screenshot)
                val short = minOf(image.width, image.height)
                val long = maxOf(image.width, image.height)
                assertTrue(screenshot.path, short >= MIN_SCREENSHOT_SIDE && long <= MAX_SCREENSHOT_SIDE && long <= short * 2)
            }
        }
    }

    private fun assertSize(file: File, width: Int, height: Int, alphaAllowed: Boolean) {
        val image = ImageIO.read(file)
        assertEquals(file.path, width to height, image.width to image.height)
        assertTrue("${file.path} has an alpha channel", alphaAllowed || !image.colorModel.hasAlpha())
    }

    private fun textFiles(dir: File): Map<String, File> = dir.walkTopDown()
        .filter { it.isFile && it.extension == TXT }
        .associateBy { it.relativeTo(dir).invariantSeparatorsPath }

    private companion object {
        const val LISTING_DIR = "../fastlane/metadata/android"
        const val ENGLISH = "en-US"
        val LOCALES = setOf(ENGLISH, "iw-IL")
        const val TXT = "txt"
        const val PNG = "png"
        const val CHANGELOGS = "changelogs/"
        const val CHANGELOG_LIMIT = 500
        val LIMITS = mapOf("title.txt" to 30, "short_description.txt" to 80, "full_description.txt" to 4000)
        val REQUIRED_TEXT = LIMITS.keys
        const val IMAGES = "images"
        const val ICON = "icon.png"
        const val ICON_SIZE = 512
        const val FEATURE_GRAPHIC = "featureGraphic.png"
        const val FEATURE_WIDTH = 1024
        const val FEATURE_HEIGHT = 500
        const val PHONE_SCREENSHOTS = "phoneScreenshots"
        const val MIN_SCREENSHOTS = 2
        const val MAX_SCREENSHOTS = 8
        const val MIN_SCREENSHOT_SIDE = 1080
        const val MAX_SCREENSHOT_SIDE = 3840
        val DASH_LIKE: Set<Char> = (0x2010..0x2015).map { it.toChar() }.toSet() +
            setOf('\u2212', '\uFE58', '\uFE63', '\uFF0D')
    }
}

package net.shesh.android.ui.components

import android.content.res.AssetManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.Bidi
import java.text.BreakIterator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import net.shesh.android.ui.theme.SheshTheme

private const val LOGO_FILL = 0.75f
private const val INITIAL_FILL = 0.425f
private const val INITIAL_PAIR_FILL = 0.36f
private const val MISSING_INITIAL = "?"
private const val BIDI_CONTROLS = "\u061C\u200E\u200F\u202A\u202B\u202C\u202D\u202E\u2066\u2067\u2068\u2069"

data class BrandInitials(val letters: List<String>, val rightToLeft: Boolean) {
    val text: String get() = letters.joinToString("")
}

fun brandInitials(label: String): BrandInitials {
    val name = label.filterNot { it in BIDI_CONTROLS }
    val words = wordsOf(name).map(::lettersAndDigitsOf).filter { it.isNotEmpty() }
    val letters = when (words.size) {
        0 -> listOf(MISSING_INITIAL)
        1 -> words[0].take(2)
        else -> listOf(words[0].first(), words[1].first())
    }
    return BrandInitials(
        letters = letters.map(::upperCaseByCodePoint),
        rightToLeft = !Bidi(letters.joinToString(""), Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT).baseIsLeftToRight(),
    )
}

private fun wordsOf(name: String): List<String> {
    val words = mutableListOf<String>()
    var start = -1
    name.forEachIndexed { index, char ->
        if (char.isWhitespace()) {
            if (start >= 0) words += name.substring(start, index)
            start = -1
        } else if (start < 0) {
            start = index
        }
    }
    if (start >= 0) words += name.substring(start)
    return words
}

private fun lettersAndDigitsOf(word: String): List<String> {
    val breaker = BreakIterator.getCharacterInstance()
    breaker.setText(word)
    val found = mutableListOf<String>()
    var start = breaker.first()
    var end = breaker.next()
    while (end != BreakIterator.DONE) {
        val grapheme = word.substring(start, end)
        if (grapheme.codePoints().anyMatch(Character::isLetterOrDigit)) found += grapheme
        start = end
        end = breaker.next()
    }
    return found
}

private fun upperCaseByCodePoint(text: String): String = buildString {
    text.codePoints().forEach { appendCodePoint(Character.toUpperCase(it)) }
}

class BrandCatalogLoader {
    private val loaded = MutableStateFlow<BrandCatalog?>(null)
    private val loading = Mutex()

    val catalog: StateFlow<BrandCatalog?> = loaded.asStateFlow()

    suspend fun load(assets: AssetManager) {
        if (loaded.value != null) return
        withContext(Dispatchers.IO) {
            loading.withLock {
                if (loaded.value == null) {
                    loaded.value = BrandLogos.load { assets.open(it).reader(Charsets.UTF_8) }
                }
            }
        }
    }
}

val BrandCatalogStore = BrandCatalogLoader()

@Composable
fun rememberBrandCatalog(): BrandCatalog? {
    val catalog by BrandCatalogStore.catalog.collectAsState()
    if (catalog == null) {
        val assets = LocalContext.current.assets
        LaunchedEffect(assets) { BrandCatalogStore.load(assets) }
    }
    return catalog
}

@Composable
fun BrandSlot(
    logo: String?,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.tile
    val catalog = rememberBrandCatalog()
    val brand = catalog?.let { found -> found.logoFor(logo, label)?.let(found::logo) }
    val lettersTile = if (brand == null) Modifier.clip(shape).background(colors.tile) else Modifier
    Box(
        modifier = modifier
            .size(size)
            .then(lettersTile),
        contentAlignment = Alignment.Center,
    ) {
        if (brand != null) {
            BrandMark(
                logo = brand,
                dark = colors.isDark,
                ink = colors.ink,
                modifier = Modifier.fillMaxSize(LOGO_FILL),
            )
        } else {
            val initials = remember(label) { brandInitials(label) }
            val fill = if (initials.letters.size > 1) INITIAL_PAIR_FILL else INITIAL_FILL
            Text(
                text = initials.text,
                style = SheshTheme.type.rowName.copy(
                    fontSize = with(LocalDensity.current) { (size * fill).toSp() },
                    fontWeight = FontWeight.Bold,
                    textDirection = if (initials.rightToLeft) TextDirection.Rtl else TextDirection.Ltr,
                ),
                color = colors.accentText,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun BrandMark(logo: BrandLogo, dark: Boolean, ink: Color, modifier: Modifier = Modifier) {
    val paths = remember(logo) { logo.layers.map { PathParser().parsePathString(it.pathData).toPath() } }
    Canvas(modifier = modifier) {
        scale(
            scaleX = size.width / BrandLogos.VIEWBOX_SIZE,
            scaleY = size.height / BrandLogos.VIEWBOX_SIZE,
            pivot = Offset.Zero,
        ) {
            logo.layers.forEachIndexed { index, layer ->
                drawPath(path = paths[index], color = logo.colourOf(layer, dark, ink))
            }
        }
    }
}

package net.shesh.android.ui.components

import android.content.res.AssetManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import net.shesh.android.ui.theme.SheshTheme

private const val LOGO_FILL = 0.66f
private const val INITIAL_FILL = 0.4f
private const val MISSING_INITIAL = "?"

fun brandInitial(label: String): String =
    label.trim().firstOrNull()?.uppercase() ?: MISSING_INITIAL

object BrandCatalogStore {
    private val loaded = MutableStateFlow<BrandCatalog?>(null)
    private val loading = Mutex()

    val catalog: StateFlow<BrandCatalog?> = loaded.asStateFlow()

    suspend fun load(assets: AssetManager) {
        if (loaded.value != null) return
        loading.withLock {
            if (loaded.value != null) return
            loaded.value = withContext(Dispatchers.IO) {
                assets.open(BrandLogos.ASSET_PATH).reader(Charsets.UTF_8).use(BrandLogos::parse)
            }
        }
    }
}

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
fun BrandTile(
    logo: String?,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val colors = SheshTheme.colors
    val shape = SheshTheme.shapes.logoTile
    val catalog = rememberBrandCatalog()
    val pathData = catalog?.let { found -> found.logoFor(logo, label)?.let(found::pathFor) }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (pathData != null) colors.brandTileBg else colors.accentBg)
            .border(1.dp, if (pathData != null) colors.brandTileBorder else colors.accentBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (pathData != null) {
            BrandMark(
                pathData = pathData,
                tint = colors.brandTileInk,
                modifier = Modifier.fillMaxSize(LOGO_FILL),
            )
        } else {
            val initialSize = with(LocalDensity.current) { (size * INITIAL_FILL).toSp() }
            Text(
                text = brandInitial(label),
                style = SheshTheme.type.cardLabel.copy(fontSize = initialSize, fontWeight = FontWeight.Bold),
                color = colors.accentLight,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BrandMark(pathData: String, tint: Color, modifier: Modifier = Modifier) {
    val path = remember(pathData) { PathParser().parsePathString(pathData).toPath() }
    Canvas(modifier = modifier) {
        scale(
            scaleX = size.width / BrandLogos.VIEWBOX_SIZE,
            scaleY = size.height / BrandLogos.VIEWBOX_SIZE,
            pivot = Offset.Zero,
        ) {
            drawPath(path = path, color = tint)
        }
    }
}

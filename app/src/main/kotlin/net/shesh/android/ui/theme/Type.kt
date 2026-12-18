package net.shesh.android.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import net.shesh.android.R

val HeeboFamily = FontFamily(
    Font(R.font.heebo_400, FontWeight.Normal),
    Font(R.font.heebo_500, FontWeight.Medium),
    Font(R.font.heebo_600, FontWeight.SemiBold),
    Font(R.font.heebo_700, FontWeight.Bold),
)

val InterFamily = FontFamily(
    Font(R.font.inter_400, FontWeight.Normal),
    Font(R.font.inter_500, FontWeight.Medium),
    Font(R.font.inter_600, FontWeight.SemiBold),
    Font(R.font.inter_700, FontWeight.Bold),
)

val CodeFamily: FontFamily = FontFamily.Monospace

private const val TABULAR_NUMBERS = "tnum"
private val CodeTracking = (-0.025).em

private fun heebo(size: Float, weight: FontWeight, lineHeight: Float? = null): TextStyle =
    TextStyle(
        fontFamily = HeeboFamily,
        fontSize = size.sp,
        fontWeight = weight,
        lineHeight = lineHeight?.em ?: androidx.compose.ui.unit.TextUnit.Unspecified,
    )

@Immutable
data class SheshTypography(
    val brandTitle: TextStyle = heebo(22f, FontWeight.Bold).copy(letterSpacing = (-0.5).sp),
    val headerTitle: TextStyle = heebo(17f, FontWeight.Bold),
    val screenTitle: TextStyle = heebo(16f, FontWeight.Bold),
    val authTitle: TextStyle = heebo(18f, FontWeight.Bold),
    val authSubtitle: TextStyle = heebo(13f, FontWeight.Normal, 1.5f),
    val body: TextStyle = heebo(14f, FontWeight.Normal),
    val bodySmall: TextStyle = heebo(13f, FontWeight.Normal, 1.5f),
    val caption: TextStyle = heebo(12f, FontWeight.Normal, 1.5f),
    val hint: TextStyle = heebo(11.5f, FontWeight.Normal, 1.45f),
    val button: TextStyle = heebo(14f, FontWeight.Bold),
    val buttonSmall: TextStyle = heebo(13f, FontWeight.Bold),
    val buttonMini: TextStyle = heebo(11f, FontWeight.Bold),
    val bulkButton: TextStyle = heebo(12f, FontWeight.Bold),
    val input: TextStyle = heebo(14f, FontWeight.Normal),
    val searchInput: TextStyle = heebo(13f, FontWeight.Normal),
    val fieldLabel: TextStyle = heebo(11f, FontWeight.Bold).copy(letterSpacing = 0.5.sp),
    val cardLabel: TextStyle = heebo(13f, FontWeight.Bold),
    val cardAccount: TextStyle = heebo(11f, FontWeight.Normal),
    val pill: TextStyle = heebo(12f, FontWeight.SemiBold),
    val pillToggle: TextStyle = heebo(12f, FontWeight.Bold),
    val chip: TextStyle = heebo(11.5f, FontWeight.SemiBold),
    val tag: TextStyle = heebo(10.5f, FontWeight.Bold),
    val miniBadge: TextStyle = heebo(9.5f, FontWeight.Bold),
    val navLabel: TextStyle = heebo(11f, FontWeight.Bold),
    val toast: TextStyle = heebo(13f, FontWeight.Bold),
    val banner: TextStyle = heebo(12f, FontWeight.Normal, 1.5f),
    val bannerTitle: TextStyle = heebo(12f, FontWeight.Bold, 1.5f),
    val dialogTitle: TextStyle = heebo(16f, FontWeight.Bold),
    val dialogText: TextStyle = heebo(13f, FontWeight.Normal, 1.5f),
    val emptyTitle: TextStyle = heebo(17f, FontWeight.Bold),
    val emptyText: TextStyle = heebo(13f, FontWeight.Normal),
    val rowTitle: TextStyle = heebo(13.5f, FontWeight.Bold),
    val rowText: TextStyle = heebo(11.5f, FontWeight.Normal, 1.45f),
    val menuItem: TextStyle = heebo(13f, FontWeight.SemiBold),
    val menuHeader: TextStyle = heebo(10f, FontWeight.Bold).copy(letterSpacing = 0.04.em),
    val countBadge: TextStyle = heebo(12f, FontWeight.Bold),
    val codeDigits: TextStyle = TextStyle(
        fontFamily = CodeFamily,
        fontSize = 23.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = CodeTracking,
        fontFeatureSettings = TABULAR_NUMBERS,
    ),
    val codeNext: TextStyle = heebo(10.5f, FontWeight.SemiBold, 1.35f),
    val codeNextDigits: TextStyle = TextStyle(
        fontFamily = CodeFamily,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = CodeTracking,
        fontFeatureSettings = TABULAR_NUMBERS,
    ),
    val codeSeconds: TextStyle = heebo(13f, FontWeight.Bold).copy(fontFeatureSettings = TABULAR_NUMBERS),
    val mono: TextStyle = TextStyle(fontFamily = CodeFamily, fontSize = 11.sp, fontWeight = FontWeight.Normal),
)

val LocalSheshTypography = staticCompositionLocalOf { SheshTypography() }

fun materialTypography(type: SheshTypography): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = HeeboFamily),
        displayMedium = base.displayMedium.copy(fontFamily = HeeboFamily),
        displaySmall = base.displaySmall.copy(fontFamily = HeeboFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = HeeboFamily, fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.copy(fontFamily = HeeboFamily, fontWeight = FontWeight.Bold),
        headlineSmall = type.brandTitle,
        titleLarge = type.authTitle,
        titleMedium = type.headerTitle,
        titleSmall = type.screenTitle,
        bodyLarge = type.body,
        bodyMedium = type.bodySmall,
        bodySmall = type.caption,
        labelLarge = type.button,
        labelMedium = type.pillToggle,
        labelSmall = type.fieldLabel,
    )
}

package net.shesh.android.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import net.shesh.android.R

val HeeboFamily = FontFamily(
    Font(R.font.heebo_400, FontWeight.Normal),
    Font(R.font.heebo_500, FontWeight.Medium),
    Font(R.font.heebo_600, FontWeight.SemiBold),
    Font(R.font.heebo_700, FontWeight.Bold),
)

val CodeFamily: FontFamily = FontFamily.Monospace

private const val TABULAR_NUMBERS = "tnum"

private fun heebo(
    size: Float,
    weight: FontWeight,
    lineHeight: Float? = null,
    tracking: Float? = null,
): TextStyle =
    TextStyle(
        fontFamily = HeeboFamily,
        fontSize = size.sp,
        fontWeight = weight,
        lineHeight = lineHeight?.em ?: TextUnit.Unspecified,
        letterSpacing = tracking?.em ?: TextUnit.Unspecified,
    )

private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TABULAR_NUMBERS)

@Immutable
data class SheshTypography(
    val pageTitle: TextStyle = heebo(28f, FontWeight.Bold, lineHeight = 1.2f, tracking = -0.02f),
    val brandName: TextStyle = heebo(19f, FontWeight.Bold, lineHeight = 1.15f, tracking = -0.01f),
    val brandStatus: TextStyle = heebo(12f, FontWeight.Normal, lineHeight = 1.15f),
    val appName: TextStyle = heebo(26f, FontWeight.Bold, tracking = -0.01f),
    val authHeading: TextStyle = heebo(21f, FontWeight.Bold),
    val authText: TextStyle = heebo(14.5f, FontWeight.Normal, lineHeight = 1.4f),
    val body: TextStyle = heebo(15f, FontWeight.Normal, lineHeight = 1.35f),
    val bodySmall: TextStyle = heebo(14f, FontWeight.Normal, lineHeight = 1.45f),
    val caption: TextStyle = heebo(12.5f, FontWeight.Normal, lineHeight = 1.4f),
    val sectionLabel: TextStyle = heebo(13f, FontWeight.SemiBold),
    val rowName: TextStyle = heebo(16f, FontWeight.SemiBold),
    val rowAccount: TextStyle = heebo(13f, FontWeight.Normal),
    val rowTag: TextStyle = heebo(11.5f, FontWeight.SemiBold),
    val codeDigits: TextStyle = heebo(24f, FontWeight.SemiBold, lineHeight = 1.15f, tracking = 0.01f).tabular(),
    val codeNext: TextStyle = heebo(12f, FontWeight.Normal, lineHeight = 1.15f).tabular(),
    val codeNote: TextStyle = heebo(12f, FontWeight.SemiBold, lineHeight = 1.15f),
    val ringSeconds: TextStyle = heebo(11f, FontWeight.SemiBold).tabular(),
    val settingLabel: TextStyle = heebo(15.5f, FontWeight.Medium),
    val topicLabel: TextStyle = heebo(16f, FontWeight.Medium),
    val settingDescription: TextStyle = heebo(12.5f, FontWeight.Normal, lineHeight = 1.4f),
    val settingValue: TextStyle = heebo(14.5f, FontWeight.Normal),
    val backLabel: TextStyle = heebo(16f, FontWeight.Normal),
    val barTitle: TextStyle = heebo(17f, FontWeight.SemiBold),
    val barAction: TextStyle = heebo(16f, FontWeight.Normal),
    val sheetDescription: TextStyle = heebo(14f, FontWeight.Normal, lineHeight = 1.4f),
    val optionTitle: TextStyle = heebo(16f, FontWeight.SemiBold),
    val pillLabel: TextStyle = heebo(11.5f, FontWeight.SemiBold),
    val searchInput: TextStyle = heebo(15f, FontWeight.Normal),
    val input: TextStyle = heebo(16f, FontWeight.Normal),
    val folderPill: TextStyle = heebo(14.5f, FontWeight.Medium),
    val folderPillSelected: TextStyle = heebo(14.5f, FontWeight.SemiBold),
    val segment: TextStyle = heebo(13.5f, FontWeight.Medium),
    val segmentSelected: TextStyle = heebo(13.5f, FontWeight.SemiBold),
    val button: TextStyle = heebo(17f, FontWeight.SemiBold),
    val textButton: TextStyle = heebo(16f, FontWeight.Medium),
    val textButtonStrong: TextStyle = heebo(16f, FontWeight.SemiBold),
    val buttonMini: TextStyle = heebo(13.5f, FontWeight.SemiBold),
    val link: TextStyle = heebo(14.5f, FontWeight.Medium),
    val tabLabel: TextStyle = heebo(11f, FontWeight.Medium),
    val actionLabel: TextStyle = heebo(11.5f, FontWeight.Medium),
    val menuItem: TextStyle = heebo(15.5f, FontWeight.Medium),
    val miniBadge: TextStyle = heebo(10.5f, FontWeight.SemiBold),
    val countBadge: TextStyle = heebo(12f, FontWeight.SemiBold).tabular(),
    val toast: TextStyle = heebo(14f, FontWeight.SemiBold),
    val emptyTitle: TextStyle = heebo(20f, FontWeight.Bold),
    val emptyText: TextStyle = heebo(14.5f, FontWeight.Normal, lineHeight = 1.4f),
    val mono: TextStyle = TextStyle(fontFamily = CodeFamily, fontSize = 12.sp, fontWeight = FontWeight.Normal),
) {
    val brandTitle: TextStyle get() = appName
    val headerTitle: TextStyle get() = brandName
    val authTitle: TextStyle get() = authHeading
    val authSubtitle: TextStyle get() = authText
    val hint: TextStyle get() = settingDescription
    val fieldLabel: TextStyle get() = sectionLabel
    val cardLabel: TextStyle get() = rowName
    val cardAccount: TextStyle get() = rowAccount
    val rowTitle: TextStyle get() = settingLabel
    val rowText: TextStyle get() = settingDescription
    val dialogTitle: TextStyle get() = barTitle
    val dialogText: TextStyle get() = sheetDescription
    val pillToggle: TextStyle get() = segment
    val chip: TextStyle get() = pillLabel
    val tag: TextStyle get() = rowTag
    val buttonSmall: TextStyle get() = textButtonStrong
    val bulkButton: TextStyle get() = actionLabel
}

val LocalSheshTypography = staticCompositionLocalOf { SheshTypography() }

fun materialTypography(type: SheshTypography): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = HeeboFamily),
        displayMedium = base.displayMedium.copy(fontFamily = HeeboFamily),
        displaySmall = base.displaySmall.copy(fontFamily = HeeboFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = HeeboFamily, fontWeight = FontWeight.Bold),
        headlineMedium = type.pageTitle,
        headlineSmall = type.appName,
        titleLarge = type.authHeading,
        titleMedium = type.barTitle,
        titleSmall = type.rowName,
        bodyLarge = type.body,
        bodyMedium = type.bodySmall,
        bodySmall = type.caption,
        labelLarge = type.button,
        labelMedium = type.segment,
        labelSmall = type.sectionLabel,
    )
}

package app.obol.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Tabular numerals ("tnum") on every style so figures line up in columns
 * and animated amounts don't jitter as digits change width.
 */
private const val TABULAR = "tnum"

private fun TextStyle.tabular() = copy(fontFeatureSettings = TABULAR)

private val base = Typography()

val ObolTypography = Typography(
    displayLarge = base.displayLarge.tabular().copy(fontWeight = FontWeight.Light),
    displayMedium = base.displayMedium.tabular().copy(fontWeight = FontWeight.Normal, letterSpacing = (-0.5).sp),
    displaySmall = base.displaySmall.tabular().copy(letterSpacing = (-0.25).sp),
    headlineLarge = base.headlineLarge.tabular(),
    headlineMedium = base.headlineMedium.tabular(),
    headlineSmall = base.headlineSmall.tabular(),
    titleLarge = base.titleLarge.tabular(),
    titleMedium = base.titleMedium.tabular().copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.tabular(),
    bodyLarge = base.bodyLarge.tabular(),
    bodyMedium = base.bodyMedium.tabular(),
    bodySmall = base.bodySmall.tabular(),
    labelLarge = base.labelLarge.tabular(),
    labelMedium = base.labelMedium.tabular(),
    labelSmall = base.labelSmall.tabular(),
)

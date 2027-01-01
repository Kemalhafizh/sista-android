package com.sultanagung1.sista.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.sultanagung1.sista.core.ui.R

/*
 * Plus Jakarta Sans, bundled (variable font, OFL - see FONT-LICENSE-OFL.txt).
 * Bundled rather than downloaded so text looks the same offline, on devices
 * without Play Services, and in screenshot tests.
 */
@OptIn(ExperimentalTextApi::class)
private fun jakarta(weight: Int) = Font(
    resId = R.font.plus_jakarta_sans,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val PlusJakartaSans = FontFamily(
    jakarta(400),
    jakarta(500),
    jakarta(600),
    jakarta(700),
)

private fun style(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
    fontFamily = PlusJakartaSans,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight,
    letterSpacing = tracking.em,
)

/** Apple HIG iOS 27 calibrated type scale: crisp Large Title (34sp), Apple 17sp Body, emphasized weights. */
internal val SistaTypography = Typography(
    displayLarge = style(48, 56, FontWeight.Bold, -0.025),
    displayMedium = style(40, 48, FontWeight.Bold, -0.022),
    displaySmall = style(34, 41, FontWeight.Bold, -0.02),
    headlineLarge = style(28, 34, FontWeight.Bold, -0.018),
    headlineMedium = style(22, 28, FontWeight.Bold, -0.012),
    headlineSmall = style(20, 25, FontWeight.SemiBold, -0.01),
    titleLarge = style(17, 22, FontWeight.SemiBold, -0.01),
    titleMedium = style(16, 22, FontWeight.SemiBold, -0.005),
    titleSmall = style(15, 20, FontWeight.Medium),
    bodyLarge = style(17, 23, FontWeight.Normal),
    bodyMedium = style(15, 20, FontWeight.Normal),
    bodySmall = style(13, 18, FontWeight.Normal),
    labelLarge = style(15, 20, FontWeight.SemiBold),
    labelMedium = style(13, 18, FontWeight.Medium),
    labelSmall = style(11, 14, FontWeight.Medium),
)

/** Tabular (fixed-width) numerals so scores, clocks, and rupiah figures align vertically. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

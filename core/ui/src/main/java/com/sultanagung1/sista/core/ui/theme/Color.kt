package com.sultanagung1.sista.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/*
 * SISTA iOS-Standard (Apple HIG / iOS 27 & iPadOS 27) colour system.
 *
 * Canvas uses Apple System Grouped light (#F2F2F7) and true OLED dark (#000000)
 * so pure white (#FFFFFF) and elevated graphite (#1C1C1E) inset grouped cards
 * separate cleanly without heavy borders. Floating Liquid Glass chrome uses
 * less-transparent frosted surfaces (#FFFFFF light / lighter dark glass #323236
 * in dark mode) with defined edges and recessed selected pills (#0D3828 dark).
 * Heritage Sultan Agung emerald (#006B4F light / #30D18D dark) serves as the
 * unified tint color across Android Hanyakra and the upcoming iOS SwiftUI app.
 * Every role pair (x / onX) meets WCAG AA (4.5:1) for body text in both themes.
 */

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF006B4F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE3F4EE),
    onPrimaryContainer = Color(0xFF004431),
    inversePrimary = Color(0xFF30D18D),
    secondary = Color(0xFF3C574D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE4EFEA),
    onSecondaryContainer = Color(0xFF132C22),
    tertiary = Color(0xFF9A5B00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFDF3DF),
    onTertiaryContainer = Color(0xFF3D2300),
    error = Color(0xFFD70015),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFECEE),
    onErrorContainer = Color(0xFF5A0009),
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFF2F2F7),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFE5E5EA),
    onSurfaceVariant = Color(0xFF5C5C62),
    surfaceTint = Color(0xFF006B4F),
    inverseSurface = Color(0xFF1C1C1E),
    inverseOnSurface = Color(0xFFF2F2F7),
    outline = Color(0xFF8E8E93),
    outlineVariant = Color(0xFFDCDCE2),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE5E5EA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F7FA),
    surfaceContainer = Color(0xFFEFEFF4),
    surfaceContainerHigh = Color(0xFFE5E5EA),
    surfaceContainerHighest = Color(0xFFD1D1D6),
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF30D18D),
    onPrimary = Color(0xFF00291B),
    primaryContainer = Color(0xFF0D3828),
    onPrimaryContainer = Color(0xFFB8F5D8),
    inversePrimary = Color(0xFF006B4F),
    secondary = Color(0xFFA8BEB4),
    onSecondary = Color(0xFF172E25),
    secondaryContainer = Color(0xFF233830),
    onSecondaryContainer = Color(0xFFD6E8DF),
    tertiary = Color(0xFFFFB340),
    onTertiary = Color(0xFF362000),
    tertiaryContainer = Color(0xFF442C08),
    onTertiaryContainer = Color(0xFFFFE3B3),
    error = Color(0xFFFF6961),
    onError = Color(0xFF450004),
    errorContainer = Color(0xFF4A1417),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF242426),
    onSurfaceVariant = Color(0xFF98989F),
    surfaceTint = Color(0xFF30D18D),
    inverseSurface = Color(0xFFF2F2F7),
    inverseOnSurface = Color(0xFF1C1C1E),
    outline = Color(0xFF636366),
    outlineVariant = Color(0xFF303034),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF323236),
    surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF1C1C1E),
    surfaceContainerLow = Color(0xFF242426),
    surfaceContainer = Color(0xFF2C2C2E),
    surfaceContainerHigh = Color(0xFF3A3A3C),
    surfaceContainerHighest = Color(0xFF48484A),
)

/**
 * Status colours aligned with Apple HIG semantic system tints. Used by [StatusTone]
 * (pills, banners, stat tiles) so every semantic badge stays coherent across Android & iOS.
 */
@Immutable
data class ExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val onInfo: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
)

internal val LightExtendedColors = ExtendedColors(
    success = Color(0xFF1E7E34),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFE3F5E8),
    onSuccessContainer = Color(0xFF0A3A18),
    warning = Color(0xFFA35200),
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFFFF2E0),
    onWarningContainer = Color(0xFF452100),
    info = Color(0xFF0066D6),
    onInfo = Color(0xFFFFFFFF),
    infoContainer = Color(0xFFE5F1FF),
    onInfoContainer = Color(0xFF002D66),
)

internal val DarkExtendedColors = ExtendedColors(
    success = Color(0xFF32D74B),
    onSuccess = Color(0xFF00330D),
    successContainer = Color(0xFF10381A),
    onSuccessContainer = Color(0xFFB8F5C3),
    warning = Color(0xFFFF9F0A),
    onWarning = Color(0xFF382000),
    warningContainer = Color(0xFF422905),
    onWarningContainer = Color(0xFFFFE0B0),
    info = Color(0xFF409CFF),
    onInfo = Color(0xFF00295C),
    infoContainer = Color(0xFF0E2B4D),
    onInfoContainer = Color(0xFFCFE6FF),
)

internal val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

// Display preferences (DisplayPreferences.kt) - kept here with every other colour.

/** Deeper OLED card steps when AMOLED preference is toggled on dark screens. */
internal fun ColorScheme.amoledBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color(0xFF121214),
    surfaceContainerLow = Color(0xFF1A1A1D),
    surfaceContainer = Color(0xFF222225),
    surfaceContainerHigh = Color(0xFF2C2C30),
    surfaceContainerHighest = Color(0xFF36363A),
)

/** Text at full strength (no muted grey) and outlines that read as crisp lines. */
internal fun ColorScheme.highContrast(dark: Boolean): ColorScheme {
    val ink = if (dark) Color.White else Color.Black
    return copy(
        onBackground = ink,
        onSurface = ink,
        onSurfaceVariant = ink,
        outline = ink,
        outlineVariant = if (dark) Color(0xFFC7C7CC) else Color(0xFF3A3A3C),
    )
}

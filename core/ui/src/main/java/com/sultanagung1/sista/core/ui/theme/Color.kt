package com.sultanagung1.sista.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/*
 * SISTA colour system.
 *
 * Brand: Sultan Agung emerald as primary, a warm gold as tertiary (used
 * sparingly: highlights, achievements), and quiet green-tinted neutrals.
 * Every role pair (x / onX) meets WCAG AA (4.5:1) for body text in both
 * themes. Screens never reference these hex values directly: they use
 * MaterialTheme.colorScheme roles or SistaTheme.extendedColors.
 */

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF06684C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCF2E9),
    onPrimaryContainer = Color(0xFF044432),
    inversePrimary = Color(0xFF56CF9E),
    secondary = Color(0xFF445D53),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1ECE7),
    onSecondaryContainer = Color(0xFF162C23),
    tertiary = Color(0xFF8C5D08),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFAF0DA),
    onTertiaryContainer = Color(0xFF2D1B00),
    error = Color(0xFFB81D24),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCEDEC),
    onErrorContainer = Color(0xFF4B070B),
    background = Color(0xFFF6F5F0),
    onBackground = Color(0xFF141815),
    surface = Color(0xFFF6F5F0),
    onSurface = Color(0xFF141815),
    surfaceVariant = Color(0xFFE3E0D7),
    onSurfaceVariant = Color(0xFF4B524D),
    surfaceTint = Color(0xFF06684C),
    inverseSurface = Color(0xFF282D2A),
    inverseOnSurface = Color(0xFFF2F1EC),
    outline = Color(0xFF707772),
    outlineVariant = Color(0xFFDAD7CC),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFBFBF8),
    surfaceDim = Color(0xFFE1DFD6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEECE5),
    surfaceContainer = Color(0xFFE9E7DF),
    surfaceContainerHigh = Color(0xFFE3E0D7),
    surfaceContainerHighest = Color(0xFFDCD9CF),
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF56CF9E),
    onPrimary = Color(0xFF023424),
    primaryContainer = Color(0xFF0A3D2C),
    onPrimaryContainer = Color(0xFFB4F1D5),
    inversePrimary = Color(0xFF06684C),
    secondary = Color(0xFFAEBEB6),
    onSecondary = Color(0xFF1E3029),
    secondaryContainer = Color(0xFF2A3D35),
    onSecondaryContainer = Color(0xFFD8E6DF),
    tertiary = Color(0xFFE4B95E),
    onTertiary = Color(0xFF3A2500),
    tertiaryContainer = Color(0xFF4D3408),
    onTertiaryContainer = Color(0xFFFCE6B8),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF5A1519),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0E1110),
    onBackground = Color(0xFFECEEEB),
    surface = Color(0xFF0E1110),
    onSurface = Color(0xFFECEEEB),
    surfaceVariant = Color(0xFF262D2A),
    onSurfaceVariant = Color(0xFFA7B0AA),
    surfaceTint = Color(0xFF56CF9E),
    inverseSurface = Color(0xFFECEEEB),
    inverseOnSurface = Color(0xFF222724),
    outline = Color(0xFF88928B),
    outlineVariant = Color(0xFF2D3531),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2E3532),
    surfaceDim = Color(0xFF0B0E0D),
    surfaceContainerLowest = Color(0xFF151917),
    surfaceContainerLow = Color(0xFF1A1F1D),
    surfaceContainer = Color(0xFF1F2522),
    surfaceContainerHigh = Color(0xFF252B28),
    surfaceContainerHighest = Color(0xFF2C3330),
)

/**
 * Status colours Material 3 does not have roles for. Used by [StatusTone]
 * (pills, banners, stat tiles) so "Hadir", "Terlambat", "Lunas", "Jatuh
 * tempo"… look the same on every screen.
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
    success = Color(0xFF0F6B43),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFE3F4EC),
    onSuccessContainer = Color(0xFF053821),
    warning = Color(0xFF8A5804),
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFFAF0DA),
    onWarningContainer = Color(0xFF3E2600),
    info = Color(0xFF1A5699),
    onInfo = Color(0xFFFFFFFF),
    infoContainer = Color(0xFFE6EFFB),
    onInfoContainer = Color(0xFF09284D),
)

internal val DarkExtendedColors = ExtendedColors(
    success = Color(0xFF6ED5A2),
    onSuccess = Color(0xFF003820),
    successContainer = Color(0xFF0E3A28),
    onSuccessContainer = Color(0xFFC2F0D8),
    warning = Color(0xFFE5BA5B),
    onWarning = Color(0xFF3B2800),
    warningContainer = Color(0xFF43310D),
    onWarningContainer = Color(0xFFFAE3AE),
    info = Color(0xFF91BCFF),
    onInfo = Color(0xFF002E61),
    infoContainer = Color(0xFF143359),
    onInfoContainer = Color(0xFFD6E6FF),
)

internal val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

// Display preferences (DisplayPreferences.kt) - kept here with every other colour.

/** True black behind everything, so OLED pixels switch off; cards stay a step above it. */
internal fun ColorScheme.amoledBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color(0xFF0E1110),
    surfaceContainerLow = Color(0xFF131815),
    surfaceContainer = Color(0xFF171D1A),
    surfaceContainerHigh = Color(0xFF1D2420),
    surfaceContainerHighest = Color(0xFF242C27),
)

/** Text at full strength (no muted grey) and outlines that read as lines. */
internal fun ColorScheme.highContrast(dark: Boolean): ColorScheme {
    val ink = if (dark) Color.White else Color.Black
    return copy(
        onBackground = ink,
        onSurface = ink,
        onSurfaceVariant = ink,
        outline = ink,
        outlineVariant = if (dark) Color(0xFFB8C2BC) else Color(0xFF3F4944),
    )
}

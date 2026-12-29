package com.sultanagung1.sista.core.designsystem

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.sultanagung1.sista.core.accessibility.*
import com.sultanagung1.sista.core.designsystem.tokens.SulaoneRadiusTokens

/**
 * MaterialTheme.shapes formally sourced from [SulaoneRadiusTokens]
 * (which already existed but, like several other tokens in that
 * file, had zero real call sites anywhere in the app until now). Only
 * `small`/`medium`/`large` are overridden - those three happen to already
 * equal Compose's own M3 defaults (8dp/12dp/16dp), so this is a genuine
 * zero-visual-change wiring, not a redesign. `extraSmall` (M3 default 4dp)
 * and `extraLarge` (M3 default 28dp, and asymmetric top-only in some
 * components like bottom sheets) are deliberately left at Compose's
 * defaults rather than mapped to a same-named SulaoneRadiusTokens value
 * that would actually change their rendered corner radius - that's a real
 * design decision for a later, dedicated pass, not an accidental side
 * effect of this token-wiring commit.
 */
private val SulaoneShapes = Shapes(
    small = RoundedCornerShape(SulaoneRadiusTokens.sm),
    medium = RoundedCornerShape(SulaoneRadiusTokens.md),
    large = RoundedCornerShape(SulaoneRadiusTokens.lg)
)

val DarkColorScheme = darkColorScheme(
    primary = Emerald400,
    onPrimary = Color(0xFF00291B),
    primaryContainer = Color(0xFF0D3828),
    onPrimaryContainer = Emerald100,
    secondary = Gold400,
    onSecondary = Color(0xFF362000),
    secondaryContainer = Gold800,
    onSecondaryContainer = Gold200,
    background = SulaCanvasDark,
    onBackground = SulaInkDark,
    surface = SulaSurfaceDark,
    onSurface = SulaInkDark,
    surfaceVariant = SulaSurfaceLowDark,
    onSurfaceVariant = SulaInkMutedDark,
    surfaceDim = Color(0xFF000000),
    surfaceBright = SulaSurfaceHighestDark,
    surfaceContainerLowest = SulaSurfaceDark,
    surfaceContainerLow = SulaSurfaceLowDark,
    surfaceContainer = SulaSurfaceHighDark,
    surfaceContainerHigh = SulaSurfaceHighestDark,
    surfaceContainerHighest = Color(0xFF48484A),
    outline = Color(0xFF636366),
    outlineVariant = SulaOutlineDark,
    error = Color(0xFFFF6961),
    onError = Color(0xFF450004),
)

val LightColorScheme = lightColorScheme(
    primary = Emerald700,
    onPrimary = CardSurfaceLight,
    primaryContainer = Emerald50,
    onPrimaryContainer = Emerald800,
    secondary = Gold600,
    onSecondary = CardSurfaceLight,
    secondaryContainer = Gold100,
    onSecondaryContainer = Gold900,
    background = SulaPaperLight,
    onBackground = SulaInkLight,
    surface = CardSurfaceLight,
    onSurface = SulaInkLight,
    surfaceVariant = SulaSurfaceContainerLight,
    onSurfaceVariant = SulaInkMutedLight,
    surfaceDim = SulaSurfaceContainerLight,
    surfaceBright = CardSurfaceLight,
    surfaceContainerLowest = CardSurfaceLight,
    surfaceContainerLow = Color(0xFFF7F7FA),
    surfaceContainer = SulaSurfaceSubtleLight,
    surfaceContainerHigh = SulaSurfaceContainerLight,
    surfaceContainerHighest = Color(0xFFD1D1D6),
    outline = Color(0xFF8E8E93),
    outlineVariant = SulaOutlineLight,
    error = AccentRose,
    onError = CardSurfaceLight,
)

val AmoledColorScheme = darkColorScheme(
    primary = Emerald400,
    onPrimary = Color(0xFF00291B),
    primaryContainer = Color(0xFF0D3828),
    onPrimaryContainer = Emerald100,
    secondary = Gold400,
    onSecondary = Color(0xFF362000),
    secondaryContainer = Gold800,
    onSecondaryContainer = Gold200,
    background = Color.Black,
    onBackground = SulaInkDark,
    surface = Color(0xFF121214),
    onSurface = SulaInkDark,
    surfaceVariant = Color(0xFF222225),
    onSurfaceVariant = Color(0xFFD1D1D6),
    surfaceDim = Color.Black,
    surfaceBright = Color(0xFF36363A),
    surfaceContainerLowest = Color(0xFF121214),
    surfaceContainerLow = Color(0xFF1A1A1D),
    surfaceContainer = Color(0xFF222225),
    surfaceContainerHigh = Color(0xFF2C2C30),
    surfaceContainerHighest = Color(0xFF36363A),
    outline = Color(0xFF636366),
    outlineVariant = SulaOutlineDark,
    error = Color(0xFFFF6961),
    onError = Color(0xFF450004),
)

val HighContrastColorScheme = darkColorScheme(
    primary = Emerald400,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF0A3D2C),
    onPrimaryContainer = Color.White,
    secondary = Gold400,
    onSecondary = Color.Black,
    secondaryContainer = Gold800,
    onSecondaryContainer = Color.White,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1B201E),
    onSurfaceVariant = Color.White,
    surfaceDim = Color.Black,
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0E1110),
    surfaceContainer = Color(0xFF151917),
    surfaceContainerHigh = Color(0xFF1F2522),
    surfaceContainerHighest = Color(0xFF2D3531),
    outline = Color.White,
    outlineVariant = Color(0xFFB8C2BC),
    error = Color(0xFFFF8A80),
    onError = Color.Black,
)

enum class ThemePreset { Default, NightStudy, ExamMode, RamadhanGold }

val NightStudyColorScheme = darkColorScheme(
    primary = Color(0xFF80CBC4),
    onPrimary = Color(0xFF00332C),
    primaryContainer = Color(0xFF004D40),
    onPrimaryContainer = Color(0xFFB2DFDB),
    secondary = Gold400,
    background = SulaCanvasDark,
    surface = SulaSurfaceDark,
    onBackground = SulaInkDark,
    onSurface = SulaInkDark,
    surfaceDim = Color(0xFF090C0B),
    surfaceBright = Color(0xFF26302B),
    surfaceContainerLowest = SulaCanvasDark,
    surfaceContainerLow = SulaSurfaceDark,
    surfaceContainer = SulaSurfaceLowDark,
    surfaceContainerHigh = SulaSurfaceHighDark,
    surfaceContainerHighest = SulaSurfaceHighestDark,
    outline = SulaOutlineDark
)

val ExamModeColorScheme = lightColorScheme(
    primary = AccentBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6EFFB),
    onPrimaryContainer = Color(0xFF09284D),
    secondary = AccentRose,
    background = SulaPaperLight,
    surface = Color.White,
    onBackground = SulaInkLight,
    onSurface = SulaInkLight,
    surfaceDim = SulaOutlineLight,
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = SulaPaperLight,
    surfaceContainer = SulaSurfaceSubtleLight,
    surfaceContainerHigh = SulaSurfaceHighLight,
    surfaceContainerHighest = SulaOutlineLight,
    outline = SulaOutlineLight
)

val RamadhanGoldColorScheme = darkColorScheme(
    primary = Gold400,
    onPrimary = Color(0xFF2D2000),
    primaryContainer = Gold800,
    onPrimaryContainer = Gold100,
    secondary = Emerald400,
    background = Color(0xFF0D1612),
    surface = Color(0xFF14211B),
    onBackground = Color(0xFFFDF8EE),
    onSurface = Color(0xFFFDF8EE),
    surfaceDim = Color(0xFF09100D),
    surfaceBright = Color(0xFF243A30),
    surfaceContainerLowest = Color(0xFF0D1612),
    surfaceContainerLow = Color(0xFF101B16),
    surfaceContainer = Color(0xFF14211B),
    surfaceContainerHigh = Color(0xFF1B2C24),
    surfaceContainerHighest = Color(0xFF243A30),
    outline = Gold600
)

@Composable
fun SulaoneTheme(
    contextualPreset: ThemePreset = ThemePreset.Default,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    isHighContrast: Boolean = false,
    dynamicColor: Boolean = false,
    fontScale: Float = 1.0f,
    isDyslexicFriendly: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK, AppThemeMode.AMOLED_BLACK, AppThemeMode.HIGH_CONTRAST -> true
    }

    val colorScheme = when {
        dynamicColor && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S -> {
            if (isDark) androidx.compose.material3.dynamicDarkColorScheme(context) else androidx.compose.material3.dynamicLightColorScheme(context)
        }
        contextualPreset == ThemePreset.NightStudy -> NightStudyColorScheme
        contextualPreset == ThemePreset.ExamMode -> ExamModeColorScheme
        contextualPreset == ThemePreset.RamadhanGold -> RamadhanGoldColorScheme
        themeMode == AppThemeMode.LIGHT -> LightColorScheme
        themeMode == AppThemeMode.DARK -> DarkColorScheme
        themeMode == AppThemeMode.AMOLED_BLACK -> AmoledColorScheme
        themeMode == AppThemeMode.HIGH_CONTRAST || isHighContrast -> HighContrastColorScheme
        isDark -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity
            activity?.window?.let { window ->
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !isDark
                insetsController.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    val extendedColors = when {
        contextualPreset == ThemePreset.RamadhanGold -> SulaoneExtendedColors(
            islamicGreen = Emerald400,
            islamicGold = Gold400,
            successGreen = Emerald300,
            warningAmber = Gold400,
            dangerRose = AccentRose,
            cardGradientStart = Emerald900,
            cardGradientEnd = Gold800,
            surfaceSubtle = Color(0xFF14211B),
            borderSubtle = Gold700
        )
        contextualPreset == ThemePreset.ExamMode -> SulaoneExtendedColors(
            islamicGreen = AccentBlue,
            islamicGold = Gold600,
            successGreen = AccentGreen,
            warningAmber = AccentAmber,
            dangerRose = AccentRose,
            cardGradientStart = AccentBlue,
            cardGradientEnd = Color(0xFF09284D),
            surfaceSubtle = SulaSurfaceSubtleLight,
            borderSubtle = SulaOutlineLight
        )
        themeMode == AppThemeMode.AMOLED_BLACK -> SulaoneExtendedColors(
            islamicGreen = Emerald400,
            islamicGold = Gold400,
            successGreen = Emerald300,
            warningAmber = Gold400,
            dangerRose = Color(0xFFFFB4AB),
            cardGradientStart = Emerald950,
            cardGradientEnd = Color.Black,
            surfaceSubtle = SulaCanvasDark,
            borderSubtle = SulaOutlineDark
        )
        isDark -> SulaoneExtendedColors(
            islamicGreen = Emerald400,
            islamicGold = Gold400,
            successGreen = Emerald300,
            warningAmber = Gold400,
            dangerRose = Color(0xFFFFB4AB),
            cardGradientStart = Emerald900,
            cardGradientEnd = SulaSurfaceDark,
            surfaceSubtle = SulaSurfaceLowDark,
            borderSubtle = SulaOutlineDark
        )
        else -> SulaoneExtendedColors(
            islamicGreen = Emerald700,
            islamicGold = Gold600,
            successGreen = AccentGreen,
            warningAmber = AccentAmber,
            dangerRose = AccentRose,
            cardGradientStart = Emerald900,
            cardGradientEnd = Emerald800,
            surfaceSubtle = SulaSurfaceSubtleLight,
            borderSubtle = SulaOutlineLight
        )
    }

    val density = LocalDensity.current
    val customDensity = Density(
        density = density.density,
        fontScale = FontScaleManager.calculateEffectiveFontScale(density.fontScale, fontScale)
    )
    val typography = if (isDyslexicFriendly) DyslexicTypography else SulaoneTypography

    CompositionLocalProvider(
        LocalDensity provides customDensity,
        LocalSulaoneColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = SulaoneShapes,
            content = content
        )
    }
}

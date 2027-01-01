package com.sultanagung1.sista.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// SULAONE iOS-Standard (Apple HIG iOS 27 / iPadOS 27) Brand Palette (synced 1:1 with core/ui and Web Sulaone)
val Emerald950 = Color(0xFF001A12)
val Emerald900 = Color(0xFF00291B)
val Emerald800 = Color(0xFF004431)
val Emerald700 = Color(0xFF006B4F) // Heritage Cupertino Emerald Primary Tint
val Emerald600 = Color(0xFF007D5C)
val Emerald500 = Color(0xFF1E7E34)
val Emerald400 = Color(0xFF30D18D) // Dark Mode OLED Cupertino Emerald
val Emerald300 = Color(0xFF5EE0A7)
val Emerald200 = Color(0xFF8BEAC0)
val Emerald100 = Color(0xFFB8F5D8)
val Emerald50 = Color(0xFFE3F4EE)

val Gold900 = Color(0xFF3D2300)
val Gold800 = Color(0xFF442C08)
val Gold700 = Color(0xFF7A4800)
val Gold600 = Color(0xFF9A5B00) // Wakaf Gold Accent
val Gold500 = Color(0xFFC67A00)
val Gold400 = Color(0xFFFFB340) // Dark Mode Apple Amber Gold
val Gold300 = Color(0xFFFFCC78)
val Gold200 = Color(0xFFFFE3B3)
val Gold100 = Color(0xFFFDF3DF)
val Gold50 = Color(0xFFFFFBF2)

// Apple HIG System Grouped Neutrals (Light: #F2F2F7/#FFFFFF, Dark: #000000/#1C1C1E)
val SulaPaperLight = Color(0xFFF2F2F7)
val SulaSurfaceSubtleLight = Color(0xFFEFEFF4)
val SulaSurfaceContainerLight = Color(0xFFE5E5EA)
val SulaSurfaceHighLight = Color(0xFFD8D8DF)
val SulaOutlineLight = Color(0xFFDCDCE2)
val SulaInkLight = Color(0xFF000000)
val SulaInkMutedLight = Color(0xFF5C5C62)

val SulaCanvasDark = Color(0xFF000000)
val SulaSurfaceDark = Color(0xFF1C1C1E)
val SulaSurfaceLowDark = Color(0xFF242426)
val SulaSurfaceHighDark = Color(0xFF2C2C2E)
val SulaSurfaceHighestDark = Color(0xFF3A3A3C)
val SulaOutlineDark = Color(0xFF303034)
val SulaInkDark = Color(0xFFFFFFFF)
val SulaInkMutedDark = Color(0xFF98989F)

val Slate950 = Color(0xFF000000)
val Slate900 = Color(0xFF1C1C1E)
val Slate850 = Color(0xFF1C1C1E)
val Slate800 = Color(0xFF2C2C2E)
val Slate700 = Color(0xFF3A3A3C)
val Slate600 = Color(0xFF5C5C62)
val Slate500 = Color(0xFF636366)
val Slate400 = Color(0xFF8E8E93)
val Slate300 = Color(0xFFAEAEB2)
val Slate200 = Color(0xFFD1D1D6)
val Slate100 = Color(0xFFEFEFF4)
val Slate50 = Color(0xFFF2F2F7)

val AccentBlue = Color(0xFF0066D6)
val AccentPurple = Color(0xFF5856D6)
val AccentAmber = Color(0xFFA35200)
val AccentRose = Color(0xFFD70015)
val AccentGreen = Color(0xFF1E7E34)
val AccentCyan = Color(0xFF007A8C)

// iOS 27 Liquid Glass / Frosted Chrome Tokens (less transparent by default, lighter dark glass)
val GlassLight = Color(0xF5FFFFFF)
val GlassLightElevated = Color(0xFFFFFFFF)
val GlassBorderLight = Color(0xFFC8C8D0)
val GlassDark = Color(0xF5323236)
val GlassDarkElevated = Color(0xFF3A3A3E)
val GlassBorderDark = Color(0xFF4A4A4F)

// Soft Semantic Tints (preserved symbol names for legacy callers)
val EmeraldGlow = Color(0x1F006B4F)
val GoldGlow = Color(0x1F9A5B00)
val SapphireGlow = Color(0x1F0066D6)
val RoseGlow = Color(0x1FD70015)
val PurpleGlow = Color(0x1F5856D6)

// True OLED Dark Tokens (aligned with core/ui DarkColors)
val ObsidianBackground = SulaCanvasDark
val ObsidianSurface = SulaSurfaceDark
val ObsidianCard = SulaSurfaceLowDark
val ObsidianCardBorder = SulaOutlineDark

val CardSurfaceLight = Color(0xFFFFFFFF)
val CardSurfaceDark = SulaSurfaceDark
val BackgroundLight = SulaPaperLight
val BackgroundDark = SulaCanvasDark

// Institutional Surface Accents
val GoldShimmer = Color(0xFFFFE3B3)
val EmeraldSheen = Color(0xFF30D18D)
val IslamicArchBorder = Color(0x339A5B00)
val CardShadowSubtle = Color(0x10000000)
val FloatingNavBgLight = Color(0xF5FFFFFF)
val FloatingNavBgDark = Color(0xF5323236)
val FloatingNavBorderLight = GlassBorderLight
val FloatingNavBorderDark = GlassBorderDark

fun Color.isDark(): Boolean = (0.299f * red + 0.587f * green + 0.114f * blue) < 0.5f

/**
 * Extended semantic color tokens specific to Sulaone (SMA Islam Sultan Agung 1 Semarang).
 * Aligned with Web Sulaone and core/ui light/dark themes.
 */
data class SulaoneExtendedColors(
    val islamicGreen: Color,
    val islamicGold: Color,
    val successGreen: Color,
    val warningAmber: Color,
    val dangerRose: Color,
    val cardGradientStart: Color,
    val cardGradientEnd: Color,
    val infoBlue: Color = AccentBlue,
    val brandPurple: Color = AccentPurple,
    val surfaceSubtle: Color = SulaSurfaceSubtleLight,
    val borderSubtle: Color = SulaOutlineLight
)

val LocalSulaoneColors = staticCompositionLocalOf {
    SulaoneExtendedColors(
        islamicGreen = Emerald700,
        islamicGold = Gold600,
        successGreen = AccentGreen,
        warningAmber = AccentAmber,
        dangerRose = AccentRose,
        cardGradientStart = Emerald900,
        cardGradientEnd = Emerald800,
        infoBlue = AccentBlue,
        brandPurple = AccentPurple,
        surfaceSubtle = SulaSurfaceSubtleLight,
        borderSubtle = SulaOutlineLight
    )
}

val MaterialTheme.extendedColors: SulaoneExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalSulaoneColors.current



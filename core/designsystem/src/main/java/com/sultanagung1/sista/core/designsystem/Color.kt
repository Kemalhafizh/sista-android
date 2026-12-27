package com.sultanagung1.sista.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// SULAONE Unified Brand Palette (aligned with Web Sulaone and core/ui)
val Emerald950 = Color(0xFF0A1310)
val Emerald900 = Color(0xFF0F1D18)
val Emerald800 = Color(0xFF044432)
val Emerald700 = Color(0xFF06684C) // Heritage Emerald Primary Brand
val Emerald600 = Color(0xFF107047)
val Emerald500 = Color(0xFF0F6B43)
val Emerald400 = Color(0xFF56CF9E) // Dark Mode Heritage Emerald
val Emerald300 = Color(0xFF6ED5A2)
val Emerald200 = Color(0xFF8BE2BA)
val Emerald100 = Color(0xFFB4F1D5)
val Emerald50 = Color(0xFFDCF2E9)

val Gold900 = Color(0xFF2D1B00)
val Gold800 = Color(0xFF4D3408)
val Gold700 = Color(0xFF704A06)
val Gold600 = Color(0xFF8C5D08) // Wakaf Gold Accent
val Gold500 = Color(0xFFC89328)
val Gold400 = Color(0xFFE4B95E) // Dark Mode Wakaf Gold
val Gold300 = Color(0xFFF4DC9F)
val Gold200 = Color(0xFFFCE6B8)
val Gold100 = Color(0xFFFAF0DA)
val Gold50 = Color(0xFFFDF8EE)

// SULAONE Manuscript Paper & Obsidian Forest Neutrals
val SulaPaperLight = Color(0xFFF6F5F0)
val SulaSurfaceSubtleLight = Color(0xFFEEECE5)
val SulaSurfaceContainerLight = Color(0xFFE9E7DF)
val SulaSurfaceHighLight = Color(0xFFE3E0D7)
val SulaOutlineLight = Color(0xFFDAD7CC)
val SulaInkLight = Color(0xFF141815)
val SulaInkMutedLight = Color(0xFF4B524D)

val SulaCanvasDark = Color(0xFF0E1110)
val SulaSurfaceDark = Color(0xFF151917)
val SulaSurfaceLowDark = Color(0xFF1A1F1D)
val SulaSurfaceHighDark = Color(0xFF1F2522)
val SulaSurfaceHighestDark = Color(0xFF252B28)
val SulaOutlineDark = Color(0xFF2D3531)
val SulaInkDark = Color(0xFFECEEEB)
val SulaInkMutedDark = Color(0xFFA7B0AA)

val Slate950 = Color(0xFF0E1110)
val Slate900 = Color(0xFF0F172A)
val Slate850 = Color(0xFF151917)
val Slate800 = Color(0xFF1F2522)
val Slate700 = Color(0xFF2D3531)
val Slate600 = Color(0xFF4B524D)
val Slate500 = Color(0xFF646D67)
val Slate400 = Color(0xFF88928B)
val Slate300 = Color(0xFFA7B0AA)
val Slate200 = Color(0xFFE2E8F0)
val Slate100 = Color(0xFFEEECE5)
val Slate50 = Color(0xFFF8FAFC)

val AccentBlue = Color(0xFF1A5699)
val AccentPurple = Color(0xFF5B4B8A)
val AccentAmber = Color(0xFF8A5804)
val AccentRose = Color(0xFFB81D24)
val AccentGreen = Color(0xFF0F6B43)
val AccentCyan = Color(0xFF0F6B6B)

// Calm Flat Surface Tokens (preserved symbol names for legacy callers)
val GlassLight = Color(0xF5FFFFFF)
val GlassLightElevated = Color(0xFFFFFFFF)
val GlassBorderLight = Color(0xFFDAD7CC)
val GlassDark = Color(0xF2151917)
val GlassDarkElevated = Color(0xFF1A1F1D)
val GlassBorderDark = Color(0xFF2D3531)

// Soft Semantic Tints (preserved symbol names for legacy callers)
val EmeraldGlow = Color(0x2606684C)
val GoldGlow = Color(0x26C89328)
val SapphireGlow = Color(0x261A5699)
val RoseGlow = Color(0x26B81D24)
val PurpleGlow = Color(0x265B4B8A)

// Obsidian Forest Dark Tokens (aligned with core/ui DarkColors)
val ObsidianBackground = SulaCanvasDark
val ObsidianSurface = SulaSurfaceDark
val ObsidianCard = SulaSurfaceLowDark
val ObsidianCardBorder = SulaOutlineDark

val CardSurfaceLight = Color(0xFFFFFFFF)
val CardSurfaceDark = SulaSurfaceDark
val BackgroundLight = SulaPaperLight
val BackgroundDark = SulaCanvasDark

// Institutional Surface Accents
val GoldShimmer = Color(0xFFFCE6B8)
val EmeraldSheen = Color(0xFF56CF9E)
val IslamicArchBorder = Color(0x40C89328)
val CardShadowSubtle = Color(0x10141815)
val FloatingNavBgLight = Color(0xFFFFFFFF)
val FloatingNavBgDark = SulaSurfaceDark
val FloatingNavBorderLight = SulaOutlineLight
val FloatingNavBorderDark = SulaOutlineDark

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



package com.sultanagung1.sista.designsystem

import androidx.compose.ui.graphics.Color
import com.sultanagung1.sista.core.designsystem.BackgroundDark
import com.sultanagung1.sista.core.designsystem.BackgroundLight
import com.sultanagung1.sista.core.designsystem.CardSurfaceDark
import com.sultanagung1.sista.core.designsystem.DarkColorScheme
import com.sultanagung1.sista.core.designsystem.Emerald400
import com.sultanagung1.sista.core.designsystem.Emerald700
import com.sultanagung1.sista.core.designsystem.Gold400
import com.sultanagung1.sista.core.designsystem.Gold600
import com.sultanagung1.sista.core.designsystem.HighContrastColorScheme
import com.sultanagung1.sista.core.designsystem.LightColorScheme
import com.sultanagung1.sista.core.designsystem.ObsidianBackground
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SulaoneUnifiedRedesignTest {

    private val repoRoot: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle").exists() || File(it, "settings.gradle.kts").exists() }

    @Test
    fun legacyDesignSystemHarmonizesWithAppleHigIos27Palette() {
        assertEquals(Color(0xFF006B4F), Emerald700)
        assertEquals(Color(0xFF30D18D), Emerald400)
        assertEquals(Color(0xFF9A5B00), Gold600)
        assertEquals(Color(0xFFFFB340), Gold400)
        assertEquals(Color(0xFFF2F2F7), BackgroundLight)
        assertEquals(Color(0xFF000000), BackgroundDark)
        assertEquals(Color(0xFF1C1C1E), CardSurfaceDark)
        assertEquals(Color(0xFF000000), ObsidianBackground)

        assertEquals(Color(0xFF006B4F), LightColorScheme.primary)
        assertEquals(Color(0xFFF2F2F7), LightColorScheme.background)
        assertEquals(Color(0xFF30D18D), DarkColorScheme.primary)
        assertEquals(Color(0xFF000000), DarkColorScheme.background)

        // Neon green slop removed from HighContrast theme
        assertNotEquals(Color(0xFF00FF88), HighContrastColorScheme.primary)
        assertEquals(Color(0xFF30D18D), HighContrastColorScheme.primary)
    }

    @Test
    fun figcraftBlueprintAndComposeCodeConnectManifestExist() {
        val figcraft = File(repoRoot, "design/sulaone-design-system.figcraft")
        val manifest = File(repoRoot, "design/figcraft.connect.json")

        assertTrue("Master FigCraft file must exist", figcraft.isFile && figcraft.length() > 10_000)
        assertTrue("Compose Code Connect manifest must exist", manifest.isFile)

        val json = manifest.readText()
        assertTrue("Code Connect manifest must declare links", json.contains("\"links\""))
        listOf("StatTile", "SistaButtonPrimary", "SistaTextField", "StatusPill", "InlineBanner").forEach { symbol ->
            assertTrue("Code Connect manifest must map $symbol", json.contains("\"$symbol\""))
        }
    }

    @Test
    fun flagshipComponentsAdoptIos27CupertinoCraftAndAdaptiveMultiDeviceLayouts() {
        val cardSource = File(repoRoot, "core/ui/src/main/java/com/sultanagung1/sista/core/ui/component/Card.kt").readText()
        val navComponentSource = File(repoRoot, "core/ui/src/main/java/com/sultanagung1/sista/core/ui/component/Navigation.kt").readText()
        val topBarSource = File(repoRoot, "core/ui/src/main/java/com/sultanagung1/sista/core/ui/component/TopBar.kt").readText()
        val inputSource = File(repoRoot, "core/ui/src/main/java/com/sultanagung1/sista/core/ui/component/Input.kt").readText()
        val displaySource = File(repoRoot, "core/ui/src/main/java/com/sultanagung1/sista/core/ui/component/Display.kt").readText()
        val legacyComponents = File(repoRoot, "core/designsystem/src/main/java/com/sultanagung1/sista/core/designsystem/SulaoneComponents.kt").readText()
        val metricCardSource = File(repoRoot, "core/designsystem/src/main/java/com/sultanagung1/sista/core/designsystem/SulaoneMetricCard.kt").readText()
        val loginSource = File(repoRoot, "feature/auth/src/main/java/com/sultanagung1/sista/ui/auth/LoginScreen.kt").readText()
        val homeSource = File(repoRoot, "feature/home/src/main/java/com/sultanagung1/sista/ui/home/HomeScreen.kt").readText()
        val hubSource = File(repoRoot, "app/src/main/java/com/sultanagung1/sista/ui/shell/ServicesHubScreen.kt").readText()

        assertTrue("SistaCard must use quiet 0.5dp hairline borders", cardSource.contains("accentTone: StatusTone? = null") && cardSource.contains("0.5.dp"))
        assertFalse("SistaCard must not draw decorative 2dp top accent stripe", cardSource.contains(".height(2.dp)"))
        assertFalse("SulaoneMetricCard must not draw decorative 2dp top accent stripe", metricCardSource.contains(".fillMaxWidth()\n                    .height(2.dp)") || metricCardSource.contains(".fillMaxWidth().height(2.dp)"))
        assertTrue("SistaNavigationBar must render iOS 27 floating capsule with defined border and recessed active pill", navComponentSource.contains("CircleShape") && navComponentSource.contains("surfaceBright") && navComponentSource.contains("0.75.dp") && navComponentSource.contains("primaryContainer"))
        assertFalse("SistaNavigationRail must not draw decorative 2dp horizontal divider", navComponentSource.contains("thickness = 2.dp"))
        assertTrue("SistaTopBar must use Cupertino auto-mirrored back chevron", topBarSource.contains("KeyboardArrowLeft") && topBarSource.contains("CenterAlignedTopAppBar"))
        assertTrue("SistaTextField must use notch-free filled Cupertino TextField", inputSource.contains("TextField(") && !inputSource.contains("OutlinedTextField("))
        assertTrue("SistaListItem must provide Cupertino disclosure chevron on clickable rows", displaySource.contains("KeyboardArrowRight"))
        assertFalse("SulaoneComponents must not apply colored EmeraldGlow shadow", legacyComponents.contains("ambientColor = EmeraldGlow"))
        assertFalse("SulaoneComponents must not use default emerald hue gradient on SulaoneGradientCard", legacyComponents.contains("Brush.linearGradient(listOf(Emerald800, Emerald600))"))
        assertTrue("LoginScreen must adapt layout with BoxWithConstraints", loginSource.contains("BoxWithConstraints") && loginSource.contains("SistaCard("))
        assertTrue("HomeScreen must adapt phone vs tablet with BoxWithConstraints", homeSource.contains("BoxWithConstraints") && homeSource.contains("adaptive_panes"))
        assertTrue("ServicesHubScreen must constrain max grid width on tablets", hubSource.contains("widthIn(max = 1120.dp)"))

        assertFalse("LoginScreen must not call context.getString directly", loginSource.contains("context.getString("))
        assertFalse("HomeScreen must not call context.getString directly", homeSource.contains("context.getString("))
    }

    @Test
    fun officialSchoolLogosArePreservedAcrossAssetsAndNavigation() {
        val logoKotak = File(repoRoot, "core/designsystem/src/main/res/drawable/logo_kotak.png")
        val logoLonjong = File(repoRoot, "core/designsystem/src/main/res/drawable/logo_lonjong.png")
        val figcraft = File(repoRoot, "design/sulaone-design-system.figcraft")
        val loginSource = File(repoRoot, "feature/auth/src/main/java/com/sultanagung1/sista/ui/auth/LoginScreen.kt").readText()
        val navSource = File(repoRoot, "app/src/main/java/com/sultanagung1/sista/ui/navigation/AppNavigation.kt").readText()
        val execHeaderSource = File(repoRoot, "core/designsystem/src/main/java/com/sultanagung1/sista/ui/common/SulaoneExecutiveHeader.kt").readText()

        assertTrue("Official logo_kotak.png drawable must remain intact", logoKotak.isFile && logoKotak.length() > 1_000)
        assertTrue("Official logo_lonjong.png drawable must remain intact", logoLonjong.isFile && logoLonjong.length() > 1_000)
        assertTrue("FigCraft blueprint must embed official crest asset", figcraft.isFile && figcraft.length() > 200_000)
        assertTrue("LoginScreen must render official logo_kotak crest", loginSource.contains("DesignR.drawable.logo_kotak"))
        assertTrue("AppNavigation NavigationRail header must render official logo_kotak crest", navSource.contains("DesignR.drawable.logo_kotak"))
        assertTrue("SulaoneExecutiveHeader must render official logo_kotak crest", execHeaderSource.contains("R.drawable.logo_kotak"))
    }

    @Test
    fun fluidIos27SpringMotionAndGlidingControlsAreConfigured() {
        val motionTokens = File(repoRoot, "core/designsystem/src/main/java/com/sultanagung1/sista/core/designsystem/tokens/SulaoneDesignTokens.kt").readText()
        val navTransitions = File(repoRoot, "core/designsystem/src/main/java/com/sultanagung1/sista/core/motion/MotionTransitions.kt").readText()
        val uiMotion = File(repoRoot, "core/ui/src/main/java/com/sultanagung1/sista/core/ui/theme/Motion.kt").readText()
        val navBar = File(repoRoot, "core/ui/src/main/java/com/sultanagung1/sista/core/ui/component/Navigation.kt").readText()
        val inputSource = File(repoRoot, "core/ui/src/main/java/com/sultanagung1/sista/core/ui/component/Input.kt").readText()
        val buttonSource = File(repoRoot, "core/ui/src/main/java/com/sultanagung1/sista/core/ui/component/Button.kt").readText()

        assertTrue("SulaoneMotionTokens must provide springFluidOf and cupertinoEase", motionTokens.contains("fun <T> springFluidOf") && motionTokens.contains("cupertinoEase"))
        assertTrue("SulaoneNavTransitions must use springFluidOf and parallax depth", navTransitions.contains("SulaoneMotionTokens.springFluidOf()") && navTransitions.contains("fullSize / 4"))
        assertTrue("core:ui Motion.kt must define SistaMotion.fluidSpring", uiMotion.contains("object SistaMotion") && uiMotion.contains("fun <T> fluidSpring"))
        assertTrue("SistaNavigationBar must animate gliding active pill", navBar.contains("animateDpAsState") && navBar.contains("ios27_tab_pill_offset"))
        assertTrue("SistaSegmentedControl must animate gliding thumb", inputSource.contains("animateDpAsState") && inputSource.contains("cupertino_segment_thumb_offset"))
        assertTrue("SistaButton must provide tactile spring press compression", buttonSource.contains("collectIsPressedAsState") && buttonSource.contains("sista_button_press_scale"))
    }
}

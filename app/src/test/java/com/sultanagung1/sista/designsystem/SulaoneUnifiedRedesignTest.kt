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
    fun legacyDesignSystemHarmonizesWithUnifiedSulaonePalette() {
        assertEquals(Color(0xFF06684C), Emerald700)
        assertEquals(Color(0xFF56CF9E), Emerald400)
        assertEquals(Color(0xFF8C5D08), Gold600)
        assertEquals(Color(0xFFE4B95E), Gold400)
        assertEquals(Color(0xFFF6F5F0), BackgroundLight)
        assertEquals(Color(0xFF0E1110), BackgroundDark)
        assertEquals(Color(0xFF151917), CardSurfaceDark)
        assertEquals(Color(0xFF0E1110), ObsidianBackground)

        assertEquals(Color(0xFF06684C), LightColorScheme.primary)
        assertEquals(Color(0xFFF6F5F0), LightColorScheme.background)
        assertEquals(Color(0xFF56CF9E), DarkColorScheme.primary)
        assertEquals(Color(0xFF0E1110), DarkColorScheme.background)

        // Neon green slop removed from HighContrast theme
        assertNotEquals(Color(0xFF00FF88), HighContrastColorScheme.primary)
        assertEquals(Color(0xFF56CF9E), HighContrastColorScheme.primary)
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
    fun flagshipScreensUseQuietHairlineCraftAndAdaptiveMultiDeviceLayouts() {
        val cardSource = File(repoRoot, "core/ui/src/main/java/com/sultanagung1/sista/core/ui/component/Card.kt").readText()
        val legacyComponents = File(repoRoot, "core/designsystem/src/main/java/com/sultanagung1/sista/core/designsystem/SulaoneComponents.kt").readText()
        val loginSource = File(repoRoot, "feature/auth/src/main/java/com/sultanagung1/sista/ui/auth/LoginScreen.kt").readText()
        val homeSource = File(repoRoot, "feature/home/src/main/java/com/sultanagung1/sista/ui/home/HomeScreen.kt").readText()
        val hubSource = File(repoRoot, "app/src/main/java/com/sultanagung1/sista/ui/shell/ServicesHubScreen.kt").readText()

        assertTrue("SistaCard must keep accentTone API using quiet hairline border", cardSource.contains("accentTone: StatusTone? = null") && cardSource.contains("hairlineBorder"))
        assertFalse("SistaCard must not draw decorative 2dp top accent stripe on every card", cardSource.contains(".height(2.dp)"))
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
}

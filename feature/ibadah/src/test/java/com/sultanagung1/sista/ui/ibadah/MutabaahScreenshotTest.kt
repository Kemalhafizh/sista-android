package com.sultanagung1.sista.ui.ibadah

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import com.github.takahirom.roborazzi.captureRoboImage
import com.sultanagung1.sista.data.model.MutabaahLogItem
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Daily Mutabaah screens across states, themes, and locales. Fixture data only exists in test. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "in-w400dp-h1000dp-xhdpi")
class MutabaahScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val sampleLog = MutabaahLogItem(
        id = 1L,
        itemName = "Harian",
        category = "Mutabaah",
        isCompleted = true,
        date = "2026-09-18",
        score = 82.0,
        sholatSubuh = true,
        sholatDzuhur = true,
        sholatAshar = true,
        sholatMaghrib = true,
        sholatIsya = true,
        sholatDhuha = true,
        sholatTahajud = false,
        tadarusPages = 4,
        puasaSunnah = false,
        sedekah = true,
        dzikirPagi = true,
        dzikirSore = false,
        catatanHarian = "Pertahankan istiqamah salat fardhu berjamaah dan tambah bacaan murojaah.",
    )

    private fun capture(
        name: String,
        state: IbadahUiState = IbadahUiState(mutabaahLogs = listOf(sampleLog)),
        dark: Boolean = false,
    ) {
        compose.setContent {
            val rtl = LocalConfiguration.current.locales[0].language == "ar"
            CompositionLocalProvider(
                LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                    MutabaahContent(
                        uiState = state,
                        onRetry = {},
                        onNavigateBack = {},
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage("screenshots/mutabaah_$name.png")
    }

    @Test fun loaded() = capture("loaded")

    @Test fun loadedDark() = capture("loaded_dark", dark = true)

    @Test fun empty() = capture("empty", state = IbadahUiState())

    @Test fun loading() = capture("loading", state = IbadahUiState(isLoading = true))

    @Test fun error() = capture("error", state = IbadahUiState(errorMessage = "Tidak dapat terhubung ke server."))

    @Test
    @Config(qualifiers = "en-w400dp-h1000dp-xhdpi")
    fun english() = capture("en")

    @Test
    @Config(qualifiers = "ar-ldrtl-w400dp-h1000dp-xhdpi")
    fun arabic() = capture("ar")
}

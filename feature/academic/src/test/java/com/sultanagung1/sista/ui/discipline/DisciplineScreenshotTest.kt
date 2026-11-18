package com.sultanagung1.sista.ui.discipline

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
import com.sultanagung1.sista.data.model.DisciplineRecord
import com.sultanagung1.sista.data.model.DisciplineRule
import com.sultanagung1.sista.data.model.DisciplineStudent
import com.sultanagung1.sista.data.model.DisciplineSummary
import com.sultanagung1.sista.data.model.ParentChildItem
import com.sultanagung1.sista.data.model.WarningLetterItem
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Conduct & Points screenshots across handbook, records, warning letters, themes, and locales. Fixture data only. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "in-w400dp-h1000dp-xhdpi")
class DisciplineScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val sampleSummary = DisciplineSummary(
        totalPoints = 15,
        status = "Baik · Pembinaan Ringan",
        totalViolationPoints = 30,
        totalRewardPoints = 15,
        totalCases = 2,
        nextWarningLevel = "SP1",
        nextWarningThreshold = 50,
        rules = listOf(
            DisciplineRule("Terlambat masuk gerbang sekolah", "penalty", 5),
            DisciplineRule("Atribut seragam tidak lengkap", "penalty", 10),
            DisciplineRule("Meraih prestasi kejuaraan akademik", "reward", 25),
            DisciplineRule("Menjaga kebersihan masjid & kelas", "reward", 10),
        ),
        student = DisciplineStudent("u1", "Aisyah Putri Rahmadani", "XI MIPA 2"),
    )

    private val sampleRecords = listOf(
        DisciplineRecord(
            id = 1L,
            points = -15,
            type = "reward",
            categoryName = "Juara OSN Tingkat Kota",
            description = "Juara harapan bidang Fisika",
            date = "2026-09-12",
            recordedBy = "Dra. Rahmawati, M.Pd.",
        ),
        DisciplineRecord(
            id = 2L,
            points = 5,
            type = "penalty",
            categoryName = "Terlambat Hadir",
            description = "Datang pukul 07.12 WIB tanpa keterangan sebelumnya.",
            date = "2026-09-08",
            recordedBy = "Tim Ketertiban",
        ),
    )

    private val sampleLetters = listOf(
        WarningLetterItem(
            id = 1L,
            level = "SP1",
            pointThreshold = 50,
            issuedAt = "2026-09-14",
            isSigned = false,
            canSign = true,
            notes = "Peringatan pembinaan kedisiplinan tahap 1.",
        ),
    )

    private val sampleChildren = listOf(
        ParentChildItem(uuid = "u1", name = "Aisyah Putri", classroom = "XI MIPA 2"),
        ParentChildItem(uuid = "u2", name = "Raka Pratama", classroom = "X IPS 1"),
    )

    private fun capture(
        name: String,
        state: DisciplineUiState = DisciplineUiState(
            summary = sampleSummary,
            records = sampleRecords,
            recordsLoaded = true,
            warningLetters = sampleLetters,
            lettersLoaded = true,
            children = sampleChildren,
            selectedChildUuid = "u1",
        ),
        dark: Boolean = false,
    ) {
        compose.setContent {
            val rtl = LocalConfiguration.current.locales[0].language == "ar"
            CompositionLocalProvider(
                LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                    DisciplineContent(
                        uiState = state,
                        onSelectChild = {},
                        onSelectTab = {},
                        onRetry = {},
                        onOpenSignLetter = {},
                        onNavigateBack = {},
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage("screenshots/discipline_$name.png")
    }

    @Test fun handbook() = capture("handbook")

    @Test fun handbookDark() = capture("handbook_dark", dark = true)

    @Test fun history() = capture(
        "history",
        state = DisciplineUiState(
            summary = sampleSummary,
            records = sampleRecords,
            recordsLoaded = true,
            selectedTab = 1,
        ),
    )

    @Test fun letters() = capture(
        "letters",
        state = DisciplineUiState(
            summary = sampleSummary,
            warningLetters = sampleLetters,
            lettersLoaded = true,
            selectedTab = 2,
        ),
    )

    @Test fun loading() = capture("loading", state = DisciplineUiState(isLoading = true))

    @Test
    @Config(qualifiers = "en-w400dp-h1000dp-xhdpi")
    fun english() = capture("en")

    @Test
    @Config(qualifiers = "ar-ldrtl-w400dp-h1000dp-xhdpi")
    fun arabic() = capture("ar")
}

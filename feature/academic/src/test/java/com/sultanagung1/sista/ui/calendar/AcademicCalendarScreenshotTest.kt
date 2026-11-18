package com.sultanagung1.sista.ui.calendar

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
import com.sultanagung1.sista.data.model.CalendarEvent
import com.sultanagung1.sista.data.model.EventType
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Academic Calendar screenshots across month, agenda, empty, dark, EN, and AR RTL states. Fixture data only. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "in-w400dp-h1000dp-xhdpi")
class AcademicCalendarScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val sampleEvents = listOf(
        CalendarEvent(
            id = "1",
            title = "Penilaian Tengah Semester (PTS) Ganjil",
            date = "2026-09-15",
            type = EventType.UJIAN,
            location = "Ruang Ujian X–XII",
            startTime = "07:30",
            endTime = "12:00",
        ),
        CalendarEvent(
            id = "2",
            title = "Kajian Pagi & Murojaah Bersama",
            date = "2026-09-15",
            type = EventType.KEISLAMAN,
            location = "Masjid Sekolah",
            startTime = "06:45",
            endTime = "07:25",
        ),
        CalendarEvent(
            id = "3",
            title = "Rapat Dewan Guru & Wali Kelas",
            date = "2026-09-18",
            type = EventType.RAPAT,
            location = "Aula Sultan Agung",
            startTime = "13:30",
            endTime = "15:00",
        ),
        CalendarEvent(
            id = "4",
            title = "Libur Maulid Nabi Muhammad SAW",
            date = "2026-09-21",
            type = EventType.LIBUR,
        ),
    )

    private fun capture(
        name: String,
        state: CalendarUiState = CalendarUiState(
            year = 2026,
            month = 9,
            selectedDate = "2026-09-15",
            events = sampleEvents,
        ),
        dark: Boolean = false,
    ) {
        compose.setContent {
            val rtl = LocalConfiguration.current.locales[0].language == "ar"
            CompositionLocalProvider(
                LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                    AcademicCalendarContent(
                        uiState = state,
                        onTabSelected = {},
                        onCategorySelected = {},
                        onPrevMonth = {},
                        onNextMonth = {},
                        onSelectDate = {},
                        onSelectEvent = {},
                        onRetry = {},
                        onShare = {},
                        onNavigateBack = {},
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage("screenshots/calendar_$name.png")
    }

    @Test fun month() = capture("month")

    @Test fun monthDark() = capture("month_dark", dark = true)

    @Test fun agenda() = capture(
        "agenda",
        state = CalendarUiState(
            year = 2026,
            month = 9,
            selectedDate = "2026-09-15",
            selectedTab = 2,
            events = sampleEvents,
        ),
    )

    @Test fun emptyDay() = capture(
        "empty_day",
        state = CalendarUiState(
            year = 2026,
            month = 9,
            selectedDate = "2026-09-16",
            events = sampleEvents,
        ),
    )

    @Test fun loading() = capture("loading", state = CalendarUiState(isLoading = true))

    @Test
    @Config(qualifiers = "en-w400dp-h1000dp-xhdpi")
    fun english() = capture("en")

    @Test
    @Config(qualifiers = "ar-ldrtl-w400dp-h1000dp-xhdpi")
    fun arabic() = capture("ar")
}

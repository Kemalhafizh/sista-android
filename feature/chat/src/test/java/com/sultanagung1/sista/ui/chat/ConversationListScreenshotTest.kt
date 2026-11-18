package com.sultanagung1.sista.ui.chat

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
import com.sultanagung1.sista.data.model.ConversationItem
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Conversation list screenshots across light, dark, empty, filtered, EN, and AR RTL states. Fixture data only. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "in-w400dp-h920dp-xhdpi")
class ConversationListScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val sampleThreads = listOf(
        ConversationItem(
            id = "10_101",
            recipientId = "10",
            recipientName = "Dra. Rahmawati, M.Pd.",
            recipientRole = "Wali Kelas XI MIPA 2",
            studentId = "101",
            studentUuid = "uuid-101",
            lastMessage = "Laporan kemajuan belajar semester ganjil sudah siap.",
            lastMessageTime = "08:42",
            unreadCount = 2,
            isOnline = true,
        ),
        ConversationItem(
            id = "11_101",
            recipientId = "11",
            recipientName = "Ahmad Fauzi, S.Psi.",
            recipientRole = "Guru BK",
            studentId = "101",
            studentUuid = "uuid-101",
            lastMessage = "Jadwal konseling peminatan besok pukul 10.00 WIB.",
            lastMessageTime = "Kemarin",
            unreadCount = 0,
            isOnline = false,
        ),
        ConversationItem(
            id = "12_101",
            recipientId = "12",
            recipientName = "Ust. Mansur Al-Hafidz",
            recipientRole = "Pembina Tahfidz",
            studentId = "101",
            studentUuid = "uuid-101",
            lastMessage = "Ananda sudah lancar setoran Juz 29 minggu ini.",
            lastMessageTime = "Senin",
            unreadCount = 1,
            isOnline = true,
        ),
    )

    private fun capture(
        name: String,
        conversations: List<ConversationItem> = sampleThreads,
        isLoading: Boolean = false,
        isParentRole: Boolean = true,
        error: String? = null,
        initialSearchQuery: String = "",
        initialCategory: ConversationCategory = ConversationCategory.ALL,
        dark: Boolean = false,
    ) {
        compose.setContent {
            val rtl = LocalConfiguration.current.locales[0].language == "ar"
            CompositionLocalProvider(
                LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                    ConversationListContent(
                        conversations = conversations,
                        isLoading = isLoading,
                        isParentRole = isParentRole,
                        errorMessage = error,
                        onRetry = {},
                        onOpenConversation = {},
                        onNewConsultation = {},
                        onNavigateBack = {},
                        initialSearchQuery = initialSearchQuery,
                        initialCategory = initialCategory,
                    )
                }
            }
        }
        compose.onRoot().captureRoboImage("screenshots/conversations_$name.png")
    }

    @Test fun list() = capture("list")

    @Test fun listDark() = capture("list_dark", dark = true)

    @Test fun teacherView() = capture("teacher", isParentRole = false)

    @Test fun filtered() = capture("filtered", initialCategory = ConversationCategory.COUNSELING)

    @Test fun empty() = capture("empty", conversations = emptyList())

    @Test fun loading() = capture("loading", conversations = emptyList(), isLoading = true)

    @Test fun error() = capture("error", conversations = emptyList(), error = "Tidak dapat terhubung ke server.")

    @Test
    @Config(qualifiers = "en-w400dp-h920dp-xhdpi")
    fun english() = capture("en")

    @Test
    @Config(qualifiers = "ar-ldrtl-w400dp-h920dp-xhdpi")
    fun arabic() = capture("ar")
}

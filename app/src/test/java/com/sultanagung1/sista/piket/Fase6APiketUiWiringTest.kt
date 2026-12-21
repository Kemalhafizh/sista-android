package com.sultanagung1.sista.piket

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import com.sultanagung1.sista.data.model.StudentGatePassDto
import com.sultanagung1.sista.ui.navigation.Screen
import com.sultanagung1.sista.ui.piket.StaffGatePassViewModel
import com.sultanagung1.sista.ui.piket.StudentGatePassUiState
import com.sultanagung1.sista.ui.shell.FeatureIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Fase6APiketUiWiringTest {

    private val root: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle").exists() || File(it, "settings.gradle.kts").exists() }

    @Test
    fun `extractGatePassToken parses raw token and full verification URLs safely`() {
        assertEquals(
            "GP-AB12CD34",
            StaffGatePassViewModel.extractGatePassToken("https://sulaone.sch.id/verifikasi/gate-pass/gp-ab12cd34"),
        )
        assertEquals(
            "GP-XYZ987",
            StaffGatePassViewModel.extractGatePassToken("  GP-XYZ987  "),
        )
        assertEquals("", StaffGatePassViewModel.extractGatePassToken("   "))
    }

    @Test
    fun `student gate pass ui state separates regular passes from morning tardies`() {
        val state = StudentGatePassUiState(
            isLoading = false,
            passes = listOf(
                StudentGatePassDto(id = 1L, passType = "izin_keluar", status = "approved", qrToken = "GP-111"),
                StudentGatePassDto(id = 2L, passType = "keterlambatan_masuk", status = "closed", lateMinutes = 12),
                StudentGatePassDto(id = 3L, passType = "dispensasi_lomba", status = "checked_out", qrToken = "GP-222"),
            ),
        )

        assertEquals(listOf(1L, 3L), state.activeAndRegularPasses.map { it.id })
        assertEquals(listOf(2L), state.morningTardies.map { it.id })
    }

    @Test
    fun `feature icons and parent gate pass route builder are configured for all four capability keys`() {
        listOf("piket.board", "piket.gate_pass", "student.gate_passes", "parent.gate_passes").forEach { key ->
            assertNotEquals("Expected dedicated icon for $key", Icons.Outlined.Apps, FeatureIcons.of(key))
        }
        assertEquals("parent_gate_passes", Screen.ParentGatePasses.createRoute())
        assertEquals(
            "parent_gate_passes?studentUuid=stu-42",
            Screen.ParentGatePasses.createRoute("stu-42"),
        )
    }

    @Test
    fun `new piket screens avoid context getString and teacher session cards render inval badge`() {
        val newScreens = listOf(
            "feature/academic/src/main/java/com/sultanagung1/sista/ui/piket/DutyBoardScreen.kt",
            "feature/academic/src/main/java/com/sultanagung1/sista/ui/piket/StaffGatePassScreen.kt",
            "feature/academic/src/main/java/com/sultanagung1/sista/ui/piket/StudentGatePassScreen.kt",
            "feature/parent/src/main/java/com/sultanagung1/sista/ui/parent/ParentGatePassScreen.kt",
        )
        newScreens.forEach { rel ->
            val src = File(root, rel).readText()
            assertFalse("$rel must not call context.getString inside composables", "context.getString(" in src)
        }

        val todayScreen = File(
            root,
            "feature/teacher/src/main/java/com/sultanagung1/sista/ui/teacher/sessions/TeacherTodaySessionsScreen.kt",
        ).readText()
        val sessionCard = File(
            root,
            "feature/teacher/src/main/java/com/sultanagung1/sista/ui/teacher/sessions/TeacherClassSessionCard.kt",
        ).readText()
        assertTrue("TeacherTodaySessionsScreen should render ts_inval_badge", "ts_inval_badge" in todayScreen)
        assertTrue("TeacherClassSessionCard should render ts_inval_badge", "ts_inval_badge" in sessionCard)
    }
}

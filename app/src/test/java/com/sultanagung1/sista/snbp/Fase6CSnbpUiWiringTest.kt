package com.sultanagung1.sista.snbp

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import com.sultanagung1.sista.data.model.SnbpBatchDto
import com.sultanagung1.sista.data.model.SnbpPermissionsDto
import com.sultanagung1.sista.data.model.SnbpRankingDto
import com.sultanagung1.sista.data.model.StudentPrivateSnbpDto
import com.sultanagung1.sista.ui.navigation.Screen
import com.sultanagung1.sista.ui.shell.FeatureIcons
import com.sultanagung1.sista.ui.snbp.SnbpBoardViewModel
import com.sultanagung1.sista.ui.snbp.StudentSnbpUiState
import com.sultanagung1.sista.ui.snbp.StudentUniversityPlanViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Fase6CSnbpUiWiringTest {

    private val root: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle").exists() || File(it, "settings.gradle.kts").exists() }

    @Test
    fun `snbp constants match backend accreditation quotas, ranking statuses, pathways, and admission statuses`() {
        assertEquals(listOf("A", "B", "C"), SnbpBoardViewModel.VALID_ACCREDITATION_GRADES)
        assertEquals(40, SnbpBoardViewModel.defaultQuotaForGrade("A"))
        assertEquals(25, SnbpBoardViewModel.defaultQuotaForGrade("B"))
        assertEquals(5, SnbpBoardViewModel.defaultQuotaForGrade("C"))
        assertEquals(
            listOf("eligible", "reserve", "opted_out", "not_eligible"),
            SnbpBoardViewModel.VALID_RANKING_STATUSES,
        )
        assertEquals(
            listOf("snbp", "snbt", "mandiri", "ybwsa_unissula", "kedinasan", "kerja_wirausaha"),
            SnbpBoardViewModel.VALID_PATHWAYS,
        )
        assertEquals(
            listOf("planning", "registered", "accepted", "not_accepted"),
            SnbpBoardViewModel.VALID_ADMISSION_STATUSES,
        )
    }

    @Test
    fun `snbp batch workflow enforces recalculation, strict maker-checker approval, and publish gates`() {
        val draft = SnbpBatchDto(id = 1L, status = "draft", submittedBy = null)
        val pending = SnbpBatchDto(id = 1L, status = "pending", submittedBy = 10L)
        val approved = SnbpBatchDto(id = 1L, status = "approved", submittedBy = 10L)
        val published = SnbpBatchDto(id = 1L, status = "published", submittedBy = 10L)

        assertTrue(SnbpBoardViewModel.canRecalculate(null))
        assertTrue(SnbpBoardViewModel.canRecalculate(draft))
        assertFalse(SnbpBoardViewModel.canRecalculate(pending))
        assertFalse(SnbpBoardViewModel.canRecalculate(approved))
        assertFalse(SnbpBoardViewModel.canRecalculate(published))

        assertTrue(SnbpBoardViewModel.canApproveBatch(pending, canApproveSnbp = true, currentUserId = 20L))
        assertFalse(SnbpBoardViewModel.canApproveBatch(pending, canApproveSnbp = true, currentUserId = 10L))
        assertFalse(SnbpBoardViewModel.canApproveBatch(pending, canApproveSnbp = false, currentUserId = 20L))
        assertFalse(SnbpBoardViewModel.canApproveBatch(draft, canApproveSnbp = true, currentUserId = 20L))

        val managerOnly = SnbpPermissionsDto(canManageSnbp = true, canApproveSnbp = false)
        val teacherOnly = SnbpPermissionsDto(canManageSnbp = false, canApproveSnbp = false)
        assertTrue(SnbpBoardViewModel.canPublishBatch(approved, managerOnly))
        assertFalse(SnbpBoardViewModel.canPublishBatch(pending, managerOnly))
        assertFalse(SnbpBoardViewModel.canPublishBatch(approved, teacherOnly))
    }

    @Test
    fun `university plan validation requires accepted university when admission status is accepted`() {
        assertTrue(StudentUniversityPlanViewModel.isAcceptedUniversityValid("planning", ""))
        assertTrue(StudentUniversityPlanViewModel.isAcceptedUniversityValid("registered", ""))
        assertTrue(StudentUniversityPlanViewModel.isAcceptedUniversityValid("not_accepted", ""))
        assertFalse(StudentUniversityPlanViewModel.isAcceptedUniversityValid("accepted", ""))
        assertFalse(StudentUniversityPlanViewModel.isAcceptedUniversityValid("accepted", "   "))
        assertTrue(StudentUniversityPlanViewModel.isAcceptedUniversityValid("accepted", "UNISSULA"))
    }

    @Test
    fun `student private snbp ui state hides unpublished draft rankings`() {
        val ranking = SnbpRankingDto(id = 1L, rankPosition = 1, eligibilityStatus = "eligible")
        val unpublished = StudentSnbpUiState(
            isLoading = false,
            payload = StudentPrivateSnbpDto(published = false, ranking = ranking),
        )
        val published = StudentSnbpUiState(
            isLoading = false,
            payload = StudentPrivateSnbpDto(published = true, ranking = ranking),
        )

        assertFalse(unpublished.isPublished)
        assertTrue(published.isPublished)
    }

    @Test
    fun `feature icons, route builders, and compose lint safety are configured for all four snbp capability keys`() {
        listOf(
            "snbp.board",
            "student.snbp",
            "student.university_plan",
            "parent.snbp",
        ).forEach { key ->
            assertNotEquals("Expected dedicated icon for $key", Icons.Outlined.Apps, FeatureIcons.of(key))
        }

        assertEquals("parent_snbp", Screen.ParentSnbp.createRoute())
        assertEquals("parent_snbp?studentUuid=stu-12", Screen.ParentSnbp.createRoute("stu-12"))

        val newScreens = listOf(
            "feature/academic/src/main/java/com/sultanagung1/sista/ui/snbp/SnbpBoardScreen.kt",
            "feature/academic/src/main/java/com/sultanagung1/sista/ui/snbp/StudentSnbpScreen.kt",
            "feature/academic/src/main/java/com/sultanagung1/sista/ui/snbp/StudentUniversityPlanScreen.kt",
            "feature/parent/src/main/java/com/sultanagung1/sista/ui/parent/ParentSnbpScreen.kt",
        )
        newScreens.forEach { rel ->
            val src = File(root, rel).readText()
            assertFalse("$rel must not call context.getString inside composables", "context.getString(" in src)
        }
    }
}

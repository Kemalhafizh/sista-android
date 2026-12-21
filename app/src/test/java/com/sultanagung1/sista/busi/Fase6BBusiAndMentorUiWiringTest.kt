package com.sultanagung1.sista.busi

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import com.sultanagung1.sista.data.model.IslamicCertificationDto
import com.sultanagung1.sista.data.model.MorningCharityCollectionDto
import com.sultanagung1.sista.ui.busi.BusiDailyViewModel
import com.sultanagung1.sista.ui.busi.MorningCharityViewModel
import com.sultanagung1.sista.ui.busi.StudentCertificationAndMentoringUiState
import com.sultanagung1.sista.ui.mentor.MenteeSummaryViewModel
import com.sultanagung1.sista.ui.navigation.Screen
import com.sultanagung1.sista.ui.parent.ParentMentoringUiState
import com.sultanagung1.sista.ui.shell.FeatureIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Fase6BBusiAndMentorUiWiringTest {

    private val root: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle").exists() || File(it, "settings.gradle.kts").exists() }

    @Test
    fun `morning charity maker checker blocks self verification and non submitted records`() {
        val submitted = MorningCharityCollectionDto(id = 1L, status = "submitted", collectedBy = 10L)
        val deposited = MorningCharityCollectionDto(id = 2L, status = "deposited", collectedBy = 10L)

        assertTrue(MorningCharityViewModel.canVerifyOrReject(submitted, canVerifyMorningCharity = true, currentUserId = 20L))
        assertFalse(MorningCharityViewModel.canVerifyOrReject(submitted, canVerifyMorningCharity = true, currentUserId = 10L))
        assertFalse(MorningCharityViewModel.canVerifyOrReject(submitted, canVerifyMorningCharity = false, currentUserId = 20L))
        assertFalse(MorningCharityViewModel.canVerifyOrReject(deposited, canVerifyMorningCharity = true, currentUserId = 20L))
    }

    @Test
    fun `syahadah certification maker checker enforces distinct verifier and complete non remedial predicates`() {
        val readyCert = IslamicCertificationDto(
            id = 1L,
            status = "in_progress",
            btaqPredicate = "mumtaz",
            ibadahPracticePredicate = "jayyid_jiddan",
            examinerId = 10L,
        )
        val remedialCert = readyCert.copy(status = "remedial", btaqPredicate = "remedial")
        val passedCert = readyCert.copy(status = "passed")

        assertTrue(BusiDailyViewModel.canVerifyCertification(readyCert, canManageCertifications = true, currentUserId = 20L))
        assertFalse(BusiDailyViewModel.canVerifyCertification(readyCert, canManageCertifications = true, currentUserId = 10L))
        assertFalse(BusiDailyViewModel.canVerifyCertification(readyCert, canManageCertifications = false, currentUserId = 20L))
        assertFalse(BusiDailyViewModel.canVerifyCertification(remedialCert, canManageCertifications = true, currentUserId = 20L))
        assertFalse(BusiDailyViewModel.canVerifyCertification(passedCert, canManageCertifications = true, currentUserId = 20L))
    }

    @Test
    fun `mentee summary enforces 5 exact domains, 7 KASIAT keys, and confidential BK parent hiding`() {
        assertEquals(
            listOf("akademik", "ibadah_busi", "karakter_7_kasiat", "kesehatan_mental", "karier_ptn"),
            MenteeSummaryViewModel.VALID_DOMAINS,
        )
        assertEquals(
            listOf("bangun_pagi", "beribadah", "berolahraga", "makan_sehat", "gemar_belajar", "bermasyarakat", "tidur_cepat"),
            MenteeSummaryViewModel.HABIT_KEYS,
        )
        assertFalse(MenteeSummaryViewModel.resolveVisibleToParent(escalateToBk = true, requestedVisibleToParent = true))
        assertTrue(MenteeSummaryViewModel.resolveVisibleToParent(escalateToBk = false, requestedVisibleToParent = true))
        assertFalse(MenteeSummaryViewModel.resolveVisibleToParent(escalateToBk = false, requestedVisibleToParent = false))
    }

    @Test
    fun `student and parent syahadah ui states only expose qr payload for passed certifications`() {
        val passedCert = IslamicCertificationDto(
            id = 1L,
            status = "passed",
            verificationToken = "SYH-TOKEN-1",
            verifyUrl = "https://sulaone.sch.id/verifikasi/syahadah/SYH-TOKEN-1",
        )
        val pendingCert = passedCert.copy(status = "in_progress")

        assertEquals(
            "https://sulaone.sch.id/verifikasi/syahadah/SYH-TOKEN-1",
            StudentCertificationAndMentoringUiState(certification = passedCert).qrPayload,
        )
        assertNull(StudentCertificationAndMentoringUiState(certification = pendingCert).qrPayload)
        assertEquals(
            "https://sulaone.sch.id/verifikasi/syahadah/SYH-TOKEN-1",
            ParentMentoringUiState(certification = passedCert).qrPayload,
        )
        assertNull(ParentMentoringUiState(certification = pendingCert).qrPayload)
    }

    @Test
    fun `feature icons, route builders, and compose lint safety are configured for all five capability keys`() {
        listOf(
            "busi.daily",
            "busi.morning_charity",
            "student.islamic_certification",
            "mentor.mentees",
            "parent.mentoring",
        ).forEach { key ->
            assertNotEquals("Expected dedicated icon for $key", Icons.Outlined.Apps, FeatureIcons.of(key))
        }

        assertEquals("mentor_mentee_summary/stu-99", Screen.MenteeSummary.createRoute("stu-99"))
        assertEquals("parent_mentoring", Screen.ParentMentoring.createRoute())
        assertEquals("parent_mentoring?studentUuid=stu-99", Screen.ParentMentoring.createRoute("stu-99"))

        val newScreens = listOf(
            "feature/academic/src/main/java/com/sultanagung1/sista/ui/busi/BusiDailyScreen.kt",
            "feature/academic/src/main/java/com/sultanagung1/sista/ui/busi/MorningCharityScreen.kt",
            "feature/academic/src/main/java/com/sultanagung1/sista/ui/busi/StudentCertificationAndMentoringScreen.kt",
            "feature/academic/src/main/java/com/sultanagung1/sista/ui/mentor/MentorMenteesScreen.kt",
            "feature/academic/src/main/java/com/sultanagung1/sista/ui/mentor/MenteeSummaryScreen.kt",
            "feature/parent/src/main/java/com/sultanagung1/sista/ui/parent/ParentMentoringScreen.kt",
        )
        newScreens.forEach { rel ->
            val src = File(root, rel).readText()
            assertFalse("$rel must not call context.getString inside composables", "context.getString(" in src)
        }
    }
}

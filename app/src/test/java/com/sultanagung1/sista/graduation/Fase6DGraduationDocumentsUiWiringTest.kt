package com.sultanagung1.sista.graduation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import com.sultanagung1.sista.data.model.ClearanceSnapshotDto
import com.sultanagung1.sista.data.model.GraduationDocumentDto
import com.sultanagung1.sista.ui.graduation.GraduationDocumentsBoardViewModel
import com.sultanagung1.sista.ui.graduation.MyGraduationDocumentsViewModel
import com.sultanagung1.sista.ui.navigation.Screen
import com.sultanagung1.sista.ui.shell.FeatureIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Fase6DGraduationDocumentsUiWiringTest {

    private val root: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle").exists() || File(it, "settings.gradle.kts").exists() }

    @Test
    fun `graduation document constants match backend enums exactly`() {
        assertEquals(
            listOf("pending", "completed"),
            GraduationDocumentsBoardViewModel.VALID_THUMBPRINT_STATUSES,
        )
        assertEquals(
            listOf("stored", "ready", "handed_over"),
            GraduationDocumentsBoardViewModel.VALID_HANDOVER_STATUSES,
        )
        assertEquals(
            listOf("siswa_sendiri", "orang_tua", "wali_kuasa"),
            GraduationDocumentsBoardViewModel.VALID_HANDOVER_RELATIONS,
        )
        assertEquals(
            listOf("ijazah", "skl", "transkrip"),
            GraduationDocumentsBoardViewModel.VALID_LEGALIZATION_TYPES,
        )
        assertEquals(
            listOf("submitted", "verified", "ready_for_pickup", "completed", "rejected"),
            GraduationDocumentsBoardViewModel.VALID_LEGALIZATION_STATUSES,
        )
    }

    @Test
    fun `handover guard enforces serial presence, non-blocking unpaid billing, and leadership override rules`() {
        val noSerial = GraduationDocumentDto(
            id = 1L,
            ijazahSerialNumber = null,
            handoverStatus = "stored",
        )
        assertFalse(
            GraduationDocumentsBoardViewModel.canSubmitHandover(
                doc = noSerial,
                canOverrideClearance = true,
                handedOverTo = "Ahmad",
                overrideReason = "",
            ),
        )

        val unpaidBillingOnly = GraduationDocumentDto(
            id = 2L,
            ijazahSerialNumber = "DN-03/M-SMA/K13/26/000123",
            handoverStatus = "ready",
            clearance = ClearanceSnapshotDto(
                activeLibraryLoans = 0,
                activeAssetLoans = 0,
                unpaidBillingsCount = 3,
                unpaidBillingsAmount = 1500000.0,
                requiresLeadershipOverride = false,
                billingBlocksHandover = false,
            ),
        )
        assertTrue(
            "Unpaid billing must NEVER block diploma handover",
            GraduationDocumentsBoardViewModel.canSubmitHandover(
                doc = unpaidBillingOnly,
                canOverrideClearance = false,
                handedOverTo = "Ahmad",
                overrideReason = "",
            ),
        )

        val activeLoan = unpaidBillingOnly.copy(
            clearance = ClearanceSnapshotDto(
                activeLibraryLoans = 1,
                activeAssetLoans = 0,
                requiresLeadershipOverride = true,
                billingBlocksHandover = false,
            ),
        )
        assertFalse(
            "Regular staff without override permission cannot hand over with active loans",
            GraduationDocumentsBoardViewModel.canSubmitHandover(
                doc = activeLoan,
                canOverrideClearance = false,
                handedOverTo = "Ahmad",
                overrideReason = "Disetujui pimpinan sekolah hari ini",
            ),
        )
        assertFalse(
            "Override reason shorter than 10 characters must be rejected",
            GraduationDocumentsBoardViewModel.canSubmitHandover(
                doc = activeLoan,
                canOverrideClearance = true,
                handedOverTo = "Ahmad",
                overrideReason = "terlalu",
            ),
        )
        assertTrue(
            "Leader with >= 10 char override reason may hand over with audit trail",
            GraduationDocumentsBoardViewModel.canSubmitHandover(
                doc = activeLoan,
                canOverrideClearance = true,
                handedOverTo = "Ahmad",
                overrideReason = "Siswa mengganti buku dengan surat pernyataan resmi",
            ),
        )

        val alreadyHandedOver = unpaidBillingOnly.copy(handoverStatus = "handed_over")
        assertFalse(
            GraduationDocumentsBoardViewModel.canSubmitHandover(
                doc = alreadyHandedOver,
                canOverrideClearance = true,
                handedOverTo = "Ahmad",
                overrideReason = "",
            ),
        )
    }

    @Test
    fun `legalization status transitions and student submission guard enforce backend rules`() {
        assertEquals(
            listOf("verified", "ready_for_pickup", "rejected"),
            GraduationDocumentsBoardViewModel.nextLegalizationStatuses("submitted"),
        )
        assertEquals(
            listOf("ready_for_pickup", "completed", "rejected"),
            GraduationDocumentsBoardViewModel.nextLegalizationStatuses("verified"),
        )
        assertEquals(
            listOf("completed", "rejected"),
            GraduationDocumentsBoardViewModel.nextLegalizationStatuses("ready_for_pickup"),
        )
        assertEquals(emptyList<String>(), GraduationDocumentsBoardViewModel.nextLegalizationStatuses("completed"))
        assertEquals(emptyList<String>(), GraduationDocumentsBoardViewModel.nextLegalizationStatuses("rejected"))

        val sklOnlyDoc = GraduationDocumentDto(
            id = 5L,
            sklNumber = "421.3/001/SKL/2026",
            ijazahSerialNumber = null,
        )
        assertTrue(MyGraduationDocumentsViewModel.canSubmitLegalization(sklOnlyDoc, "skl", 5, "Daftar ulang UNISSULA"))
        assertFalse(MyGraduationDocumentsViewModel.canSubmitLegalization(sklOnlyDoc, "ijazah", 5, "Daftar ulang UNISSULA"))
        assertTrue(MyGraduationDocumentsViewModel.canSubmitLegalization(sklOnlyDoc, "transkrip", 2, "Beasiswa"))
        assertFalse(MyGraduationDocumentsViewModel.canSubmitLegalization(sklOnlyDoc, "skl", 0, "Daftar ulang"))
        assertFalse(MyGraduationDocumentsViewModel.canSubmitLegalization(sklOnlyDoc, "skl", 21, "Daftar ulang"))
        assertFalse(MyGraduationDocumentsViewModel.canSubmitLegalization(sklOnlyDoc, "skl", 3, "ab"))
    }

    @Test
    fun `feature icons, route builders, and compose lint safety are configured for all graduation document keys`() {
        listOf(
            "graduation_documents.board",
            "graduation_documents.my",
            "parent.graduation_documents",
        ).forEach { key ->
            assertNotEquals("Expected dedicated icon for $key", Icons.Outlined.Apps, FeatureIcons.of(key))
        }

        assertEquals("parent_graduation_documents", Screen.ParentGraduationDocuments.createRoute())
        assertEquals(
            "parent_graduation_documents?studentUuid=stu-42",
            Screen.ParentGraduationDocuments.createRoute("stu-42"),
        )

        val newScreens = listOf(
            "feature/academic/src/main/java/com/sultanagung1/sista/ui/graduation/GraduationDocumentsBoardScreen.kt",
            "feature/academic/src/main/java/com/sultanagung1/sista/ui/graduation/MyGraduationDocumentsScreen.kt",
            "feature/parent/src/main/java/com/sultanagung1/sista/ui/parent/ParentGraduationDocumentsScreen.kt",
        )
        newScreens.forEach { rel ->
            val src = File(root, rel).readText()
            assertFalse("$rel must not call context.getString inside composables", "context.getString(" in src)
        }
    }
}

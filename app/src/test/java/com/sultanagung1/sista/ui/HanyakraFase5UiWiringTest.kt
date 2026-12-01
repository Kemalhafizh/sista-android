package com.sultanagung1.sista.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import com.sultanagung1.sista.data.model.AppFeature
import com.sultanagung1.sista.data.model.Capabilities
import com.sultanagung1.sista.data.model.FeatureGroup
import com.sultanagung1.sista.data.model.MutabaahLogItem
import com.sultanagung1.sista.ui.academic.P5ReportUiState
import com.sultanagung1.sista.ui.academic.RaporUiState
import com.sultanagung1.sista.ui.admin.ApprovalInboxUiState
import com.sultanagung1.sista.ui.ibadah.IbadahUiState
import com.sultanagung1.sista.ui.navigation.FeatureCatalog
import com.sultanagung1.sista.ui.navigation.Screen
import com.sultanagung1.sista.ui.parent.parentShortcuts
import com.sultanagung1.sista.ui.sarpras.AssetDamageReportUiState
import com.sultanagung1.sista.ui.shell.FeatureIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HanyakraFase5UiWiringTest {

    @Test
    fun routeBuildersPreserveOptionalUuidArguments() {
        assertEquals("p5_report", Screen.P5Report.createRoute())
        assertEquals("p5_report", Screen.P5Report.createRoute("   "))
        assertEquals("p5_report?studentUuid=stu-99", Screen.P5Report.createRoute("stu-99"))

        assertEquals("asset_damage_report", Screen.AssetDamageReport.createRoute())
        assertEquals("asset_damage_report", Screen.AssetDamageReport.createRoute(""))
        assertEquals("asset_damage_report?assetUuid=ast-42", Screen.AssetDamageReport.createRoute("ast-42"))
    }

    @Test
    fun servicesHubListsP5SarprasAndApprovalInboxWithDedicatedIcons() {
        val capabilities = Capabilities(
            role = "waka_kurikulum",
            features = listOf(
                AppFeature("academic.p5_reports", "Rapor Projek P5", "akademik"),
                AppFeature("sarpras.damage_reports", "Lapor Kerusakan Sarpras", "layanan", hardware = listOf("camera")),
                AppFeature("approvals.inbox", "Kotak Masuk Persetujuan", "manajemen"),
            ),
            groups = listOf(
                FeatureGroup("akademik", "Akademik"),
                FeatureGroup("layanan", "Layanan"),
                FeatureGroup("manajemen", "Manajemen"),
            ),
        )

        val listedKeys = FeatureCatalog.menuFeatures(capabilities)
            .flatMap { (_, items) -> items.map { it.key } }

        assertEquals(
            listOf("academic.p5_reports", "sarpras.damage_reports", "approvals.inbox"),
            listedKeys,
        )
        assertNotEquals(Icons.Outlined.Apps, FeatureIcons.of("academic.p5_reports"))
        assertNotEquals(Icons.Outlined.Apps, FeatureIcons.of("sarpras.damage_reports"))
        assertNotEquals(Icons.Outlined.Apps, FeatureIcons.of("approvals.inbox"))
    }

    @Test
    fun parentDashboardShortcutsCarrySelectedChildToP5Report() {
        val shortcuts = parentShortcuts("child-uuid-7")
        assertTrue(
            "Expected P5 shortcut routed to child-uuid-7",
            shortcuts.any { it.route == Screen.P5Report.createRoute("child-uuid-7") },
        )
    }

    @Test
    fun fase5UiStatesStartWithHonestNonFabricatedDefaults() {
        val p5 = P5ReportUiState()
        assertTrue(p5.isLoading)
        assertNull(p5.report)

        val sarpras = AssetDamageReportUiState()
        assertTrue(sarpras.isLoadingHistory)
        assertNull(sarpras.scannedAsset)
        assertFalse(sarpras.submitSucceeded)

        val inbox = ApprovalInboxUiState()
        assertTrue(inbox.isLoading)
        assertTrue(inbox.items.isEmpty())

        val rapor = RaporUiState()
        assertNull(rapor.verification)
        assertNull(rapor.previewDocument)

        val older = MutabaahLogItem(1L, "Harian", "Mutabaah", true, "2026-11-29", sholatSubuh = true)
        val newer = MutabaahLogItem(2L, "Harian", "Mutabaah", true, "2026-12-01", sholatSubuh = true, tadarusPages = 3)
        val ibadah = IbadahUiState(mutabaahLogs = listOf(older, newer))
        assertEquals("2026-12-01", ibadah.latestLog?.date)
        assertFalse(ibadah.isSubmitting)
    }
}

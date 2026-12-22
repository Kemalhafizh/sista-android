package com.sultanagung1.sista.ui

import com.sultanagung1.sista.data.model.AppFeature
import com.sultanagung1.sista.data.model.Capabilities
import com.sultanagung1.sista.data.model.CapabilityState
import com.sultanagung1.sista.data.model.FeatureAccess
import com.sultanagung1.sista.data.model.FeatureGroup
import com.sultanagung1.sista.data.model.GateDecision
import com.sultanagung1.sista.ui.navigation.FeatureCatalog
import com.sultanagung1.sista.ui.navigation.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The navigation guard trusts FeatureCatalog for every route. These tests
 * keep it complete (no screen left unguarded by accident) and check the
 * decisions the shell makes from the server's capability list.
 */
class FeatureCatalogTest {

    private fun caps(vararg keys: String, role: String = "x") = Capabilities(
        role = role,
        features = keys.map { AppFeature(key = it, title = it, group = it.substringBefore('.')) },
    )

    private fun ready(vararg keys: String) = CapabilityState.Ready(caps(*keys))

    private val allScreens: List<Screen> = Screen::class.sealedSubclasses.mapNotNull { it.objectInstance }

    @Test
    fun `every screen is either open or needs a feature`() {
        val unclassified = allScreens.map { it.route }.filter {
            it !in FeatureCatalog.OPEN && it !in FeatureCatalog.REQUIRES
        }
        assertEquals("Add these screens to FeatureCatalog", emptyList<String>(), unclassified)
    }

    @Test
    fun `no screen is both open and guarded`() {
        assertEquals(emptySet<String>(), FeatureCatalog.OPEN intersect FeatureCatalog.REQUIRES.keys)
    }

    @Test
    fun `menu entries are navigable routes, never patterns`() {
        // Navigating to "discipline?studentUuid={studentUuid}" handed the screen the
        // literal "{studentUuid}" as the child's id.
        val patterns = FeatureCatalog.ENTRY.filterValues { '{' in it }
        assertEquals(emptyMap<String, String>(), patterns)
    }

    @Test
    fun `a feature's entry screen is one that feature opens`() {
        FeatureCatalog.ENTRY.forEach { (key, route) ->
            val required = FeatureCatalog.requiredFor(route)
            assertTrue("$key opens $route, which does not accept $key", required == null || key in required)
        }
    }

    @Test
    fun `the account's features open their screens and nothing else`() {
        val student = ready("student.schedule", "student.grades", "notifications")

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(student, Screen.Schedule.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(student, Screen.NotificationCenter.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(student, Screen.TeacherDashboard.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(student, Screen.AdminAttendanceOverride.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(student, Screen.ParentDashboard.route))
    }

    @Test
    fun `routes with arguments are judged by their pattern`() {
        val parent = ready("parent.children")
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(parent, Screen.ChildDetail.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(parent, Screen.StudentProfileComprehensive.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(parent, Screen.CbtRoom.route))
    }

    @Test
    fun `a screen shared by two audiences opens for either`() {
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("parent.messages"), Screen.Chat.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("teacher.messages"), Screen.Chat.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("student.grades"), Screen.Chat.route))
    }

    @Test
    fun `open screens stay open while the list loads or fails`() {
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(CapabilityState.Loading, Screen.Profile.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(CapabilityState.Failed("x"), Screen.Settings.route))
        assertEquals(GateDecision.WAITING, FeatureCatalog.decide(CapabilityState.Loading, Screen.Grades.route))
        assertEquals(GateDecision.UNKNOWN, FeatureCatalog.decide(CapabilityState.Failed("x"), Screen.Grades.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(CapabilityState.SignedOut, Screen.Grades.route))
    }

    @Test
    fun `an unknown route is shut, not open`() {
        assertEquals(setOf(FeatureCatalog.NOT_READY), FeatureCatalog.requiredFor("some_new_screen/{id}"))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("student.grades"), "some_new_screen/{id}"))
    }

    @Test
    fun `the bullying report opens with its own feature, which the server gives every account`() {
        // It replaced an SOS screen whose countdown never reached anyone and was shut for all.
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("counseling.bullying_report"), Screen.BullyingReport.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("student.grades"), Screen.BullyingReport.route))
        assertEquals(Screen.BullyingReport.route, FeatureCatalog.ENTRY["counseling.bullying_report"])
    }

    @Test
    fun `the student's remedial list is not opened by a teacher's feature`() {
        // It reads assessments/student/remedials, which answers students only; a teacher got a 403 page.
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("student.remedials"), Screen.RemedialList.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("teacher.assessments"), Screen.RemedialList.route))
    }

    @Test
    fun `home follows the account's features, not a local role`() {
        assertEquals(Screen.AdminDashboard.route, FeatureCatalog.homeRouteFor(caps("admin.dashboard", "admin.class_sessions")))
        assertEquals(Screen.TeacherDashboard.route, FeatureCatalog.homeRouteFor(caps("teacher.sessions")))
        assertEquals(Screen.ParentDashboard.route, FeatureCatalog.homeRouteFor(caps("parent.children")))
        assertEquals(Screen.Home.route, FeatureCatalog.homeRouteFor(caps("student.schedule")))
        assertEquals(Screen.AdminSessionManagement.route, FeatureCatalog.homeRouteFor(caps("admin.class_sessions")))
        // A canteen merchant has no dashboard: they land on Layanan.
        assertEquals(Screen.ServicesHub.route, FeatureCatalog.homeRouteFor(caps("announcements")))
    }

    @Test
    fun `features are grouped in the server's order and empty groups are dropped`() {
        val capabilities = Capabilities(
            features = listOf(
                AppFeature("b1", "B1", "b"),
                AppFeature("a1", "A1", "a"),
                AppFeature("z1", "Z1", "zzz"),
            ),
            groups = listOf(FeatureGroup("a", "A"), FeatureGroup("b", "B"), FeatureGroup("c", "C")),
        )
        val grouped = FeatureAccess.grouped(capabilities)
        assertEquals(listOf("a", "b", "zzz"), grouped.map { it.first.key })
        assertEquals(listOf("b1"), grouped[1].second.map { it.key })
    }

    /**
     * Feature keys whose screens were removed;
     * the server may keep sending them for a while.
     */
    private val removedKeys = listOf(
        "attendance.gps", "attendance.id_qr", "attendance.face_enroll", "student.ai_tutor", "student.ai_essay",
        "student.gamification", "documents.scan", "documents.signature", "admin.executive", "scanner.identity",
        "student.utbk",
    )

    @Test
    fun `removed features have no screen and no gate`() {
        removedKeys.forEach { key ->
            assertTrue("$key still opens a screen", key !in FeatureCatalog.ENTRY)
            assertTrue("$key still guards a route", FeatureCatalog.REQUIRES.values.none { key in it })
        }
    }

    @Test
    fun `keys the app does not know are skipped, in any order with the server`() {
        // A server that still sends the removed keys, and one that already sends
        // a key this app has never heard of: the menu shows only what it can open.
        val capabilities = Capabilities(
            features = (removedKeys + listOf("student.schedule", "student.something_new", "announcements"))
                .map { AppFeature(key = it, title = it, group = "akademik") },
            groups = listOf(FeatureGroup("akademik", "Akademik")),
        )
        val listed = FeatureCatalog.menuFeatures(capabilities).flatMap { (_, features) -> features.map { it.key } }
        assertEquals(listOf("student.schedule", "announcements"), listed)

        val state = CapabilityState.Ready(capabilities)
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(state, Screen.Schedule.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(state, Screen.QrScanner.route))
        assertEquals(Screen.Home.route, FeatureCatalog.homeRouteFor(capabilities))
    }

    @Test
    fun `the menu search matches titles and lists a shared screen once`() {
        val capabilities = Capabilities(
            features = listOf(
                AppFeature("parent.messages", "Pesan", "komunikasi"),
                AppFeature("teacher.messages", "Pesan", "komunikasi"),
                AppFeature("announcements", "Pengumuman", "komunikasi"),
            ),
        )
        assertEquals(listOf("parent.messages", "announcements"), FeatureCatalog.menuFeatures(capabilities).single().second.map { it.key })
        assertEquals(listOf("announcements"), FeatureCatalog.menuFeatures(capabilities, " umum ").single().second.map { it.key })
    }

    @Test
    fun `leave requests and identity profile changes respect audience gates and menu entries`() {
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(CapabilityState.Loading, Screen.ProfileChangeRequests.route))
        assertEquals(Screen.ProfileChangeRequests.route, FeatureCatalog.ENTRY["profile.change_requests"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("parent.children"), Screen.ParentLeaveRequests.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("parent.leave_requests"), Screen.ParentLeaveRequests.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("student.schedule"), Screen.ParentLeaveRequests.route))
        assertEquals(Screen.ParentLeaveRequests.createRoute(), FeatureCatalog.ENTRY["parent.leave_requests"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("teacher.classes"), Screen.TeacherLeaveRequests.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("teacher.sessions"), Screen.TeacherLeaveRequests.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("teacher.leave_requests"), Screen.TeacherLeaveRequests.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("parent.children"), Screen.TeacherLeaveRequests.route))
        assertEquals(Screen.TeacherLeaveRequests.route, FeatureCatalog.ENTRY["teacher.leave_requests"])
    }

    @Test
    fun `p5 reports, sarpras damage reports, and unified approval inbox respect capability gates`() {
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("academic.p5_reports"), Screen.P5Report.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("parent.children"), Screen.P5Report.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("student.schedule"), Screen.P5Report.route))
        assertEquals(Screen.P5Report.createRoute(), FeatureCatalog.ENTRY["academic.p5_reports"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("sarpras.damage_reports"), Screen.AssetDamageReport.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("student.schedule"), Screen.AssetDamageReport.route))
        assertEquals(Screen.AssetDamageReport.createRoute(), FeatureCatalog.ENTRY["sarpras.damage_reports"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("approvals.inbox"), Screen.ApprovalInbox.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("admin.dashboard"), Screen.ApprovalInbox.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("student.schedule"), Screen.ApprovalInbox.route))
        assertEquals(Screen.ApprovalInbox.route, FeatureCatalog.ENTRY["approvals.inbox"])
    }

    @Test
    fun `piket board and gate pass screens respect staff, student, and parent capability gates`() {
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("piket.board"), Screen.DutyBoard.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("student.gate_passes"), Screen.DutyBoard.route))
        assertEquals(Screen.DutyBoard.route, FeatureCatalog.ENTRY["piket.board"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("piket.gate_pass"), Screen.StaffGatePass.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("parent.gate_passes"), Screen.StaffGatePass.route))
        assertEquals(Screen.StaffGatePass.route, FeatureCatalog.ENTRY["piket.gate_pass"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("student.gate_passes"), Screen.StudentGatePasses.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("piket.gate_pass"), Screen.StudentGatePasses.route))
        assertEquals(Screen.StudentGatePasses.route, FeatureCatalog.ENTRY["student.gate_passes"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("parent.gate_passes"), Screen.ParentGatePasses.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("parent.children"), Screen.ParentGatePasses.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("student.gate_passes"), Screen.ParentGatePasses.route))
        assertEquals(Screen.ParentGatePasses.createRoute(), FeatureCatalog.ENTRY["parent.gate_passes"])
    }

    @Test
    fun `busi, morning charity, syahadah, and guru wali screens respect staff, student, and parent capability gates`() {
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("busi.daily"), Screen.BusiDaily.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("student.islamic_certification"), Screen.BusiDaily.route))
        assertEquals(Screen.BusiDaily.route, FeatureCatalog.ENTRY["busi.daily"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("busi.morning_charity"), Screen.MorningCharity.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("student.islamic_certification"), Screen.MorningCharity.route))
        assertEquals(Screen.MorningCharity.route, FeatureCatalog.ENTRY["busi.morning_charity"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("student.islamic_certification"), Screen.StudentIslamicCertification.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("busi.daily"), Screen.StudentIslamicCertification.route))
        assertEquals(Screen.StudentIslamicCertification.route, FeatureCatalog.ENTRY["student.islamic_certification"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("mentor.mentees"), Screen.MentorMentees.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("mentor.mentees"), Screen.MenteeSummary.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("parent.mentoring"), Screen.MentorMentees.route))
        assertEquals(Screen.MentorMentees.route, FeatureCatalog.ENTRY["mentor.mentees"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("parent.mentoring"), Screen.ParentMentoring.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("parent.children"), Screen.ParentMentoring.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("mentor.mentees"), Screen.ParentMentoring.route))
        assertEquals(Screen.ParentMentoring.createRoute(), FeatureCatalog.ENTRY["parent.mentoring"])
    }

    @Test
    fun `snbp board, student snbp, university plan, and parent snbp screens respect capability gates`() {
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("snbp.board"), Screen.SnbpBoard.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("student.snbp"), Screen.SnbpBoard.route))
        assertEquals(Screen.SnbpBoard.route, FeatureCatalog.ENTRY["snbp.board"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("student.snbp"), Screen.StudentSnbp.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("snbp.board"), Screen.StudentSnbp.route))
        assertEquals(Screen.StudentSnbp.route, FeatureCatalog.ENTRY["student.snbp"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("student.university_plan"), Screen.StudentUniversityPlan.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("student.snbp"), Screen.StudentUniversityPlan.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("parent.snbp"), Screen.StudentUniversityPlan.route))
        assertEquals(Screen.StudentUniversityPlan.route, FeatureCatalog.ENTRY["student.university_plan"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("parent.snbp"), Screen.ParentSnbp.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("parent.children"), Screen.ParentSnbp.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("student.snbp"), Screen.ParentSnbp.route))
        assertEquals(Screen.ParentSnbp.createRoute(), FeatureCatalog.ENTRY["parent.snbp"])
    }

    @Test
    fun `graduation documents board, student or alumni portal, and parent portal respect capability gates`() {
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("graduation_documents.board"), Screen.GraduationDocumentsBoard.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("graduation_documents.my"), Screen.GraduationDocumentsBoard.route))
        assertEquals(Screen.GraduationDocumentsBoard.route, FeatureCatalog.ENTRY["graduation_documents.board"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("graduation_documents.my"), Screen.MyGraduationDocuments.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("graduation_documents.board"), Screen.MyGraduationDocuments.route))
        assertEquals(Screen.MyGraduationDocuments.route, FeatureCatalog.ENTRY["graduation_documents.my"])

        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("parent.graduation_documents"), Screen.ParentGraduationDocuments.route))
        assertEquals(GateDecision.OPEN, FeatureCatalog.decide(ready("parent.children"), Screen.ParentGraduationDocuments.route))
        assertEquals(GateDecision.LOCKED, FeatureCatalog.decide(ready("graduation_documents.my"), Screen.ParentGraduationDocuments.route))
        assertEquals(Screen.ParentGraduationDocuments.createRoute(), FeatureCatalog.ENTRY["parent.graduation_documents"])
    }
}

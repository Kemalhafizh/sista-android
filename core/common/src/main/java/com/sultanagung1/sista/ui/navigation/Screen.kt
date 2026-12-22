package com.sultanagung1.sista.ui.navigation

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed class Screen(val route: String, val title: String = "") {
    object Login : Screen("login", "Masuk")
    object ForgotPasswordWhatsapp : Screen("forgot_password_whatsapp", "Reset Kata Sandi WhatsApp")
    object ChangePassword : Screen("change_password?mandatory={mandatory}", "Ubah Kata Sandi") {
        fun createRoute(mandatory: Boolean = false) = "change_password?mandatory=$mandatory"
    }
    object Home : Screen("home", "Beranda")
    /** Every feature this account has, grouped: the same screen for every role. */
    object ServicesHub : Screen("layanan", "Layanan")
    
    // Scanner
    object QrScanner : Screen("qr_scanner", "Pemindai Kamera Multi-Mode")

    // Academic & LMS
    object Schedule : Screen("schedule", "Jadwal Pelajaran")
    object Grades : Screen("grades", "Rapor & Nilai")
    
    // CBT Anti-Cheat
    object CbtList : Screen("cbt_list", "Ujian CBT")
    /** Every way into an exam goes through the token: the screen reads the exam from the student's own list. */
    object CbtTokenEntry : Screen("cbt_token/{examId}", "Token Masuk Ujian") {
        fun createRoute(examId: Long) = "cbt_token/$examId"
    }
    /** Reached only from a validated token; [remainingSeconds] is the server's clock at that moment. */
    object CbtRoom : Screen("cbt_room/{examId}?studentId={studentId}&maxViolations={maxViolations}&remainingSeconds={remainingSeconds}", "Ruang Ujian") {
        fun createRoute(examId: Long, studentId: Long? = null, maxViolations: Int? = null, remainingSeconds: Long? = null) =
            "cbt_room/$examId?studentId=${studentId ?: -1L}&maxViolations=${maxViolations ?: -1}&remainingSeconds=${remainingSeconds ?: -1L}"
    }

    // Ibadah & Character
    object Mutabaah : Screen("mutabaah", "Mutabaah Yaumiyah")
    object TahsinRecorder : Screen("tahsin_recorder", "Setoran Tahfidz")
    object TahsinHistory : Screen("tahsin_history", "Riwayat Setoran Tahsin")
    object TahsinTeacherReview : Screen("tahsin_teacher_review", "Evaluasi Setoran Tahsin")
    object TahsinSubmissionDetail : Screen("tahsin_submission/{submissionId}?teacherMode={teacherMode}", "Detail Setoran Tahsin") {
        fun createRoute(submissionId: Long, teacherMode: Boolean) = "tahsin_submission/$submissionId?teacherMode=$teacherMode"
    }

    // Finance & Library & Counseling
    object Billing : Screen("billing", "Tagihan SPP")
    object BullyingReport : Screen("bullying_report", "Lapor Perundungan")

    // Teacher Screens
    object TeacherDashboard : Screen("teacher_dashboard", "Dashboard Guru")
    object TeacherAttendance : Screen("teacher_attendance/{classroomId}/{scheduleId}/{className}", "Presensi Kelas") {
        /** A class without a name travels as [NO_CLASS_NAME]: an empty path segment would not match the route. */
        fun createRoute(classroomId: Long, scheduleId: Long, className: String): String {
            val encClass = URLEncoder.encode(className.ifBlank { NO_CLASS_NAME }, StandardCharsets.UTF_8.toString())
            return "teacher_attendance/$classroomId/$scheduleId/$encClass"
        }
        const val NO_CLASS_NAME = "-"
    }

    // Parent Screens
    object ParentDashboard : Screen("parent_dashboard", "Portal Wali Murid")
    object ChildDetail : Screen("child_detail/{studentId}", "Detail Perkembangan Anak") {
        fun createRoute(studentId: String) = "child_detail/$studentId"
    }

    // Admin / Principal Screen
    object AdminDashboard : Screen("admin_dashboard", "Executive Command Center")

    // Real-Time Chat & Communication
    object ConversationList : Screen("conversation_list", "Pesan & Konsultasi")
    object Chat : Screen("chat/{conversationId}", "Ruang Konsultasi") {
        fun createRoute(conversationId: String) = "chat/$conversationId"
    }

    // Live Announcements & Notifications
    object AnnouncementFeed : Screen("announcement_feed", "Pengumuman Sekolah")
    object AnnouncementDetail : Screen("announcement_detail/{id}", "Rincian Pengumuman") {
        fun createRoute(id: String) = "announcement_detail/$id"
    }
    object NotificationCenter : Screen("notification_center", "Pusat Notifikasi")


    // Documents & PDF Management
    object PdfViewer : Screen("pdf_viewer?fileUrl={fileUrl}&title={title}&sizeBytes={sizeBytes}", "Rapor & Dokumen PDF") {
        fun createRoute(fileUrl: String, title: String, sizeBytes: Long): String {
            val encodedUrl = java.net.URLEncoder.encode(fileUrl, "UTF-8")
            val encodedTitle = java.net.URLEncoder.encode(title, "UTF-8")
            return "pdf_viewer?fileUrl=$encodedUrl&title=$encodedTitle&sizeBytes=$sizeBytes"
        }
    }
    object DownloadHistory : Screen("download_history", "Manajer Unduhan")

    // Analytics & KPI Dashboards
    object AcademicAnalytics : Screen("academic_analytics", "Analitik Siswa")
    object ClassAnalytics : Screen("class_analytics", "Analitik Kelas")
    object ChildProgress : Screen("child_progress?studentUuid={studentUuid}", "Pantau Progres Anak") {
        fun createRoute(studentUuid: String? = null) =
            if (!studentUuid.isNullOrBlank()) "child_progress?studentUuid=$studentUuid" else "child_progress"
    }

    // Pembaruan Aplikasi & SSO
    object InAppUpdate : Screen("in_app_update", "Pembaruan Aplikasi")

    // User Profile & Settings
    object Profile : Screen("profile", "Profil Saya")
    object Settings : Screen("settings", "Pengaturan Aplikasi")
    object LanguageSettings : Screen("language_settings", "Pengaturan Bahasa")
    object SecuritySettings : Screen("security_settings", "Keamanan & Biometrik")

    // Realistic Roadmap 
    // studentUuid: which child a parent is looking at. Without it a parent
    // with several children always got the first one, whatever child was
    // selected on the dashboard. Always navigate via createRoute(), never
    // `.route` (that would pass the literal "{studentUuid}").
    object Discipline : Screen("discipline?studentUuid={studentUuid}", "Tata Tertib & Poin") {
        fun createRoute(studentUuid: String? = null) =
            if (!studentUuid.isNullOrBlank()) "discipline?studentUuid=$studentUuid" else "discipline"
    }
    object LibraryCatalog : Screen("library_catalog", "E-Pustaka Pintar")
    object Extracurricular : Screen("extracurricular", "Ekstrakurikuler & OSIS")
    object AchievementUpload : Screen("achievement_upload", "Portofolio Prestasi")
    object TeacherEvaluation : Screen("teacher_evaluation", "Evaluasi Guru & E-Voting")

    // Teacher CBT Online Proctoring & Exam Creation
    object TeacherProctor : Screen("teacher_proctor/{examId}", "Pengawas Ujian Daring") {
        fun createRoute(examId: Long) = "teacher_proctor/$examId"
    }
    object TeacherProctorExams : Screen("teacher_proctor_exams", "Pilih Ujian untuk Diawasi")
    object TeacherCreateExam : Screen("teacher_create_exam", "Buat Ulangan Daring")

    // Bank Soal & Auto-Generate Ujian
    object QuestionBank : Screen("question_bank", "Bank Soal Terpusat")
    object AutoGenerateExam : Screen("auto_generate_exam", "Auto-Generate Ujian")

    // E-Rapor Kurikulum Merdeka
    object RaporDetail : Screen("rapor_detail", "Rapor Kurikulum Merdeka")

    // Penilaian Harian & Remedial
    object DailyAssessmentList : Screen("daily_assessment_list", "Penilaian Harian")
    object ScoreInput : Screen("score_input/{assessmentId}", "Input Nilai Siswa") {
        fun createRoute(id: Long) = "score_input/$id"
    }
    object RemedialList : Screen("remedial_list", "Tanggungan Remedial")

    // E-Learning Mobile LMS
    object ElearningClassList : Screen("elearning_class_list", "E-Learning & Ruang Kelas")
    object ElearningClassDetail : Screen("elearning_class_detail/{classId}", "Detail Ruang Kelas") {
        fun createRoute(classId: Long) = "elearning_class_detail/$classId"
    }
    object AssignmentSubmit : Screen("assignment_submit/{assignmentId}", "Kumpulkan Tugas") {
        fun createRoute(assignmentId: Long) = "assignment_submit/$assignmentId"
    }

    // Bimbingan Konseling (BK) Mobile & At-Risk
    object CounselingDashboard : Screen("counseling_dashboard", "Bimbingan Konseling BK")
    object CounselingSessionForm : Screen("counseling_session_form?studentId={studentId}", "Catat Sesi Konseling") {
        fun createRoute(studentId: Long? = null) = "counseling_session_form?studentId=${studentId ?: 0}"
    }
    object StudentCounseling : Screen("student_counseling", "Konsultasi Mandiri Siswa")

    // Profil Komprehensif Siswa 360 Derajat
    object StudentProfileComprehensive : Screen("student_profile_comprehensive?studentId={studentId}", "Profil Siswa 360°") {
        fun createRoute(studentId: Long? = null) = "student_profile_comprehensive?studentId=${studentId ?: 0}"
    }

    // Kalender Pendidikan & Event Sekolah
    object AcademicCalendar : Screen("academic_calendar", "Kalender Pendidikan")
    object EventDetail : Screen("event_detail/{eventId}", "Detail Agenda Sekolah") {
        fun createRoute(eventId: String) = "event_detail/$eventId"
    }

    // SPMB / PPDB Mobile
    object SpmbMobile : Screen("spmb_mobile", "SPMB & PPDB")
    object SpmbInfo : Screen("spmb_info", "Informasi SPMB")
    object SpmbRegistration : Screen("spmb_registration", "Pendaftaran Calon Siswa")
    object SpmbTracking : Screen("spmb_tracking?regNumber={regNumber}", "Lacak Status SPMB") {
        fun createRoute(regNumber: String? = null) = if (!regNumber.isNullOrBlank()) "spmb_tracking?regNumber=$regNumber" else "spmb_tracking"
    }

    // UKS Digital & Buku Kesehatan Siswa
    object UksVisit : Screen("uks_visit", "Kunjungan UKS & Pelayanan Medis")
    object HealthHistory : Screen("health_history?studentId={studentId}", "Riwayat Medis Siswa") {
        fun createRoute(studentId: String? = null) = if (!studentId.isNullOrBlank()) "health_history?studentId=$studentId" else "health_history"
    }

    // Jurnal Guru & Agenda Mengajar Harian
    object TeachingJournalMobile : Screen("teaching_journal_mobile", "Jurnal KBM Harian")
    object JournalForm : Screen("journal_form/{scheduleId}", "Catat Jurnal Mengajar") {
        fun createRoute(scheduleId: String) = "journal_form/$scheduleId"
    }

    // Notifikasi & Parent Experience
    object NotificationSettings : Screen("notification_settings", "Preferensi & Saluran Notifikasi")
    // The child is optional so a menu can open the feed; the dashboard passes
    // the chosen child so a parent of two sees the right one.
    object ChildActivityFeed : Screen("child_activity_feed?studentUuid={studentUuid}", "Aktivitas Harian Siswa") {
        fun createRoute(studentUuid: String? = null) =
            if (!studentUuid.isNullOrBlank()) "child_activity_feed?studentUuid=$studentUuid" else "child_activity_feed"
    }

    // Sesi Kelas Hidup & Presensi Per-Mapel
    object TeacherTodaySessions : Screen("teacher_today_sessions", "Sesi Kelas Hari Ini")
    object TeacherActiveSession : Screen("teacher_active_session/{sessionId}", "Sesi Kelas Aktif") {
        fun createRoute(sessionId: Long) = "teacher_active_session/$sessionId"
    }
    object TeacherAttendanceList : Screen("teacher_attendance_list/{sessionId}", "Daftar Hadir") {
        fun createRoute(sessionId: Long) = "teacher_attendance_list/$sessionId"
    }
    object StudentSessionQrScan : Screen("student_session_qr_scan", "Presensi Kelas")
    object AdminSessionManagement : Screen("admin_session_management", "Manajemen Sesi Kelas")
    object AdminAttendanceOverride : Screen("admin_attendance_override/{sessionId}", "Koreksi Absensi") {
        fun createRoute(sessionId: Long) = "admin_attendance_override/$sessionId"
    }

    // Pengajuan Izin & Sakit Siswa serta Perubahan Identitas Terverifikasi
    object ParentLeaveRequests : Screen("parent_leave_requests?studentUuid={studentUuid}", "Izin & Sakit Anak") {
        fun createRoute(studentUuid: String? = null) =
            if (!studentUuid.isNullOrBlank()) "parent_leave_requests?studentUuid=$studentUuid" else "parent_leave_requests"
    }
    object TeacherLeaveRequests : Screen("teacher_leave_requests", "Persetujuan Izin Siswa")
    object ProfileChangeRequests : Screen("profile_change_requests", "Perubahan Data Identitas")

    // Rapor Projek P5, QR Sarpras, & Kotak Masuk Persetujuan Terpadu
    object P5Report : Screen("p5_report?studentUuid={studentUuid}", "Rapor Projek P5") {
        fun createRoute(studentUuid: String? = null) =
            if (!studentUuid.isNullOrBlank()) "p5_report?studentUuid=$studentUuid" else "p5_report"
    }
    object AssetDamageReport : Screen("asset_damage_report?assetUuid={assetUuid}", "Lapor Kerusakan Aset") {
        fun createRoute(assetUuid: String? = null) =
            if (!assetUuid.isNullOrBlank()) "asset_damage_report?assetUuid=$assetUuid" else "asset_damage_report"
    }
    object ApprovalInbox : Screen("approval_inbox", "Kotak Masuk Persetujuan")

    // Operasional Piket Harian, Guru Inval & Gate Pass QR
    object DutyBoard : Screen("piket_board", "Papan Piket & Inval")
    object StaffGatePass : Screen("piket_gate_pass", "Gate Pass & Gerbang")
    object StudentGatePasses : Screen("student_gate_passes", "Gate Pass Saya")
    object ParentGatePasses : Screen("parent_gate_passes?studentUuid={studentUuid}", "Gate Pass Anak") {
        fun createRoute(studentUuid: String? = null) =
            if (!studentUuid.isNullOrBlank()) "parent_gate_passes?studentUuid=$studentUuid" else "parent_gate_passes"
    }

    // Program Khas SULAONE (BUSI, Sedekah Pagi, Syahadah) & Guru Wali 7 KASIAT
    object BusiDaily : Screen("busi_daily", "BUSI & Syahadah")
    object MorningCharity : Screen("busi_morning_charity", "Sedekah Pagi Kolektif")
    object StudentIslamicCertification : Screen("student_islamic_certification", "Syahadah & Guru Wali")
    object MentorMentees : Screen("mentor_mentees", "Guru Wali & 7 KASIAT")
    object MenteeSummary : Screen("mentor_mentee_summary/{studentKey}", "Ringkasan 360° Bimbingan") {
        fun createRoute(studentKey: String) = "mentor_mentee_summary/$studentKey"
    }
    object ParentMentoring : Screen("parent_mentoring?studentUuid={studentUuid}", "Bimbingan & Syahadah Anak") {
        fun createRoute(studentUuid: String? = null) =
            if (!studentUuid.isNullOrBlank()) "parent_mentoring?studentUuid=$studentUuid" else "parent_mentoring"
    }

    // Pemeringkatan Eligible SNBP 40% / PDSS & Pemetaan PTN Kelas XII
    object SnbpBoard : Screen("snbp_board", "SNBP & Pemetaan PTN")
    object StudentSnbp : Screen("student_snbp", "Status Eligibilitas SNBP")
    object StudentUniversityPlan : Screen("student_university_plan", "Rencana Studi PTN")
    object ParentSnbp : Screen("parent_snbp?studentUuid={studentUuid}", "Status SNBP & Rencana Studi Anak") {
        fun createRoute(studentUuid: String? = null) =
            if (!studentUuid.isNullOrBlank()) "parent_snbp?studentUuid=$studentUuid" else "parent_snbp"
    }

    // Pasca-Kelulusan TU SMA (SKL ber-QR, Ijazah, Kliring & Legalisir Alumni)
    object GraduationDocumentsBoard : Screen("graduation_documents_board", "SKL, Ijazah & Legalisir")
    object MyGraduationDocuments : Screen("my_graduation_documents", "Dokumen Kelulusan Saya")
    object ParentGraduationDocuments : Screen("parent_graduation_documents?studentUuid={studentUuid}", "Dokumen Kelulusan Anak") {
        fun createRoute(studentUuid: String? = null) =
            if (!studentUuid.isNullOrBlank()) "parent_graduation_documents?studentUuid=$studentUuid" else "parent_graduation_documents"
    }
}




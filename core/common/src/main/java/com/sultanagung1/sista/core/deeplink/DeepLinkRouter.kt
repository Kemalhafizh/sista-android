package com.sultanagung1.sista.core.deeplink

import android.net.Uri
import com.sultanagung1.sista.ui.navigation.Screen

object DeepLinkRouter {

    private val SAFE_ID_REGEX = Regex("""^[A-Za-z0-9_\-]{1,64}$""")

    fun resolveRoute(uri: Uri?): String? {
        if (uri == null) return null

        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host ?: ""
        val path = uri.path ?: ""

        // Handle sulaone:// scheme
        if (scheme == "sulaone") {
            return resolveCustomScheme(host, path, uri.lastPathSegment)
        }

        // Handle https://*.sultanagung1.sch.id/* and https://*.smaislamsultanagung1smg.sch.id/* Web Links
        if (scheme == "https" && isTrustedWebHost(host)) {
            return resolveTrustedWebPath(path)
        }

        return null
    }

    private fun isTrustedWebHost(rawHost: String): Boolean {
        val host = rawHost.trim().lowercase()
        if (host.isEmpty() || host.contains('@')) return false
        return host == "sista.sultanagung1.sch.id" ||
            host == "api.sultanagung1.sch.id" ||
            host.endsWith(".sultanagung1.sch.id") ||
            host == "smaislamsultanagung1smg.sch.id" ||
            host.endsWith(".smaislamsultanagung1smg.sch.id")
    }

    private fun resolveCustomScheme(host: String, path: String, lastSegment: String?): String? {
        val cleanLast = lastSegment?.takeIf { it.isNotBlank() && it != host && SAFE_ID_REGEX.matches(it) }
        return when (host.lowercase()) {
            // Presence is the class QR, scanned per lesson.
            "attendance" -> Screen.StudentSessionQrScan.route
            "scanner", "qr" -> Screen.QrScanner.route
            // An exam is only ever entered through its token.
            "cbt" -> lastSegment?.toLongOrNull()
                ?.let { Screen.CbtTokenEntry.createRoute(it) } ?: Screen.CbtList.route
            "billing", "spp" -> Screen.Billing.route
            "schedule" -> Screen.Schedule.route
            // class-session pushes (sesi dimulai, pengingat jadwal).
            "class-session" -> classSessionRoute(lastSegment)
            "grades", "rapor" -> Screen.PdfViewer.route
            "pdf" -> Screen.PdfViewer.route
            "sos", "emergency", "bullying" -> Screen.BullyingReport.route
            "mutabaah" -> Screen.Mutabaah.route
            "tahsin" -> Screen.TahsinRecorder.route
            "announcement" -> if (cleanLast != null) Screen.AnnouncementDetail.createRoute(cleanLast) else Screen.AnnouncementFeed.route
            "chat" -> if (cleanLast != null) Screen.Chat.createRoute(cleanLast) else Screen.ConversationList.route
            "settings" -> Screen.Settings.route
            "profile" -> Screen.Profile.route
            // Fingerprint sign-in lives on the security page.
            "biometrics" -> Screen.SecuritySettings.route
            // Piket, Inval & Gate Pass QR
            "piket" -> if (path.contains("gate", ignoreCase = true)) Screen.StaffGatePass.route else Screen.DutyBoard.route
            "gate-pass", "gate_pass" -> Screen.StudentGatePasses.route
            // BUSI, Sedekah Pagi, Syahadah & Guru Wali 7 KASIAT
            "busi" -> if (path.contains("charity", ignoreCase = true) || path.contains("sedekah", ignoreCase = true)) {
                Screen.MorningCharity.route
            } else {
                Screen.BusiDaily.route
            }
            "syahadah" -> Screen.StudentIslamicCertification.route
            "mentor", "guru-wali" -> if (cleanLast != null) Screen.MenteeSummary.createRoute(cleanLast) else Screen.MentorMentees.route
            // SNBP & Pemetaan PTN
            "snbp" -> if (path.contains("student", ignoreCase = true)) Screen.StudentSnbp.route else Screen.SnbpBoard.route
            "university-plan" -> Screen.StudentUniversityPlan.route
            // SKL, Ijazah, Kliring & Legalisir
            "graduation", "skl", "ijazah" -> if (path.contains("board", ignoreCase = true) || path.contains("staff", ignoreCase = true)) {
                Screen.GraduationDocumentsBoard.route
            } else {
                Screen.MyGraduationDocuments.route
            }
            else -> null
        }
    }

    private fun resolveTrustedWebPath(rawPath: String): String? {
        val path = "/" + rawPath.trim().trimStart('/')
        return when {
            path.startsWith("/app/attendance") -> Screen.StudentSessionQrScan.route
            path.startsWith("/app/cbt") -> Screen.CbtList.route
            path.startsWith("/app/billing") -> Screen.Billing.route
            path.startsWith("/app/rapor") -> Screen.PdfViewer.route
            path.startsWith("/app/announcement") -> Screen.AnnouncementFeed.route
            // Role portal & operational web action_url parity
            path == "/dashboard" -> Screen.Home.route
            path == "/parent-portal" || path.startsWith("/parent-portal/") -> Screen.ParentDashboard.route
            path == "/piket" -> Screen.DutyBoard.route
            path.startsWith("/piket/gate-passes") -> Screen.StaffGatePass.route
            path.startsWith("/keislaman/busi/morning-charity") -> Screen.MorningCharity.route
            path.startsWith("/keislaman/busi") -> Screen.BusiDaily.route
            path == "/guru-wali" -> Screen.MentorMentees.route
            path.startsWith("/guru-wali/mentees/") -> {
                val id = path.removePrefix("/guru-wali/mentees/").substringBefore('/').takeIf { SAFE_ID_REGEX.matches(it) }
                if (id != null) Screen.MenteeSummary.createRoute(id) else Screen.MentorMentees.route
            }
            path.startsWith("/akademik/snbp") -> Screen.SnbpBoard.route
            path.startsWith("/siswa/rencana-ptn") -> Screen.StudentUniversityPlan.route
            path.startsWith("/siswa/snbp") -> Screen.StudentSnbp.route
            path.startsWith("/akademik/dokumen-kelulusan") -> Screen.GraduationDocumentsBoard.route
            path.startsWith("/siswa/dokumen-kelulusan") -> Screen.MyGraduationDocuments.route
            else -> null
        }
    }

    /**
     * Normalize backend notification `route` or relative `action_url` values (Fase 6A–6D)
     * into canonical Jetpack Compose Navigation route strings.
     */
    private fun normalizeAliasOrActionPath(candidate: String): String? {
        if (candidate.startsWith("/")) {
            return resolveTrustedWebPath(candidate)
        }
        val cleaned = candidate.trim('/')
        val parts = cleaned.split('/')
        return when {
            cleaned == "piket/board" -> Screen.DutyBoard.route
            cleaned == "piket/gate_passes" || cleaned == "piket/gate-passes" -> Screen.StaffGatePass.route
            cleaned == "student/gate_passes" -> Screen.StudentGatePasses.route
            parts.size == 3 && parts[0] == "parent" && parts[1] == "gate_passes" && SAFE_ID_REGEX.matches(parts[2]) ->
                Screen.ParentGatePasses.createRoute(parts[2])
            cleaned == "parent/gate_passes" -> "parent_gate_passes"

            cleaned == "busi/daily" -> Screen.BusiDaily.route
            cleaned == "busi/morning_charity" -> Screen.MorningCharity.route
            cleaned == "student/islamic_certification" -> Screen.StudentIslamicCertification.route
            cleaned == "mentor/mentees" -> Screen.MentorMentees.route
            parts.size == 3 && parts[0] == "mentor" && parts[1] == "mentees" && SAFE_ID_REGEX.matches(parts[2]) ->
                Screen.MenteeSummary.createRoute(parts[2])
            parts.size == 3 && parts[0] == "parent" && parts[1] == "mentoring" && SAFE_ID_REGEX.matches(parts[2]) ->
                Screen.ParentMentoring.createRoute(parts[2])
            cleaned == "parent/mentoring" -> "parent_mentoring"

            cleaned == "snbp/board" -> Screen.SnbpBoard.route
            cleaned == "student/snbp" -> Screen.StudentSnbp.route
            cleaned == "student/university_plan" -> Screen.StudentUniversityPlan.route
            parts.size == 3 && parts[0] == "parent" && parts[1] == "snbp" && SAFE_ID_REGEX.matches(parts[2]) ->
                Screen.ParentSnbp.createRoute(parts[2])
            cleaned == "parent/snbp" -> "parent_snbp"

            cleaned == "graduation/board" -> Screen.GraduationDocumentsBoard.route
            cleaned == "graduation/my" -> Screen.MyGraduationDocuments.route
            parts.size == 3 && parts[0] == "parent" && parts[1] == "graduation_documents" && SAFE_ID_REGEX.matches(parts[2]) ->
                Screen.ParentGraduationDocuments.createRoute(parts[2])
            cleaned == "parent/graduation_documents" -> "parent_graduation_documents"

            cleaned == "parent/dashboard" -> Screen.ParentDashboard.route
            else -> null
        }
    }

    /**
     * `sulaone://class-session/scan` (student: scan the teacher's QR),
     * `…/teach` (teacher: today's sessions), `…/manage` (admin/Waka/TU),
     * `…/active/{sessionId}` (teacher: open that running session).
     */
    fun classSessionRoute(lastSegment: String?): String? = when (lastSegment) {
        "scan" -> Screen.StudentSessionQrScan.route
        "teach" -> Screen.TeacherTodaySessions.route
        "manage" -> Screen.AdminSessionManagement.route
        else -> lastSegment?.toLongOrNull()?.let { Screen.TeacherActiveSession.createRoute(it) }
    }

    /**
     * Class-session pushes carry `data.type` (+ `session_id`), not a route:
     * started → the student's QR scanner; auto-closed → the teacher's session
     * summary. `class_session_alpha` opens the app normally.
     */
    fun classSessionPushRoute(type: String?, sessionId: String?): String? = when (type) {
        "class_session_started" -> Screen.StudentSessionQrScan.route
        "class_session_auto_closed" ->
            sessionId?.toLongOrNull()?.let { Screen.TeacherActiveSession.createRoute(it) } ?: Screen.TeacherTodaySessions.route
        else -> null
    }

    private val exactSafeInternalRoutes = setOf(
        Screen.Home.route,
        Screen.ServicesHub.route,
        Screen.Schedule.route,
        Screen.Grades.route,
        Screen.CbtList.route,
        Screen.Mutabaah.route,
        Screen.TahsinRecorder.route,
        Screen.TahsinHistory.route,
        Screen.Billing.route,
        Screen.BullyingReport.route,
        Screen.TeacherDashboard.route,
        Screen.ParentDashboard.route,
        Screen.AdminDashboard.route,
        Screen.ConversationList.route,
        Screen.AnnouncementFeed.route,
        Screen.NotificationCenter.route,
        Screen.DownloadHistory.route,
        Screen.Profile.route,
        Screen.Settings.route,
        Screen.SecuritySettings.route,
        Screen.LibraryCatalog.route,
        Screen.Extracurricular.route,
        Screen.AchievementUpload.route,
        Screen.RaporDetail.route,
        Screen.AcademicCalendar.route,
        Screen.StudentSessionQrScan.route,
        Screen.TeacherTodaySessions.route,
        Screen.AdminSessionManagement.route,
        Screen.TeacherLeaveRequests.route,
        Screen.ApprovalInbox.route,
        // Piket, Inval & Gate Pass QR
        Screen.DutyBoard.route,
        Screen.StaffGatePass.route,
        Screen.StudentGatePasses.route,
        // BUSI, Sedekah Pagi, Syahadah & Guru Wali 7 KASIAT
        Screen.BusiDaily.route,
        Screen.MorningCharity.route,
        Screen.StudentIslamicCertification.route,
        Screen.MentorMentees.route,
        // SNBP 40% / PDSS & Pemetaan PTN Kelas XII
        Screen.SnbpBoard.route,
        Screen.StudentSnbp.route,
        Screen.StudentUniversityPlan.route,
        // SKL QR, Ijazah, Kliring & Legalisir Alumni
        Screen.GraduationDocumentsBoard.route,
        Screen.MyGraduationDocuments.route,
    )

    private val parameterizedSafeRoutePatterns = listOf(
        Regex("""^cbt_token/\d{1,18}$"""),
        Regex("""^announcement_detail/[A-Za-z0-9_\-]{1,64}$"""),
        Regex("""^chat/[A-Za-z0-9_\-]{1,64}$"""),
        Regex("""^event_detail/[A-Za-z0-9_\-]{1,64}$"""),
        Regex("""^teacher_active_session/\d{1,18}$"""),
        Regex("""^child_detail/[A-Za-z0-9_\-]{1,64}$"""),
        Regex("""^discipline(?:\?studentUuid=[A-Za-z0-9_\-]{1,64})?$"""),
        Regex("""^child_progress(?:\?studentUuid=[A-Za-z0-9_\-]{1,64})?$"""),
        Regex("""^child_activity_feed(?:\?studentUuid=[A-Za-z0-9_\-]{1,64})?$"""),
        Regex("""^parent_leave_requests(?:\?studentUuid=[A-Za-z0-9_\-]{1,64})?$"""),
        Regex("""^p5_report(?:\?studentUuid=[A-Za-z0-9_\-]{1,64})?$"""),
        Regex("""^asset_damage_report(?:\?assetUuid=[A-Za-z0-9_\-]{1,64})?$"""),
        // Mentoring & parent portal parameterized destinations
        Regex("""^mentor_mentee_summary/[A-Za-z0-9_\-]{1,64}$"""),
        Regex("""^parent_gate_passes(?:\?studentUuid=[A-Za-z0-9_\-]{1,64})?$"""),
        Regex("""^parent_mentoring(?:\?studentUuid=[A-Za-z0-9_\-]{1,64})?$"""),
        Regex("""^parent_snbp(?:\?studentUuid=[A-Za-z0-9_\-]{1,64})?$"""),
        Regex("""^parent_graduation_documents(?:\?studentUuid=[A-Za-z0-9_\-]{1,64})?$"""),
    )

    /**
     * Validates untrusted route strings arriving via FCM data payloads (POF-10 & POF-W2-09).
     * Blocks arbitrary navigation (such as `cbt_room/...` bypassing exam token entry,
     * `pdf_viewer?fileUrl=https://attacker.tld/...`, path traversal, or `javascript:` URIs)
     * while resolving all canonical Fase 6A–6D mobile routes and backend `action_url` paths.
     */
    fun sanitizeInternalRoute(rawRoute: String?): String? {
        val candidate = rawRoute?.trim()?.takeIf { it.isNotEmpty() && it.length <= 200 } ?: return null
        if (candidate.contains("..") || candidate.contains('\n') || candidate.contains('\r') || candidate.contains('\\')) {
            return null
        }
        val lower = candidate.lowercase()
        if (lower.startsWith("javascript:") || lower.startsWith("file:") || lower.startsWith("content:") || lower.startsWith("data:")) {
            return null
        }
        if (lower.startsWith("sulaone://") || lower.startsWith("https://")) {
            val androidUri = runCatching { Uri.parse(candidate) }.getOrNull()
            if (androidUri != null && !androidUri.scheme.isNullOrBlank()) {
                return resolveRoute(androidUri)
            }
            return resolveJavaUriFallback(candidate)
        }
        if (candidate.contains("://")) {
            return null
        }
        normalizeAliasOrActionPath(candidate)?.let { normalized ->
            return normalized
        }
        if (candidate in exactSafeInternalRoutes) {
            return candidate
        }
        return candidate.takeIf { route -> parameterizedSafeRoutePatterns.any { it.matches(route) } }
    }

    private fun resolveJavaUriFallback(raw: String): String? {
        val jUri = runCatching { java.net.URI(raw) }.getOrNull() ?: return null
        val scheme = jUri.scheme?.lowercase() ?: return null
        val host = jUri.host.orEmpty()
        val path = jUri.path.orEmpty()
        val lastSeg = path.trim('/').substringAfterLast('/', "").ifBlank { null }
        if (scheme == "sulaone") {
            return resolveCustomScheme(host, path, lastSeg)
        }
        if (scheme == "https" && isTrustedWebHost(host)) {
            return resolveTrustedWebPath(path)
        }
        return null
    }
}

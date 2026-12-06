package com.sultanagung1.sista.core.deeplink

import android.net.Uri
import com.sultanagung1.sista.ui.navigation.Screen

object DeepLinkRouter {

    fun resolveRoute(uri: Uri?): String? {
        if (uri == null) return null

        val scheme = uri.scheme
        val host = uri.host ?: ""
        val path = uri.path ?: ""

        // Handle sulaone:// scheme
        if (scheme == "sulaone") {
            return when (host) {
                // Presence is the class QR, scanned per lesson.
                "attendance" -> Screen.StudentSessionQrScan.route
                "scanner", "qr" -> Screen.QrScanner.route
                // An exam is only ever entered through its token.
                "cbt" -> uri.lastPathSegment?.toLongOrNull()
                    ?.let { Screen.CbtTokenEntry.createRoute(it) } ?: Screen.CbtList.route
                "billing", "spp" -> Screen.Billing.route
                "schedule" -> Screen.Schedule.route
                // class-session pushes (sesi dimulai, pengingat jadwal).
                "class-session" -> classSessionRoute(uri.lastPathSegment)
                "grades", "rapor" -> Screen.PdfViewer.route
                "pdf" -> Screen.PdfViewer.route
                "sos", "emergency", "bullying" -> Screen.BullyingReport.route
                "mutabaah" -> Screen.Mutabaah.route
                "tahsin" -> Screen.TahsinRecorder.route
                "announcement" -> {
                    val id = uri.lastPathSegment
                    if (id != null && id != "announcement") {
                        Screen.AnnouncementDetail.createRoute(id)
                    } else {
                        Screen.AnnouncementFeed.route
                    }
                }
                "chat" -> {
                    val id = uri.lastPathSegment
                    if (id != null && id != "chat") {
                        Screen.Chat.createRoute(id)
                    } else {
                        Screen.ConversationList.route
                    }
                }
                "settings" -> Screen.Settings.route
                "profile" -> Screen.Profile.route
                // Fingerprint sign-in lives on the security page.
                "biometrics" -> Screen.SecuritySettings.route
                else -> null
            }
        }

        // Handle https://sista.sultanagung1.sch.id/app/* Web Links
        val isTrustedHost = host.equals("sista.sultanagung1.sch.id", ignoreCase = true) ||
                host.equals("api.sultanagung1.sch.id", ignoreCase = true) ||
                (host.endsWith(".sultanagung1.sch.id", ignoreCase = true) && !host.contains("@"))
        if (scheme == "https" && isTrustedHost) {
            return when {
                path.startsWith("/app/attendance") -> Screen.StudentSessionQrScan.route
                path.startsWith("/app/cbt") -> Screen.CbtList.route
                path.startsWith("/app/billing") -> Screen.Billing.route
                path.startsWith("/app/rapor") -> Screen.PdfViewer.route
                path.startsWith("/app/announcement") -> Screen.AnnouncementFeed.route
                else -> null
            }
        }

        return null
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
    )

    private val parameterizedSafeRoutePatterns = listOf(
        Regex("""^cbt_token/\d{1,18}$"""),
        Regex("""^announcement_detail/[A-Za-z0-9_\-]{1,64}$"""),
        Regex("""^chat/[A-Za-z0-9_\-]{1,64}$"""),
        Regex("""^event_detail/[A-Za-z0-9_\-]{1,64}$"""),
        Regex("""^teacher_active_session/\d{1,18}$"""),
        Regex("""^child_detail/[A-Za-z0-9_\-]{1,64}$"""),
        Regex("""^discipline(?:\?studentUuid=[A-Za-z0-9\-]{1,64})?$"""),
        Regex("""^child_progress(?:\?studentUuid=[A-Za-z0-9\-]{1,64})?$"""),
        Regex("""^child_activity_feed(?:\?studentUuid=[A-Za-z0-9\-]{1,64})?$"""),
        Regex("""^parent_leave_requests(?:\?studentUuid=[A-Za-z0-9\-]{1,64})?$"""),
        Regex("""^p5_report(?:\?studentUuid=[A-Za-z0-9\-]{1,64})?$"""),
    )

    /**
     * Validates untrusted route strings arriving via FCM data payloads (POF-10).
     * Blocks arbitrary navigation (such as `cbt_room/...` bypassing exam token entry,
     * `pdf_viewer?fileUrl=https://attacker.tld/...`, path traversal, or `javascript:` URIs).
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
            if (androidUri != null) {
                return resolveRoute(androidUri)
            }
            return resolveJavaUriFallback(candidate)
        }
        if (candidate.contains("://")) {
            return null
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
            return when (host) {
                "attendance" -> Screen.StudentSessionQrScan.route
                "scanner", "qr" -> Screen.QrScanner.route
                "cbt" -> lastSeg?.toLongOrNull()?.let { Screen.CbtTokenEntry.createRoute(it) } ?: Screen.CbtList.route
                "billing", "spp" -> Screen.Billing.route
                "schedule" -> Screen.Schedule.route
                "class-session" -> classSessionRoute(lastSeg)
                "grades", "rapor", "pdf" -> Screen.PdfViewer.route
                "sos", "emergency", "bullying" -> Screen.BullyingReport.route
                "mutabaah" -> Screen.Mutabaah.route
                "tahsin" -> Screen.TahsinRecorder.route
                "announcement" -> if (lastSeg != null) Screen.AnnouncementDetail.createRoute(lastSeg) else Screen.AnnouncementFeed.route
                "chat" -> if (lastSeg != null) Screen.Chat.createRoute(lastSeg) else Screen.ConversationList.route
                "settings" -> Screen.Settings.route
                "profile" -> Screen.Profile.route
                "biometrics" -> Screen.SecuritySettings.route
                else -> null
            }
        }
        val isTrustedHost = host.equals("sista.sultanagung1.sch.id", ignoreCase = true) ||
            host.equals("api.sultanagung1.sch.id", ignoreCase = true) ||
            (host.endsWith(".sultanagung1.sch.id", ignoreCase = true) && !host.contains("@"))
        if (scheme == "https" && isTrustedHost) {
            return when {
                path.startsWith("/app/attendance") -> Screen.StudentSessionQrScan.route
                path.startsWith("/app/cbt") -> Screen.CbtList.route
                path.startsWith("/app/billing") -> Screen.Billing.route
                path.startsWith("/app/rapor") -> Screen.PdfViewer.route
                path.startsWith("/app/announcement") -> Screen.AnnouncementFeed.route
                else -> null
            }
        }
        return null
    }
}

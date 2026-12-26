package com.sultanagung1.sista.security

import com.sultanagung1.sista.core.deeplink.DeepLinkRouter
import com.sultanagung1.sista.core.document.DownloadManager
import com.sultanagung1.sista.core.network.IdempotencyInterceptor
import com.sultanagung1.sista.ui.document.PdfDocumentUrlPolicy
import com.sultanagung1.sista.ui.navigation.Screen
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files

class Wave2Fase6AndroidSecurityAndQcTest {

    private fun resolveRepoRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".").canonicalFile
        return if (File(cwd, "settings.gradle").exists() || File(cwd, "settings.gradle.kts").exists()) {
            cwd
        } else {
            cwd.parentFile ?: cwd
        }
    }

    @Test
    fun `POF-W2-02 PdfDocumentUrlPolicy attaches Sanctum Bearer token, validates PDF magic bytes, blocks external hosts, and isolates per-user preview cache`() {
        // 1. Per-user SHA-256 preview cache isolation on identical /my/skl-pdf URL
        val tempRoot = Files.createTempDirectory("wave2_pdf_test").toFile()
        try {
            val sharedUrl = "https://api.sultanagung1.sch.id/api/v1/graduation-documents/my/skl-pdf"
            val studentACache = PdfDocumentUrlPolicy.buildScopedPreviewCacheFile(tempRoot, "101", sharedUrl)
            val studentBCache = PdfDocumentUrlPolicy.buildScopedPreviewCacheFile(tempRoot, "202", sharedUrl)
            val anonCache = PdfDocumentUrlPolicy.buildScopedPreviewCacheFile(tempRoot, null, sharedUrl)

            assertNotEquals("Student A and Student B must never share a cached SKL PDF file", studentACache, studentBCache)
            assertNotEquals("Anonymous cache must never collide with authenticated user cache", studentACache, anonCache)

            // 2. Arbitrary external HTTPS domains are blocked while official school domains are permitted
            assertNotNull(PdfDocumentUrlPolicy.validateRemoteUrl("https://sista.sultanagung1.sch.id/api/v1/graduation-documents/my/skl-pdf", allowDebugLoopback = false))
            assertNotNull(PdfDocumentUrlPolicy.validateRemoteUrl("https://sista.smaislamsultanagung1smg.sch.id/api/v1/graduation-documents/my/skl-pdf", allowDebugLoopback = false))
            assertNull(
                "Untrusted third-party HTTPS domains must be rejected by PdfDocumentUrlPolicy",
                PdfDocumentUrlPolicy.validateRemoteUrl("https://attacker.example/fake-skl.pdf", allowDebugLoopback = false)
            )
            assertFalse(
                "DownloadManager must reject untrusted third-party HTTPS domains",
                DownloadManager.isAllowedDownloadUrl("https://attacker.example/fake-skl.pdf", allowDebugLoopback = false)
            )
            assertTrue(
                "DownloadManager must allow official school HTTPS domain",
                DownloadManager.isAllowedDownloadUrl("https://api.sultanagung1.sch.id/api/v1/graduation-documents/my/skl-pdf", allowDebugLoopback = false)
            )

            // 3. Authenticated download sends Authorization: Bearer + Accept: application/pdf and rejects non-PDF login HTML
            val server = MockWebServer()
            server.start()
            try {
                val loopbackUrl = server.url("/api/v1/graduation-documents/my/skl-pdf")
                    .toString()
                    .replace("localhost", "127.0.0.1")

                // 3a. Valid PDF with Sanctum token succeeds and sends Bearer header
                val validPdf = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF"
                server.enqueue(
                    MockResponse()
                        .setResponseCode(200)
                        .addHeader("Content-Type", "application/pdf")
                        .setBody(validPdf)
                )

                val destValid = File(tempRoot, "skl_valid.pdf")
                PdfDocumentUrlPolicy.downloadValidatedPdf(
                    rawUrl = loopbackUrl,
                    destinationFile = destValid,
                    allowDebugLoopback = true,
                    authToken = "sanctum-test-token-dummy",
                )

                val recorded = server.takeRequest()
                assertEquals("Bearer sanctum-test-token-dummy", recorded.getHeader("Authorization"))
                assertEquals("application/pdf", recorded.getHeader("Accept"))
                assertTrue(destValid.exists())

                // 3b. HTML login page masquerading as 200 OK must be rejected by %PDF- magic header check
                server.enqueue(
                    MockResponse()
                        .setResponseCode(200)
                        .addHeader("Content-Type", "text/html")
                        .setBody("<html><body>Login Required</body></html>")
                )

                val destHtml = File(tempRoot, "skl_html_rejected.pdf")
                var rejectedInvalidPdf = false
                try {
                    PdfDocumentUrlPolicy.downloadValidatedPdf(
                        rawUrl = loopbackUrl,
                        destinationFile = destHtml,
                        allowDebugLoopback = true,
                        authToken = "sanctum-test-token-dummy",
                    )
                } catch (_: IOException) {
                    rejectedInvalidPdf = true
                }
                assertTrue("Non-PDF HTML response must be rejected before caching", rejectedInvalidPdf)
                assertFalse("Rejected non-PDF file must never be committed to cache", destHtml.exists())
            } finally {
                server.shutdown()
            }
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `POF-W2-06 IdempotencyInterceptor eliminates ThreadLocal race and OfflineActionQueue passes per-item deterministic headers`() {
        val fields = IdempotencyInterceptor.Companion::class.java.declaredFields
        assertFalse(
            "IdempotencyInterceptor must not use ThreadLocal across Retrofit coroutine dispatchers",
            fields.any { ThreadLocal::class.java.isAssignableFrom(it.type) }
        )

        val root = resolveRepoRoot()
        val queueSource = File(root, "core/network/src/main/java/com/sultanagung1/sista/core/sync/OfflineActionQueue.kt").readText()
        assertFalse("OfflineActionQueue must not reference ThreadLocal activeKey", queueSource.contains("activeKey"))
        assertTrue(
            "OfflineActionQueue MUTABAAH_LOG loop must derive unique deterministic per-item keys",
            queueSource.contains("\"\${action.id}:\$index\"")
        )
    }

    @Test
    fun `POF-W2-09 DeepLinkRouter resolves all Fase 6A-6D notification routes and backend action_url paths while blocking unsafe schemes`() {
        // Fase 6A: Piket & Gate Pass
        assertEquals(Screen.DutyBoard.route, DeepLinkRouter.sanitizeInternalRoute("piket/board"))
        assertEquals(Screen.StaffGatePass.route, DeepLinkRouter.sanitizeInternalRoute("piket/gate_passes"))
        assertEquals(Screen.StaffGatePass.route, DeepLinkRouter.sanitizeInternalRoute("/piket/gate-passes"))
        assertEquals(Screen.StudentGatePasses.route, DeepLinkRouter.sanitizeInternalRoute("student/gate_passes"))
        assertEquals("parent_gate_passes?studentUuid=42", DeepLinkRouter.sanitizeInternalRoute("parent/gate_passes/42"))

        // Fase 6B: BUSI, Sedekah Pagi, Syahadah & Guru Wali 7 KASIAT
        assertEquals(Screen.BusiDaily.route, DeepLinkRouter.sanitizeInternalRoute("busi/daily"))
        assertEquals(Screen.BusiDaily.route, DeepLinkRouter.sanitizeInternalRoute("/keislaman/busi"))
        assertEquals(Screen.MorningCharity.route, DeepLinkRouter.sanitizeInternalRoute("busi/morning_charity"))
        assertEquals(Screen.StudentIslamicCertification.route, DeepLinkRouter.sanitizeInternalRoute("student/islamic_certification"))
        assertEquals(Screen.MentorMentees.route, DeepLinkRouter.sanitizeInternalRoute("mentor/mentees"))
        assertEquals("mentor_mentee_summary/15", DeepLinkRouter.sanitizeInternalRoute("mentor/mentees/15"))
        assertEquals("parent_mentoring?studentUuid=15", DeepLinkRouter.sanitizeInternalRoute("parent/mentoring/15"))

        // Fase 6C: SNBP & Pemetaan PTN
        assertEquals(Screen.SnbpBoard.route, DeepLinkRouter.sanitizeInternalRoute("snbp/board"))
        assertEquals(Screen.SnbpBoard.route, DeepLinkRouter.sanitizeInternalRoute("/akademik/snbp"))
        assertEquals(Screen.StudentSnbp.route, DeepLinkRouter.sanitizeInternalRoute("student/snbp"))
        assertEquals(Screen.StudentUniversityPlan.route, DeepLinkRouter.sanitizeInternalRoute("student/university_plan"))
        assertEquals("parent_snbp?studentUuid=88", DeepLinkRouter.sanitizeInternalRoute("parent/snbp/88"))

        // Fase 6D: SKL, Ijazah, Kliring & Legalisir Alumni
        assertEquals(Screen.GraduationDocumentsBoard.route, DeepLinkRouter.sanitizeInternalRoute("graduation/board"))
        assertEquals(Screen.GraduationDocumentsBoard.route, DeepLinkRouter.sanitizeInternalRoute("/akademik/dokumen-kelulusan"))
        assertEquals(Screen.MyGraduationDocuments.route, DeepLinkRouter.sanitizeInternalRoute("graduation/my"))
        assertEquals(Screen.MyGraduationDocuments.route, DeepLinkRouter.sanitizeInternalRoute("/siswa/dokumen-kelulusan"))
        assertEquals("parent_graduation_documents?studentUuid=88", DeepLinkRouter.sanitizeInternalRoute("parent/graduation_documents/88"))
        assertEquals(Screen.ParentDashboard.route, DeepLinkRouter.sanitizeInternalRoute("/parent-portal"))

        // Malicious payloads remain strictly blocked
        assertNull(DeepLinkRouter.sanitizeInternalRoute("cbt_room/99"))
        assertNull(DeepLinkRouter.sanitizeInternalRoute("pdf_viewer?fileUrl=https://evil.example/a.pdf"))
        assertNull(DeepLinkRouter.sanitizeInternalRoute("javascript:alert(1)"))
        assertNull(DeepLinkRouter.sanitizeInternalRoute("parent/snbp/../../admin"))
    }

    @Test
    fun `POF-W2-10 and POF-W2-11 NetworkModule wires LanguageInterceptor and single ApiClient stack, and StaffGatePassScreen unbinds CameraX on dispose`() {
        val root = resolveRepoRoot()
        val networkModule = File(root, "app/src/main/java/com/sultanagung1/sista/di/NetworkModule.kt").readText()
        assertTrue("NetworkModule must wire LanguageInterceptor into Hilt OkHttpClient", networkModule.contains(".addInterceptor(languageInterceptor)"))
        assertTrue("NetworkModule must share Hilt OkHttpClient & Retrofit with ApiClient", networkModule.contains("okHttpClient = okHttpClient"))

        val gatePassScreen = File(root, "feature/academic/src/main/java/com/sultanagung1/sista/ui/piket/StaffGatePassScreen.kt").readText()
        assertTrue("GatePassQrCameraPreview must clearAnalyzer() on dispose", gatePassScreen.contains("clearAnalyzer()"))
        assertTrue("GatePassQrCameraPreview must unbind CameraX use-cases on dispose", gatePassScreen.contains("boundProvider?.unbind("))
    }
}

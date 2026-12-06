package com.sultanagung1.sista.security

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.sultanagung1.sista.core.deeplink.DeepLinkRouter
import com.sultanagung1.sista.core.network.AuthInterceptor
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.core.storage.TokenCipher
import com.sultanagung1.sista.data.api.ERaporApiService
import com.sultanagung1.sista.data.api.SpmbMobileApiService
import com.sultanagung1.sista.data.model.SpmbDocumentAttachment
import com.sultanagung1.sista.data.model.SpmbRegisterRequest
import com.sultanagung1.sista.data.repository.SpmbRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File

/**
 * Comprehensive security regression test suite covering Android PoF remediation items:
 * - POF-08: Cross-origin Bearer token exfiltration prevention on @Url / external requests
 * - POF-09 / POF-06: Session logout PII wipe & SPMB X-SPMB-Upload-Token propagation
 * - POF-10: FCM untrusted deep_link_route allowlist sanitization & offline sandboxed KaTeX WebView
 * - POF-11: Production network_security_config (HTTPS-only), backup/data-extraction exclusions, & release signing guard
 */
class PofAndroidSecurityHardeningTest {

    private class MemoryPrefsDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            val next = transform(state.value)
            state.value = next
            return next
        }
    }

    private val testCipher = object : TokenCipher {
        override fun encrypt(plainToken: String): String = "enc:$plainToken"
        override fun decrypt(encryptedToken: String): String? =
            encryptedToken.removePrefix("enc:").takeIf { encryptedToken.startsWith("enc:") }
    }

    private fun resolveRepoRoot(): File =
        listOf(File(".."), File(".")).first { File(it, "settings.gradle").exists() }.canonicalFile

    @Test
    fun `POF-08 AuthInterceptor attaches Bearer to trusted API origin and strips Bearer on untrusted @Url host`() = runBlocking {
        val trustedServer = MockWebServer()
        val untrustedCdnServer = MockWebServer()
        trustedServer.start()
        untrustedCdnServer.start()

        try {
            val sessionManager = SessionManager(MemoryPrefsDataStore(), testCipher)
            sessionManager.saveAuthSession(
                token = "super-secret-sanctum-token",
                role = "student",
                name = "Siswa Uji",
                email = "siswa@sista.sch.id",
                identifier = "0099887766",
                userId = "101",
                classroom = "XII MIPA 1"
            )

            // Trusted origin explicitly pinned to trustedServer's host:port
            val trustedBase = trustedServer.url("/api/v1/").toString()
            val interceptor = AuthInterceptor(
                sessionManager = sessionManager,
                trustedBaseUrlProvider = { "https://sista.sultanagung1.sch.id/api/v1/" },
                allowDebugCleartext = false,
            )

            // 1. Release mode rejects cleartext HTTP and external host token attachment
            assertFalse(
                "Release mode must never treat cleartext HTTP as trusted",
                interceptor.isTrustedApiOrigin(trustedServer.url("/api/v1/me"))
            )

            // 2. Pin trusted origin to trustedServer (debug cleartext allowed only for exact trusted host:port)
            val pinnedInterceptor = AuthInterceptor(
                sessionManager = sessionManager,
                trustedBaseUrlProvider = { trustedBase.replace("localhost", "127.0.0.1") },
                allowDebugCleartext = true,
            )

            val client = OkHttpClient.Builder()
                .addInterceptor(pinnedInterceptor)
                .build()

            trustedServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"success":true}"""))
            client.newCall(Request.Builder().url(trustedServer.url("/api/v1/me")).build()).execute().close()
            val trustedRecorded = trustedServer.takeRequest()
            assertEquals("Bearer super-secret-sanctum-token", trustedRecorded.getHeader("Authorization"))

            // 3. Verify external non-loopback CDN/S3 host is rejected even in debug mode, and untrusted @Url strips Bearer in release mode
            assertFalse(
                "External S3/CDN host must never be treated as trusted API origin even in debug mode",
                pinnedInterceptor.isTrustedApiOrigin(okhttp3.HttpUrl.Companion.run { "https://untrusted-bucket.s3.amazonaws.com/rapor.pdf".toHttpUrl() })
            )

            val strictReleaseInterceptor = AuthInterceptor(
                sessionManager = sessionManager,
                trustedBaseUrlProvider = { "https://sista.sultanagung1.sch.id/api/v1/" },
                allowDebugCleartext = false,
            )
            val strictClient = OkHttpClient.Builder()
                .addInterceptor(strictReleaseInterceptor)
                .build()

            val raporApi = Retrofit.Builder()
                .baseUrl("https://sista.sultanagung1.sch.id/api/v1/")
                .client(strictClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ERaporApiService::class.java)

            untrustedCdnServer.enqueue(MockResponse().setResponseCode(200).setBody("%PDF-1.4"))
            raporApi.downloadSignedPdf(untrustedCdnServer.url("/signed/rapor.pdf").toString())

            val externalRecorded = untrustedCdnServer.takeRequest()
            assertNull(
                "Authorization Bearer token MUST NOT be sent to untrusted @Url host",
                externalRecorded.getHeader("Authorization")
            )
        } finally {
            trustedServer.shutdown()
            untrustedCdnServer.shutdown()
        }
    }

    @Test
    fun `POF-09 SessionManager clearSession wipes classroom, favorites, and remembered identifier when biometric is off`() = runBlocking {
        val dataStore = MemoryPrefsDataStore()
        val sessionManager = SessionManager(dataStore, testCipher)

        sessionManager.saveAuthSession(
            token = "tok-123",
            role = "student",
            name = "Ahmad",
            email = "ahmad@sista.sch.id",
            identifier = "0011223344",
            userId = "77",
            classroom = "XI IPS 2"
        )
        sessionManager.toggleFavoriteModule("cbt")
        sessionManager.setBiometricEnabled(false)

        sessionManager.clearSession()

        assertNull(sessionManager.getAuthToken())
        assertNull(sessionManager.userClassroomFlow.first())
        assertTrue(sessionManager.favoriteModuleIdsFlow.first().isEmpty())
        assertNull(
            "Shared device without biometric enabled must wipe remembered NISN/NIP on logout",
            sessionManager.rememberedIdentifierFlow.first()
        )
        assertNull(sessionManager.rememberedUserIdFlow.first())
    }

    @Test
    fun `POF-06 SpmbRepository propagates upload_token as X-SPMB-Upload-Token header on document upload`() = runBlocking {
        val server = MockWebServer()
        server.start()
        try {
            val spmbApi = Retrofit.Builder()
                .baseUrl(server.url("/api/v1/"))
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(SpmbMobileApiService::class.java)

            val repo = SpmbRepository(spmbApi)

            server.enqueue(
                MockResponse()
                    .setResponseCode(201)
                    .setBody(
                        """
                        {
                          "success": true,
                          "data": {
                            "registration_number": "SPMB-2026-K9M4P2X8",
                            "upload_token": "tok_spmb_upload_9876543210abcdef12345678",
                            "full_name": "Calon Siswa",
                            "track": "Reguler",
                            "verification_status": "menunggu"
                          }
                        }
                        """.trimIndent()
                    )
            )

            repo.register(
                SpmbRegisterRequest(
                    fullName = "Calon Siswa",
                    nisn = "0099887711",
                    schoolOrigin = "SMP Islam",
                    phoneNumber = "08123456789"
                )
            ).toList()
            server.takeRequest() // consume register request

            server.enqueue(MockResponse().setResponseCode(201).setBody("""{"success":true}"""))
            repo.uploadDocument(
                registrationNo = "SPMB-2026-K9M4P2X8",
                documentType = "kk",
                attachment = SpmbDocumentAttachment(
                    fileName = "kk.pdf",
                    mimeType = "application/pdf",
                    bytes = "%PDF-1.4".toByteArray()
                )
            ).toList()

            val uploadReq = server.takeRequest()
            assertEquals(
                "tok_spmb_upload_9876543210abcdef12345678",
                uploadReq.getHeader("X-SPMB-Upload-Token")
            )
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `POF-10 DeepLinkRouter sanitizeInternalRoute allows safe destinations and blocks cbt_room, pdf_viewer URLs, and javascript`() {
        assertEquals("announcement_feed", DeepLinkRouter.sanitizeInternalRoute("announcement_feed"))
        assertEquals("cbt_token/42", DeepLinkRouter.sanitizeInternalRoute("cbt_token/42"))
        assertEquals("student_session_qr_scan", DeepLinkRouter.sanitizeInternalRoute("sulaone://attendance"))

        // Must block direct entry to cbt_room without token validation
        assertNull(DeepLinkRouter.sanitizeInternalRoute("cbt_room/42?studentId=1&maxViolations=3&remainingSeconds=3600"))
        // Must block arbitrary external PDF URL injection via FCM push
        assertNull(DeepLinkRouter.sanitizeInternalRoute("pdf_viewer?fileUrl=https%3A%2F%2Fevil.example%2Fphish.pdf&title=Rapor&sizeBytes=100"))
        assertNull(DeepLinkRouter.sanitizeInternalRoute("javascript:alert(1)"))
        assertNull(DeepLinkRouter.sanitizeInternalRoute("https://evil.example.com/app/cbt"))
        assertNull(DeepLinkRouter.sanitizeInternalRoute("../admin_dashboard"))
    }

    @Test
    fun `POF-10 and POF-11 release network config, backup rules, release signing, and offline KaTeX WebView are hardened`() {
        val repoRoot = resolveRepoRoot()

        val mainNetConfig = File(repoRoot, "app/src/main/res/xml/network_security_config.xml").readText()
        assertFalse(
            "Release network_security_config.xml must NOT permit cleartext HTTP",
            mainNetConfig.contains("""cleartextTrafficPermitted="true"""")
        )
        assertFalse(
            "Release network_security_config.xml must NOT contain debug-overrides",
            mainNetConfig.contains("<debug-overrides")
        )

        val extractionRules = File(repoRoot, "app/src/main/res/xml/data_extraction_rules.xml").readText()
        assertTrue(extractionRules.contains("""<exclude domain="database""""))
        assertTrue(extractionRules.contains("""<exclude domain="file" path="datastore""""))

        val appGradle = File(repoRoot, "app/build.gradle").readText()
        assertFalse(
            "Release buildType must NOT fall back to signingConfigs.debug",
            appGradle.contains(": signingConfigs.debug")
        )

        val latexView = File(
            repoRoot,
            "core/designsystem/src/main/java/com/sultanagung1/sista/ui/cbt/components/CbtLatexMathView.kt"
        ).readText()
        assertFalse("CbtLatexMathView must not load unpinned external CDN scripts", latexView.contains("cdn.jsdelivr.net"))
        assertTrue("CbtLatexMathView must enforce Content-Security-Policy", latexView.contains("Content-Security-Policy"))
        assertNotNull(
            "Bundled offline KaTeX JS must exist in assets",
            File(repoRoot, "core/designsystem/src/main/assets/katex/katex.min.js").takeIf { it.isFile }
        )
    }
}

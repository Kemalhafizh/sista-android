package com.sultanagung1.sista.security

import com.sultanagung1.sista.core.security.CbtEncryptedVault
import com.sultanagung1.sista.core.security.CbtPayloadVerifier
import com.sultanagung1.sista.core.security.SecurityBlockState
import com.sultanagung1.sista.ui.auth.LoginUiState
import com.sultanagung1.sista.ui.auth.LoginViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Security UI & cryptographic wiring regression tests for Android PoF follow-up:
 * - CbtEncryptedVault fail-closed Encrypt-then-MAC verification via CbtPayloadVerifier.verifyHmacBase64
 * - LoginViewModel / LoginScreen 2FA TOTP challenge wiring
 * - AppNavigation observation of SecurityBlockState.activeBlock
 */
class PofAndroidSecurityUiWiringTest {

    private fun resolveRepoRoot(): File =
        listOf(File(".."), File(".")).first { File(it, "settings.gradle").exists() }.canonicalFile

    private fun encryptWithHmac(plainJson: String, keyBytes: ByteArray): Triple<String, String, String> {
        val ivBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(ivBytes))
        val cipherBytes = cipher.doFinal(plainJson.toByteArray(StandardCharsets.UTF_8))
        val hmacBytes = CbtPayloadVerifier.computeHmacBytes(ivBytes, cipherBytes, keyBytes)
        val encoder = Base64.getEncoder()
        return Triple(
            encoder.encodeToString(cipherBytes),
            encoder.encodeToString(ivBytes),
            encoder.encodeToString(hmacBytes),
        )
    }

    @Test
    fun `CbtEncryptedVault verifies HMAC before decrypting and purges tampered or unsigned vaults`() {
        val tempDir = Files.createTempDirectory("cbt_vault_hmac_test").toFile()
        try {
            val vault = CbtEncryptedVault(tempDir)
            val keyBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
            val keyBase64 = Base64.getEncoder().encodeToString(keyBytes)
            val plainJson = """{"exam_id":42,"questions":[{"id":1,"question_text":"Berapakah 2 + 2?"}]}"""
            val (encData, iv, hmac) = encryptWithHmac(plainJson, keyBytes)

            // 1. Blank HMAC is rejected fail-closed and never saved
            assertFalse(vault.saveEncryptedPayload(42L, encData, iv, ""))
            assertFalse(vault.hasEncryptedPayload(42L))

            // 2. Valid Encrypt-then-MAC payload persists and decrypts cleanly
            assertTrue(vault.saveEncryptedPayload(42L, encData, iv, hmac))
            assertTrue(vault.hasEncryptedPayload(42L))
            assertEquals(plainJson, vault.decryptExamPayload(42L, keyBase64))
            assertEquals(plainJson, vault.decryptDirect(encData, iv, keyBase64, hmac))

            // 3. Tampering ciphertext fails HMAC verification and purges vault file
            val cipherBytes = Base64.getMimeDecoder().decode(encData)
            cipherBytes[0] = (cipherBytes[0].toInt() xor 0xFF).toByte()
            val tamperedEnc = Base64.getEncoder().encodeToString(cipherBytes)
            assertNull(vault.decryptDirect(tamperedEnc, iv, keyBase64, hmac))

            assertTrue(vault.saveEncryptedPayload(42L, tamperedEnc, iv, hmac))
            assertNull(vault.decryptExamPayload(42L, keyBase64))
            assertFalse(
                "Tampered vault file must be purged immediately on HMAC failure",
                vault.hasEncryptedPayload(42L),
            )

            // 4. Legacy 2-part unsigned vault file fails closed and is purged
            val legacyFile = File(tempDir, "cbt_vault_99.enc")
            legacyFile.writeText("$iv::$encData", StandardCharsets.UTF_8)
            assertTrue(vault.hasEncryptedPayload(99L))
            assertNull(vault.decryptExamPayload(99L, keyBase64))
            assertFalse(
                "Legacy unsigned CBT vault file must be purged fail-closed",
                vault.hasEncryptedPayload(99L),
            )
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `CbtViewModel persists hmac from encrypted payload before unlocking vault`() {
        val root = resolveRepoRoot()
        val vmSource = File(root, "feature/cbt/src/main/java/com/sultanagung1/sista/ui/cbt/CbtViewModel.kt").readText()
        val vaultSource = File(root, "feature/cbt/src/main/java/com/sultanagung1/sista/core/security/CbtEncryptedVault.kt").readText()

        assertTrue("CbtViewModel must read hmac from encrypted-payload response", vmSource.contains("""map["hmac"]"""))
        assertTrue("CbtViewModel must pass hmac to CbtEncryptedVault.saveEncryptedPayload", vmSource.contains("vault.saveEncryptedPayload(examId, encData, iv, hmac)"))
        assertTrue("CbtEncryptedVault must verify payload via CbtPayloadVerifier.verifyHmacBase64", vaultSource.contains("CbtPayloadVerifier.verifyHmacBase64"))
    }

    @Test
    fun `LoginViewModel and LoginScreen wire 2FA TOTP challenge codes and state cleanly`() {
        val defaultState = LoginUiState()
        assertFalse(defaultState.requiresTwoFactor)
        assertEquals("TWO_FACTOR_REQUIRED", LoginViewModel.ERROR_TWO_FACTOR_REQUIRED)
        assertEquals("INVALID_TWO_FACTOR_CODE", LoginViewModel.ERROR_INVALID_TWO_FACTOR_CODE)

        val root = resolveRepoRoot()
        val screenSource = File(root, "feature/auth/src/main/java/com/sultanagung1/sista/ui/auth/LoginScreen.kt").readText()
        assertTrue(screenSource.contains("login_totp_input"))
        assertTrue(screenSource.contains("login_two_factor_banner"))
        assertTrue(screenSource.contains("viewModel.cancelTwoFactor()"))
    }

    @Test
    fun `AppNavigation observes SecurityBlockState activeBlock for SYSTEM_LOCKDOWN and IP_BLOCKED`() {
        SecurityBlockState.clear()
        assertNull(SecurityBlockState.activeBlock.value)

        SecurityBlockState.report("SYSTEM_LOCKDOWN", "Pemeliharaan darurat aktif.")
        val lockdown = SecurityBlockState.activeBlock.value
        assertNotNull(lockdown)
        assertEquals("SYSTEM_LOCKDOWN", lockdown?.code)
        assertEquals("Pemeliharaan darurat aktif.", lockdown?.message)

        SecurityBlockState.report("IP_BLOCKED", null)
        val ipBlocked = SecurityBlockState.activeBlock.value
        assertEquals("IP_BLOCKED", ipBlocked?.code)
        assertNull(ipBlocked?.message)

        SecurityBlockState.clear()
        assertNull(SecurityBlockState.activeBlock.value)

        val root = resolveRepoRoot()
        val navSource = File(root, "app/src/main/java/com/sultanagung1/sista/ui/navigation/AppNavigation.kt").readText()
        val dialogSource = File(root, "app/src/main/java/com/sultanagung1/sista/ui/navigation/SecurityBlockDialog.kt").readText()
        assertTrue(navSource.contains("SecurityBlockState.activeBlock.collectAsState()"))
        assertTrue(navSource.contains("SecurityBlockDialog("))
        assertTrue(dialogSource.contains("SYSTEM_LOCKDOWN"))
        assertTrue(dialogSource.contains("IP_BLOCKED"))
    }

    @Test
    fun `AppNavigation passes sessionManager to SyncManager in parity with StorageModule`() {
        val root = resolveRepoRoot()
        val navSource = File(root, "app/src/main/java/com/sultanagung1/sista/ui/navigation/AppNavigation.kt").readText()
        assertTrue(
            "AppNavigation must pass sessionManager to SyncManager so student-only delta endpoints stay role-gated",
            navSource.contains("SyncManager(context, effectiveApiClient, localStore, actionQueue, connectivityObserver, sessionManager)"),
        )
    }

    @Test
    fun `PdfDocumentUrlPolicy restricts remote schemes, blocks untrusted redirects, and scopes local files to app directories`() {
        val policy = com.sultanagung1.sista.ui.document.PdfDocumentUrlPolicy

        // 1. Remote URL scheme & host checks
        assertNotNull(policy.validateRemoteUrl("https://sista.sultanagung1.sch.id/storage/rapor.pdf", allowDebugLoopback = false))
        assertNull(policy.validateRemoteUrl("http://sista.sultanagung1.sch.id/storage/rapor.pdf", allowDebugLoopback = false))
        assertNull(policy.validateRemoteUrl("http://sista.sultanagung1.sch.id/storage/rapor.pdf", allowDebugLoopback = true))
        assertNull(policy.validateRemoteUrl("http://10.0.2.2:8000/storage/rapor.pdf", allowDebugLoopback = false))
        assertNotNull(policy.validateRemoteUrl("http://10.0.2.2:8000/storage/rapor.pdf", allowDebugLoopback = true))
        assertNotNull(policy.validateRemoteUrl("http://127.0.0.1:8000/storage/rapor.pdf", allowDebugLoopback = true))
        assertNull(policy.validateRemoteUrl("file:///etc/passwd", allowDebugLoopback = true))
        assertNull(policy.validateRemoteUrl("content://com.sultanagung1.sista/secret", allowDebugLoopback = true))
        assertNull(policy.validateRemoteUrl("jar:https://example.com/a.jar!/b.pdf", allowDebugLoopback = true))
        assertNull(policy.validateRemoteUrl("https://169.254.169.254/latest/meta-data", allowDebugLoopback = true))
        assertNull(policy.validateRemoteUrl("https://user:pass@sista.sultanagung1.sch.id/a.pdf", allowDebugLoopback = true))

        // 2. Local app-owned download allowlist & path traversal rejection
        val tempRoot = Files.createTempDirectory("pdf_policy_test").toFile()
        try {
            val downloadsDir = File(tempRoot, "downloads").apply { mkdirs() }
            val secretDir = File(tempRoot, "shared_prefs").apply { mkdirs() }
            val validPdf = File(downloadsDir, "rapor_2026.pdf").apply { writeText("%PDF-1.4") }
            val nonPdf = File(downloadsDir, "notes.txt").apply { writeText("secret") }
            val secretPdf = File(secretDir, "leak.pdf").apply { writeText("%PDF-1.4") }

            assertEquals(
                validPdf.canonicalFile,
                policy.validateLocalDownloadFile(validPdf.toURI().toString(), listOf(downloadsDir)),
            )
            assertNull(
                "Non-PDF file inside downloads dir must be rejected",
                policy.validateLocalDownloadFile(nonPdf.toURI().toString(), listOf(downloadsDir)),
            )
            assertNull(
                "File outside allowed app directories must be rejected",
                policy.validateLocalDownloadFile(secretPdf.toURI().toString(), listOf(downloadsDir)),
            )
            val traversalUri = "file://${downloadsDir.absolutePath}/../shared_prefs/leak.pdf"
            assertNull(
                "Path traversal escaping allowed directory must be rejected",
                policy.validateLocalDownloadFile(traversalUri, listOf(downloadsDir)),
            )

            // 3. Live MockWebServer check: allows debug loopback download, blocks redirect downgrade
            val server = okhttp3.mockwebserver.MockWebServer()
            server.start()
            try {
                val dest = File(tempRoot, "downloaded.pdf")
                val pdfBytes = "%PDF-1.4\n%%EOF".toByteArray(StandardCharsets.UTF_8)
                server.enqueue(okhttp3.mockwebserver.MockResponse().setResponseCode(200).setBody(String(pdfBytes)))
                val loopbackUrl = server.url("/rapor.pdf").toString().replace("localhost", "127.0.0.1")

                // Rejected when allowDebugLoopback = false (release)
                var blockedRelease = false
                try {
                    policy.downloadValidatedPdf(loopbackUrl, dest, allowDebugLoopback = false)
                } catch (_: SecurityException) {
                    blockedRelease = true
                }
                assertTrue("Cleartext loopback must fail closed on release builds", blockedRelease)

                // Allowed when allowDebugLoopback = true (debug)
                policy.downloadValidatedPdf(loopbackUrl, dest, allowDebugLoopback = true)
                assertTrue(dest.exists())
                assertEquals("%PDF-1.4\n%%EOF", dest.readText())

                // Redirect to untrusted cleartext external host must be blocked
                server.enqueue(
                    okhttp3.mockwebserver.MockResponse()
                        .setResponseCode(302)
                        .addHeader("Location", "http://evil.example/steal.pdf")
                )
                var blockedRedirect = false
                try {
                    policy.downloadValidatedPdf(loopbackUrl, dest, allowDebugLoopback = true)
                } catch (_: SecurityException) {
                    blockedRedirect = true
                }
                assertTrue("Redirect to non-HTTPS external host must be blocked", blockedRedirect)
            } finally {
                server.shutdown()
            }
        } finally {
            tempRoot.deleteRecursively()
        }

        // 4. Static guard: PdfViewerScreen must never call raw URL.openStream()
        val root = resolveRepoRoot()
        val viewerSource = File(root, "feature/academic/src/main/java/com/sultanagung1/sista/ui/document/PdfViewerScreen.kt").readText()
        assertFalse("PdfViewerScreen must not call raw URL.openStream()", viewerSource.contains(".openStream("))
        assertTrue("PdfViewerScreen must use PdfDocumentUrlPolicy", viewerSource.contains("PdfDocumentUrlPolicy"))
    }
}

package com.sultanagung1.sista.core.security

import android.content.Context
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class CbtEncryptedVault(private val vaultDir: File) {

    constructor(context: Context) : this(context.filesDir)

    /**
     * Store Encrypt-then-MAC authenticated payload locally for offline resilience.
     * Refuses to persist unsigned payloads (fail-closed) and clears stale files.
     */
    fun saveEncryptedPayload(
        examId: Long,
        encryptedDataBase64: String,
        ivBase64: String,
        hmacBase64: String,
    ): Boolean {
        if (encryptedDataBase64.isBlank() || ivBase64.isBlank() || hmacBase64.isBlank()) {
            clearVault(examId)
            return false
        }
        val file = vaultFile(examId)
        val content = "$ivBase64::$encryptedDataBase64::$hmacBase64"
        file.writeText(content, StandardCharsets.UTF_8)
        return true
    }

    /**
     * Check if an authenticated encrypted payload exists in local storage.
     */
    fun hasEncryptedPayload(examId: Long): Boolean {
        val file = vaultFile(examId)
        return file.exists() && file.length() > 0
    }

    /**
     * Verify HMAC-SHA256(iv || ciphertext, key) in constant time BEFORE AES-CBC decryption.
     * Legacy unsigned payloads (without HMAC) or tampered blobs fail closed and are purged.
     */
    fun decryptExamPayload(examId: Long, keyBase64: String): String? {
        val file = vaultFile(examId)
        if (!file.exists()) return null

        val raw = runCatching { file.readText(StandardCharsets.UTF_8) }.getOrNull() ?: return null
        val parts = raw.split("::")
        if (parts.size != 3) {
            clearVault(examId)
            return null
        }

        val ivBase64 = parts[0]
        val encryptedDataBase64 = parts[1]
        val hmacBase64 = parts[2]
        val decrypted = decryptDirect(
            encryptedDataBase64 = encryptedDataBase64,
            ivBase64 = ivBase64,
            keyBase64 = keyBase64,
            hmacBase64 = hmacBase64,
        )
        if (decrypted == null) {
            clearVault(examId)
        }
        return decrypted
    }

    /**
     * Verify HMAC-SHA256 before decrypting an in-memory encrypted payload (Encrypt-then-MAC).
     * Returns null without running Cipher.doFinal() whenever HMAC verification fails.
     */
    fun decryptDirect(
        encryptedDataBase64: String,
        ivBase64: String,
        keyBase64: String,
        hmacBase64: String?,
    ): String? {
        if (!CbtPayloadVerifier.verifyHmacBase64(ivBase64, encryptedDataBase64, keyBase64, hmacBase64)) {
            return null
        }
        return runCatching {
            val decoder = Base64.getMimeDecoder()
            val ivBytes = decoder.decode(ivBase64)
            val cipherBytes = decoder.decode(encryptedDataBase64)
            val keyBytes = decoder.decode(keyBase64)

            val secretKey = SecretKeySpec(keyBytes, "AES")
            val ivSpec = IvParameterSpec(ivBytes)

            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec)

            val decryptedBytes = cipher.doFinal(cipherBytes)
            String(decryptedBytes, StandardCharsets.UTF_8)
        }.getOrNull()
    }

    /**
     * Delete cached encrypted vault files after exam is completed or integrity fails.
     */
    fun clearVault(examId: Long) {
        try {
            val file = vaultFile(examId)
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {}
    }

    private fun vaultFile(examId: Long): File = File(vaultDir, "cbt_vault_$examId.enc")
}

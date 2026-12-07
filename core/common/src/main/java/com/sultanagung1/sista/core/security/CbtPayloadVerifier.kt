package com.sultanagung1.sista.core.security

import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Constant-time Encrypt-then-MAC verifier matching backend CbtEnterpriseService:
 * HMAC-SHA256(iv || ciphertext, key).
 *
 * Designed without Android framework dependencies so both Android runtime (API 26+)
 * and host JVM unit tests execute the exact same cryptographic verification path.
 */
object CbtPayloadVerifier {

    private const val HMAC_ALGORITHM = "HmacSHA256"

    fun computeHmacBytes(ivBytes: ByteArray, cipherBytes: ByteArray, keyBytes: ByteArray): ByteArray {
        val mac = Mac.getInstance(HMAC_ALGORITHM)
        mac.init(SecretKeySpec(keyBytes, HMAC_ALGORITHM))
        mac.update(ivBytes)
        mac.update(cipherBytes)
        return mac.doFinal()
    }

    fun verifyHmacBytes(
        ivBytes: ByteArray,
        cipherBytes: ByteArray,
        keyBytes: ByteArray,
        expectedHmacBytes: ByteArray,
    ): Boolean {
        if (ivBytes.isEmpty() || cipherBytes.isEmpty() || keyBytes.isEmpty() || expectedHmacBytes.isEmpty()) {
            return false
        }
        val computed = computeHmacBytes(ivBytes, cipherBytes, keyBytes)
        return MessageDigest.isEqual(computed, expectedHmacBytes)
    }

    fun verifyHmacBase64(
        ivBase64: String,
        encryptedDataBase64: String,
        keyBase64: String,
        expectedHmacBase64: String?,
    ): Boolean {
        if (expectedHmacBase64.isNullOrBlank()) return false
        return runCatching {
            val decoder = Base64.getMimeDecoder()
            val ivBytes = decoder.decode(ivBase64)
            val cipherBytes = decoder.decode(encryptedDataBase64)
            val keyBytes = decoder.decode(keyBase64)
            val expectedBytes = decoder.decode(expectedHmacBase64)
            verifyHmacBytes(ivBytes, cipherBytes, keyBytes, expectedBytes)
        }.getOrDefault(false)
    }
}

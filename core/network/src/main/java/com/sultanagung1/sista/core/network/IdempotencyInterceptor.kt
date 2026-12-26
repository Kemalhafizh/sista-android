package com.sultanagung1.sista.core.network

import okhttp3.Interceptor
import okhttp3.Response
import java.util.UUID

/**
 * Automatic Idempotency Key Injection.
 *
 * Ensures all mutating HTTP requests (POST, PUT, PATCH, DELETE) carry an
 * "Idempotency-Key" header (UUIDv4). If an explicit header is already attached
 * on the request (e.g. deterministic replay keys from [com.sultanagung1.sista.core.sync.OfflineActionQueue]),
 * it is preserved verbatim across OkHttp dispatcher threads without ThreadLocal races.
 */
class IdempotencyInterceptor : Interceptor {

    companion object {
        const val HEADER_IDEMPOTENCY_KEY = "Idempotency-Key"
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val method = request.method.uppercase()

        // Only inject for state-mutating requests
        if (method in listOf("POST", "PUT", "PATCH", "DELETE")) {
            val existingHeader = request.header(HEADER_IDEMPOTENCY_KEY)?.trim()
            val effectiveKey = if (!existingHeader.isNullOrEmpty()) {
                existingHeader
            } else {
                UUID.randomUUID().toString()
            }

            val newRequest = request.newBuilder()
                .header(HEADER_IDEMPOTENCY_KEY, effectiveKey)
                .build()
            return chain.proceed(newRequest)
        }

        return chain.proceed(request)
    }
}

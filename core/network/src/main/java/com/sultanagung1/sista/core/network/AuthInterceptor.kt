package com.sultanagung1.sista.core.network

import com.google.gson.JsonParser
import com.sultanagung1.sista.core.security.SecurityBlockState
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.core.util.Constants
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val sessionManager: SessionManager,
    private val trustedBaseUrlProvider: () -> String = { Constants.BASE_URL },
    private val allowDebugCleartext: Boolean = BuildConfig.DEBUG,
    private val onSecurityEvent: ((code: String, message: String?) -> Unit)? = null,
    private val onAccountDeactivated: (() -> Unit)? = null,
) : Interceptor {

    private fun isDebugLocalHost(host: String): Boolean {
        val h = host.lowercase()
        if (h == "127.0.0.1" || h == "localhost" || h == "10.0.2.2" || h == "::1") {
            return true
        }
        val localHost = runCatching { java.net.InetAddress.getLocalHost() }.getOrNull()
        if (localHost != null) {
            if (h == localHost.hostName.lowercase() || h == localHost.canonicalHostName.lowercase()) {
                return true
            }
        }
        if (!h.contains('.')) {
            return runCatching {
                java.net.InetAddress.getByName(h).let { it.isLoopbackAddress || it.isSiteLocalAddress }
            }.getOrDefault(false)
        }
        return false
    }

    fun isTrustedApiOrigin(targetUrl: HttpUrl): Boolean {
        val trustedBase = runCatching { trustedBaseUrlProvider().toHttpUrl() }
            .getOrElse { runCatching { Constants.DEFAULT_BASE_URL.toHttpUrl() }.getOrNull() }
            ?: return false

        if (!allowDebugCleartext) {
            return targetUrl.scheme.equals("https", ignoreCase = true) &&
                targetUrl.host.equals(trustedBase.host, ignoreCase = true) &&
                targetUrl.port == trustedBase.port
        }
        val exactDebugMatch = targetUrl.host.equals(trustedBase.host, ignoreCase = true) &&
            targetUrl.port == trustedBase.port &&
            (targetUrl.scheme.equals(trustedBase.scheme, ignoreCase = true) || targetUrl.scheme.equals("https", ignoreCase = true))
        val debugLoopbackMatch = isDebugLocalHost(targetUrl.host) &&
            (targetUrl.scheme.equals("http", ignoreCase = true) || targetUrl.scheme.equals("https", ignoreCase = true))
        return exactDebugMatch || debugLoopbackMatch
    }

    private fun extractJsonField(rawBody: String, field: String): String? {
        if (rawBody.isBlank()) return null
        return runCatching {
            val obj = JsonParser.parseString(rawBody).asJsonObject
            obj.get(field)?.takeIf { it.isJsonPrimitive }?.asString?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val originalUrl = originalRequest.url.toString()

        // Normalize accidental double /api/v1/api/v1/ pathing
        val normalizedUrl = if (originalUrl.contains("/api/v1/api/v1/")) {
            originalUrl.replace("/api/v1/api/v1/", "/api/v1/").toHttpUrl()
        } else {
            originalRequest.url
        }

        val requestBuilder = originalRequest.newBuilder().url(normalizedUrl)
        val trustedOrigin = isTrustedApiOrigin(normalizedUrl)

        if (trustedOrigin) {
            if (originalRequest.header("Accept").isNullOrBlank()) {
                requestBuilder.header("Accept", "application/json")
            }
            requestBuilder.header("X-App-Client", "Hanyakra-Android-Native")
            requestBuilder.header("X-SISTA-Platform", "android")

            val token = runBlocking {
                sessionManager.authTokenFlow.firstOrNull()
            }

            if (!token.isNullOrBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            }
        } else {
            // Never leak Sanctum Bearer tokens to external presigned/CDN/@Url hosts (POF-08)
            requestBuilder.removeHeader("Authorization")
        }

        val response = chain.proceed(requestBuilder.build())
        if (trustedOrigin) {
            if (response.isSuccessful) {
                SecurityBlockState.clear()
            } else if (response.code == 403 && !normalizedUrl.encodedPath.endsWith("/login")) {
                val preview = runCatching { response.peekBody(4096).string() }.getOrNull().orEmpty()
                val errorCode = extractJsonField(preview, "code")
                val serverMessage = extractJsonField(preview, "message")
                when {
                    errorCode == "ACCOUNT_INACTIVE" || preview.contains("\"ACCOUNT_INACTIVE\"") -> {
                        runBlocking {
                            sessionManager.clearSession()
                        }
                        runCatching { onAccountDeactivated?.invoke() }
                    }
                    errorCode == "PASSWORD_CHANGE_REQUIRED" || preview.contains("\"PASSWORD_CHANGE_REQUIRED\"") -> {
                        runBlocking {
                            sessionManager.setMustChangePassword(true)
                        }
                        onSecurityEvent?.invoke("PASSWORD_CHANGE_REQUIRED", serverMessage)
                    }
                    errorCode == "IP_BLOCKED" || preview.contains("\"IP_BLOCKED\"") -> {
                        SecurityBlockState.report("IP_BLOCKED", serverMessage)
                        onSecurityEvent?.invoke("IP_BLOCKED", serverMessage)
                    }
                }
            } else if (response.code == 503) {
                val preview = runCatching { response.peekBody(4096).string() }.getOrNull().orEmpty()
                val errorCode = extractJsonField(preview, "code")
                if (errorCode == "SYSTEM_LOCKDOWN" || preview.contains("\"SYSTEM_LOCKDOWN\"")) {
                    val serverMessage = extractJsonField(preview, "message")
                    SecurityBlockState.report("SYSTEM_LOCKDOWN", serverMessage)
                    onSecurityEvent?.invoke("SYSTEM_LOCKDOWN", serverMessage)
                }
            }
        }
        return response
    }
}


package com.sultanagung1.sista.core.network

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
            requestBuilder.addHeader("Accept", "application/json")
            requestBuilder.addHeader("X-App-Client", "Hanyakra-Android-Native")
            requestBuilder.addHeader("X-SISTA-Platform", "android")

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
        if (trustedOrigin && response.code == 403 && !normalizedUrl.encodedPath.endsWith("/login")) {
            val preview = runCatching { response.peekBody(4096).string() }.getOrNull().orEmpty()
            if (preview.contains("\"ACCOUNT_INACTIVE\"")) {
                runBlocking {
                    sessionManager.clearSession()
                }
            }
        }
        return response
    }
}


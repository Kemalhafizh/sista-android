package com.sultanagung1.sista.core.util

import com.sultanagung1.sista.core.network.BuildConfig
import com.sultanagung1.sista.core.security.EmulatorDetector

object Constants {
    private const val PRODUCTION_BASE_URL = "https://sista.sultanagung1.sch.id/api/v1/"
    private const val PRODUCTION_REVERB_HOST = "sista.sultanagung1.sch.id"
    private const val PRODUCTION_REVERB_PORT = 443

    // Backend API Base URL: honors SISTA_API_BASE_URL override first, defaults to HTTPS in release,
    // and keeps 10.0.2.2 / 127.0.0.1 local endpoints for debug builds.
    val BASE_URL: String
        get() {
            val configured = BuildConfig.SISTA_API_BASE_URL.trim()
            if (configured.isNotEmpty()) {
                return if (configured.endsWith("/")) configured else "$configured/"
            }
            if (!BuildConfig.DEBUG) {
                return PRODUCTION_BASE_URL
            }
            return if (EmulatorDetector.isEmulator()) {
                "http://10.0.2.2:8000/api/v1/"
            } else {
                DEFAULT_BASE_URL
            }
        }

    const val DEFAULT_BASE_URL = "http://127.0.0.1:8000/api/v1/"

    /** Server root without the /api/v1/ suffix - needed to resolve Storage::url()-style relative file paths (e.g. "uploads/rapor/x.pdf"). */
    val SERVER_ROOT_URL: String get() = BASE_URL.removeSuffix("api/v1/")

    /** Backend file fields are sometimes a full URL and sometimes a Laravel storage-relative path - normalize both to a fetchable URL. */
    fun resolveStorageUrl(path: String): String {
        return if (path.startsWith("http://") || path.startsWith("https://")) {
            path
        } else {
            SERVER_ROOT_URL.trimEnd('/') + "/storage/" + path.trimStart('/')
        }
    }

    // WebSocket / Echo Config (production release should inject SISTA_REVERB_APP_KEY via Gradle/env)
    val REVERB_USE_TLS: Boolean
        get() = when (BuildConfig.SISTA_REVERB_USE_TLS.trim().lowercase()) {
            "true", "1", "yes" -> true
            "false", "0", "no" -> false
            else -> !BuildConfig.DEBUG || BASE_URL.startsWith("https://", ignoreCase = true)
        }

    val REVERB_SCHEME: String
        get() = if (REVERB_USE_TLS) "wss" else "ws"

    val REVERB_HOST: String
        get() {
            val configured = BuildConfig.SISTA_REVERB_HOST.trim()
            if (configured.isNotEmpty()) return configured
            if (!BuildConfig.DEBUG) return PRODUCTION_REVERB_HOST
            return if (EmulatorDetector.isEmulator()) "10.0.2.2" else "127.0.0.1"
        }

    val REVERB_PORT: Int
        get() = BuildConfig.SISTA_REVERB_PORT.trim().toIntOrNull()
            ?: if (REVERB_USE_TLS) PRODUCTION_REVERB_PORT else 8080

    // Must match REVERB_APP_KEY in the backend's .env (sistem-terpadu/config/reverb.php).
    val REVERB_APP_KEY: String
        get() = BuildConfig.SISTA_REVERB_APP_KEY.trim().ifEmpty { "local-key" }

    // Roles
    const val ROLE_STUDENT = "student"
    const val ROLE_TEACHER = "guru"
    const val ROLE_PARENT = "parent"
    const val ROLE_ADMIN = "admin"
    const val ROLE_FOUNDATION = "yayasan"
}


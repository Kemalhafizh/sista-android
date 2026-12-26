package com.sultanagung1.sista.ui.document

import com.sultanagung1.sista.core.util.Constants
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest

/**
 * Strict fail-closed URL, authentication, PDF header, and per-account cache policy for [PdfViewerScreen].
 *
 * - Remote downloads allow HTTPS only on trusted school/API origins (plus debug-only loopback HTTP),
 *   re-validating every redirect hop so a server cannot downgrade to cleartext HTTP or redirect to untrusted hosts.
 * - Attaches Sanctum `Authorization: Bearer` only to trusted API/school origins and verifies `%PDF-` magic bytes
 *   before committing any file to cache or passing it to `PdfRenderer`.
 * - Scopes preview cache filenames cryptographically by `(userId, fileUrl)` via SHA-256 so shared devices
 *   never serve Student A's cached `/my/skl-pdf` to Student B.
 */
object PdfDocumentUrlPolicy {

    const val MAX_REDIRECT_HOPS = 3
    const val MAX_PDF_BYTES = 25L * 1024L * 1024L
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 20_000
    private val PDF_MAGIC_BYTES = byteArrayOf(0x25, 0x50, 0x44, 0x46, 0x2D) // "%PDF-"

    private val DEBUG_LOOPBACK_HOSTS = setOf("10.0.2.2", "127.0.0.1", "localhost")
    private val BLOCKED_METADATA_HOSTS = setOf("169.254.169.254", "metadata.google.internal", "metadata")
    private val OFFICIAL_SCHOOL_DOMAINS = listOf(
        "sultanagung1.sch.id",
        "smaislamsultanagung1smg.sch.id",
    )

    fun isTrustedRemoteHost(
        rawHost: String,
        allowDebugLoopback: Boolean,
        trustedApiBaseUrl: String? = null,
    ): Boolean {
        val host = rawHost.trim().lowercase()
        if (host.isEmpty() || host.contains('@') || host in BLOCKED_METADATA_HOSTS) return false
        if (host in DEBUG_LOOPBACK_HOSTS) return allowDebugLoopback

        val effectiveBase = trustedApiBaseUrl ?: runCatching { Constants.BASE_URL }.getOrNull()
        val configuredApiHost = effectiveBase?.let { runCatching { URI(it.trim()).host?.lowercase() }.getOrNull() }
        if (!configuredApiHost.isNullOrBlank() && host == configuredApiHost) {
            return true
        }

        return OFFICIAL_SCHOOL_DOMAINS.any { domain ->
            host == domain || host.endsWith(".$domain")
        }
    }

    fun validateRemoteUrl(
        rawUrl: String,
        allowDebugLoopback: Boolean,
        trustedApiBaseUrl: String? = null,
    ): URL? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
        if (!uri.userInfo.isNullOrEmpty()) return null
        if (host in BLOCKED_METADATA_HOSTS) return null

        val isAllowedScheme = when (scheme) {
            "https" -> isTrustedRemoteHost(host, allowDebugLoopback, trustedApiBaseUrl)
            "http" -> allowDebugLoopback && host in DEBUG_LOOPBACK_HOSTS
            else -> false
        }
        if (!isAllowedScheme) return null

        return runCatching { uri.toURL() }.getOrNull()
    }

    fun validateLocalDownloadFile(rawUrl: String, allowedDirectories: List<File>): File? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!uri.scheme.equals("file", ignoreCase = true)) return null
        if (!uri.host.isNullOrEmpty() || uri.query != null || uri.fragment != null) return null

        val path = uri.path?.takeIf { it.isNotBlank() } ?: return null
        val candidate = runCatching { File(path).canonicalFile }.getOrNull() ?: return null
        if (!candidate.exists() || !candidate.isFile) return null
        if (!candidate.name.endsWith(".pdf", ignoreCase = true)) return null

        val inAllowedRoot = allowedDirectories.any { dir ->
            val canonicalDir = runCatching { dir.canonicalFile }.getOrNull() ?: return@any false
            val prefix = canonicalDir.path.trimEnd(File.separatorChar) + File.separatorChar
            candidate.path.startsWith(prefix)
        }
        return if (inAllowedRoot) candidate else null
    }

    /**
     * Build a per-account SHA-256 scoped cache file so identical endpoint URLs like
     * `/api/v1/graduation-documents/my/skl-pdf` never collide across user sessions.
     */
    fun buildScopedPreviewCacheFile(cacheDir: File, userScope: String?, rawUrl: String): File {
        val normalizedUser = userScope?.trim()?.takeIf { it.isNotEmpty() } ?: "anon"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$normalizedUser|${rawUrl.trim()}".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return File(cacheDir, "preview_$digest.pdf")
    }

    @Throws(IOException::class)
    fun assertValidPdfHeader(file: File) {
        if (!file.exists() || file.length() < PDF_MAGIC_BYTES.size) {
            throw IOException("Dokumen PDF kosong atau tidak valid.")
        }
        val header = ByteArray(PDF_MAGIC_BYTES.size)
        val readCount = file.inputStream().use { it.read(header) }
        if (readCount < PDF_MAGIC_BYTES.size || !header.contentEquals(PDF_MAGIC_BYTES)) {
            throw IOException("Respons server bukan dokumen PDF yang valid.")
        }
    }

    /**
     * Download a PDF from a validated remote URL into [destinationFile] while enforcing
     * scheme & trusted-host checks across every redirect hop, attaching Sanctum Bearer auth
     * when targeting trusted school/API endpoints, verifying `%PDF-` magic header, and capping size.
     */
    @Throws(IOException::class)
    fun downloadValidatedPdf(
        rawUrl: String,
        destinationFile: File,
        allowDebugLoopback: Boolean,
        maxRedirects: Int = MAX_REDIRECT_HOPS,
        maxBytes: Long = MAX_PDF_BYTES,
        authToken: String? = null,
        trustedApiBaseUrl: String? = null,
    ) {
        var currentUrl = validateRemoteUrl(rawUrl, allowDebugLoopback, trustedApiBaseUrl)
            ?: throw SecurityException("Blocked disallowed PDF URL scheme or host")

        val cleanToken = authToken?.trim()?.takeIf { it.isNotEmpty() }
        var hops = 0
        while (true) {
            val connection = (currentUrl.openConnection() as? HttpURLConnection)
                ?: throw SecurityException("Unsupported connection type for PDF download")
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = CONNECT_TIMEOUT_MS
                connection.readTimeout = READ_TIMEOUT_MS
                connection.requestMethod = "GET"
                connection.setRequestProperty("Accept", "application/pdf")
                connection.setRequestProperty("X-App-Client", "Hanyakra-Android-Native")
                connection.setRequestProperty("X-SISTA-Platform", "android")

                if (cleanToken != null && isTrustedRemoteHost(currentUrl.host, allowDebugLoopback, trustedApiBaseUrl)) {
                    connection.setRequestProperty("Authorization", "Bearer $cleanToken")
                }

                val code = connection.responseCode
                if (code in setOf(301, 302, 303, 307, 308)) {
                    if (hops >= maxRedirects) {
                        throw IOException("Too many redirects while fetching PDF")
                    }
                    val location = connection.getHeaderField("Location")
                        ?: throw IOException("Redirect response missing Location header")
                    val resolved = runCatching { currentUrl.toURI().resolve(location).toString() }.getOrNull()
                        ?: throw SecurityException("Invalid redirect target")
                    currentUrl = validateRemoteUrl(resolved, allowDebugLoopback, trustedApiBaseUrl)
                        ?: throw SecurityException("Blocked disallowed PDF redirect target")
                    hops++
                    continue
                }

                if (code !in 200..299) {
                    throw IOException("HTTP $code")
                }

                val contentLength = connection.contentLengthLong
                if (contentLength > maxBytes) {
                    throw IOException("PDF exceeds maximum allowed size")
                }

                val parentDir = destinationFile.parentFile
                if (parentDir != null && !parentDir.exists()) {
                    parentDir.mkdirs()
                }
                val tempFile = File(parentDir, "${destinationFile.name}.tmp")
                try {
                    connection.inputStream.use { input ->
                        tempFile.outputStream().use { output ->
                            val buffer = ByteArray(8192)
                            var total = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                total += read
                                if (total > maxBytes) {
                                    throw IOException("PDF exceeds maximum allowed size")
                                }
                                output.write(buffer, 0, read)
                            }
                        }
                    }
                    assertValidPdfHeader(tempFile)
                    if (destinationFile.exists()) {
                        destinationFile.delete()
                    }
                    if (!tempFile.renameTo(destinationFile)) {
                        tempFile.copyTo(destinationFile, overwrite = true)
                        tempFile.delete()
                    }
                } catch (e: Exception) {
                    tempFile.delete()
                    throw e
                }
                return
            } finally {
                connection.disconnect()
            }
        }
    }
}

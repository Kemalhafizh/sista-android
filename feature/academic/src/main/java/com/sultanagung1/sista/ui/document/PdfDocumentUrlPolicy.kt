package com.sultanagung1.sista.ui.document

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * Strict fail-closed URL and local-file validation for [PdfViewerScreen].
 *
 * Remote downloads allow HTTPS only (plus debug-only loopback HTTP matching
 * DownloadManager), manually re-validating every HTTP redirect hop so a
 * server cannot downgrade to cleartext HTTP or non-HTTP schemes.
 * Local file:// previews are restricted strictly to canonical `.pdf` files
 * inside app-owned download/cache directories to prevent local file disclosure.
 */
object PdfDocumentUrlPolicy {

    const val MAX_REDIRECT_HOPS = 3
    const val MAX_PDF_BYTES = 25L * 1024L * 1024L
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 20_000

    private val DEBUG_LOOPBACK_HOSTS = setOf("10.0.2.2", "127.0.0.1", "localhost")
    private val BLOCKED_METADATA_HOSTS = setOf("169.254.169.254", "metadata.google.internal", "metadata")

    fun validateRemoteUrl(rawUrl: String, allowDebugLoopback: Boolean): URL? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
        if (!uri.userInfo.isNullOrEmpty()) return null
        if (host in BLOCKED_METADATA_HOSTS) return null

        val isAllowedScheme = when (scheme) {
            "https" -> true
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
     * Download a PDF from a validated remote URL into [destinationFile] while enforcing
     * scheme checks across every redirect hop and capping response size to [maxBytes].
     */
    @Throws(IOException::class)
    fun downloadValidatedPdf(
        rawUrl: String,
        destinationFile: File,
        allowDebugLoopback: Boolean,
        maxRedirects: Int = MAX_REDIRECT_HOPS,
        maxBytes: Long = MAX_PDF_BYTES,
    ) {
        var currentUrl = validateRemoteUrl(rawUrl, allowDebugLoopback)
            ?: throw SecurityException("Blocked disallowed PDF URL scheme or host")

        var hops = 0
        while (true) {
            val connection = (currentUrl.openConnection() as? HttpURLConnection)
                ?: throw SecurityException("Unsupported connection type for PDF download")
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = CONNECT_TIMEOUT_MS
                connection.readTimeout = READ_TIMEOUT_MS
                connection.requestMethod = "GET"

                val code = connection.responseCode
                if (code in setOf(301, 302, 303, 307, 308)) {
                    if (hops >= maxRedirects) {
                        throw IOException("Too many redirects while fetching PDF")
                    }
                    val location = connection.getHeaderField("Location")
                        ?: throw IOException("Redirect response missing Location header")
                    val resolved = runCatching { currentUrl.toURI().resolve(location).toString() }.getOrNull()
                        ?: throw SecurityException("Invalid redirect target")
                    currentUrl = validateRemoteUrl(resolved, allowDebugLoopback)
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

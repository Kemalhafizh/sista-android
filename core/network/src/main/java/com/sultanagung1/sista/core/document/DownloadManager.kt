package com.sultanagung1.sista.core.document

import android.app.DownloadManager.ACTION_DOWNLOAD_COMPLETE
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.Cursor
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.core.util.Constants
import com.sultanagung1.sista.data.model.DownloadTaskItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.app.DownloadManager as SystemDownloadManager

/**
 * Hardened Document Download Manager.
 *
 * - Authenticated SISTA API documents (such as Fase 6D SKL PDFs, E-Rapor, and Invoices)
 *   are downloaded directly via the app's authenticated [OkHttpClient] into app-private
 *   storage (`getExternalFilesDir(DIRECTORY_DOWNLOADS)`), so Sanctum Bearer tokens are
 *    NEVER exposed to the OS `DownloadProvider` database and protected endpoints succeed 100%.
 * - Enforces HTTPS + trusted school/API host allowlisting and `%PDF-` magic header validation.
 * - Provides [clearLocalDownloads] so user-downloaded PII documents are purged upon logout.
 */
class DownloadManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient? = null,
    @Suppress("unused") private val sessionManager: SessionManager? = null,
) {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val systemDownloadManager =
        context.getSystemService(Context.DOWNLOAD_SERVICE) as? SystemDownloadManager

    private val _downloads = MutableStateFlow<List<DownloadTaskItem>>(emptyList())
    val downloads: StateFlow<List<DownloadTaskItem>> = _downloads.asStateFlow()

    private val activeSystemIds = mutableMapOf<Long, String>()

    private val completionReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            val systemId = intent.getLongExtra(SystemDownloadManager.EXTRA_DOWNLOAD_ID, -1L)
            if (systemId != -1L) refreshTask(systemId)
        }
    }

    init {
        val filter = IntentFilter(ACTION_DOWNLOAD_COMPLETE)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.registerReceiver(context, completionReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(completionReceiver, filter)
            }
        }
        scope.launch { refreshExistingAppDownloads() }
    }

    companion object {
        private val PDF_MAGIC = byteArrayOf(0x25, 0x50, 0x44, 0x46, 0x2D) // "%PDF-"
        private val DEBUG_LOOPBACK_HOSTS = setOf("10.0.2.2", "127.0.0.1", "localhost")
        private val BLOCKED_METADATA_HOSTS = setOf("169.254.169.254", "metadata.google.internal", "metadata")
        private val OFFICIAL_SCHOOL_DOMAINS = listOf(
            "sultanagung1.sch.id",
            "smaislamsultanagung1smg.sch.id",
        )

        fun isAllowedDownloadUrl(
            rawUrl: String,
            allowDebugLoopback: Boolean = com.sultanagung1.sista.core.network.BuildConfig.DEBUG,
            trustedApiBaseUrl: String? = null,
        ): Boolean {
            val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
            if (!uri.userInfo.isNullOrEmpty()) return false
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return false
            if (host in BLOCKED_METADATA_HOSTS) return false

            if (scheme == "http") {
                return allowDebugLoopback && host in DEBUG_LOOPBACK_HOSTS
            }
            if (scheme != "https") return false
            if (host in DEBUG_LOOPBACK_HOSTS) return allowDebugLoopback

            val effectiveBase = trustedApiBaseUrl ?: runCatching { Constants.BASE_URL }.getOrNull()
            val apiHost = effectiveBase?.let { runCatching { URI(it.trim()).host?.lowercase() }.getOrNull() }
            if (!apiHost.isNullOrBlank() && host == apiHost) return true

            return OFFICIAL_SCHOOL_DOMAINS.any { domain ->
                host == domain || host.endsWith(".$domain")
            }
        }
    }

    fun startDownload(title: String, fileType: String, sizeBytes: Long, url: String) {
        val trimmedUrl = url.trim()
        if (!isAllowedDownloadUrl(trimmedUrl)) {
            val blockedTask = DownloadTaskItem(
                id = "blocked_${System.currentTimeMillis()}",
                title = title,
                fileType = fileType,
                sizeBytes = sizeBytes,
                isFailed = true,
                downloadedAt = "Unduhan ditolak: wajib menggunakan domain resmi sekolah dengan HTTPS."
            )
            _downloads.value = listOf(blockedTask) + _downloads.value
            return
        }

        val baseSafeName = title.replace(Regex("[^A-Za-z0-9._-]"), "_").trim('_').ifBlank { "dokumen_hanyakra.pdf" }
        val safeFileName = if (fileType.equals("PDF", ignoreCase = true) && !baseSafeName.endsWith(".pdf", ignoreCase = true)) {
            "$baseSafeName.pdf"
        } else {
            baseSafeName
        }

        val client = okHttpClient
        if (client != null) {
            startAuthenticatedOkHttpDownload(
                client = client,
                title = title,
                fileType = fileType,
                expectedSizeBytes = sizeBytes,
                url = trimmedUrl,
                safeFileName = safeFileName,
            )
            return
        }

        val parsedUri = runCatching { android.net.Uri.parse(trimmedUrl) }.getOrNull() ?: return
        val dm = systemDownloadManager ?: return
        val request = SystemDownloadManager.Request(parsedUri)
            .setTitle(title)
            .setDescription("Hanyakra — SMA Islam Sultan Agung 1 Semarang")
            .setNotificationVisibility(SystemDownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, safeFileName)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        val systemId = try {
            dm.enqueue(request)
        } catch (e: Exception) {
            val failedTask = DownloadTaskItem(
                id = "failed_${System.currentTimeMillis()}",
                title = title,
                fileType = fileType,
                sizeBytes = sizeBytes,
                isFailed = true,
                downloadedAt = "Gagal memulai unduhan: ${e.localizedMessage}"
            )
            _downloads.value = listOf(failedTask) + _downloads.value
            return
        }

        activeSystemIds[systemId] = systemId.toString()
        _downloads.value = listOf(
            DownloadTaskItem(
                id = systemId.toString(),
                title = title,
                fileType = fileType,
                sizeBytes = sizeBytes,
                progress = 0f,
                isCompleted = false
            )
        ) + _downloads.value

        scope.launch { pollProgress(systemId) }
    }

    private fun startAuthenticatedOkHttpDownload(
        client: OkHttpClient,
        title: String,
        fileType: String,
        expectedSizeBytes: Long,
        url: String,
        safeFileName: String,
    ) {
        val taskId = "auth_${System.currentTimeMillis()}"
        val acceptMime = if (fileType.equals("PDF", ignoreCase = true) || safeFileName.endsWith(".pdf", ignoreCase = true)) {
            "application/pdf"
        } else {
            "*/*"
        }

        _downloads.value = listOf(
            DownloadTaskItem(
                id = taskId,
                title = title,
                fileType = fileType,
                sizeBytes = expectedSizeBytes,
                progress = 0f,
                isCompleted = false,
            )
        ) + _downloads.value

        scope.launch {
            val downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.filesDir, "downloads").apply { mkdirs() }
            if (!downloadsDir.exists()) downloadsDir.mkdirs()

            val destFile = File(downloadsDir, safeFileName)
            val tempFile = File(downloadsDir, "$safeFileName.$taskId.tmp")

            try {
                val req = Request.Builder()
                    .url(url)
                    .header("Accept", acceptMime)
                    .get()
                    .build()

                client.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IOException("Respons berkas kosong")
                    val totalLen = body.contentLength().takeIf { it > 0 } ?: expectedSizeBytes

                    body.byteStream().use { input ->
                        tempFile.outputStream().use { output ->
                            val buffer = ByteArray(8192)
                            var downloaded = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                downloaded += read
                                if (downloaded > 50L * 1024L * 1024L) {
                                    throw IOException("Ukuran berkas melebihi batas aman 50 MB")
                                }
                                output.write(buffer, 0, read)
                                if (totalLen > 0) {
                                    val prog = (downloaded.toFloat() / totalLen.toFloat()).coerceIn(0f, 0.99f)
                                    _downloads.value = _downloads.value.map { item ->
                                        if (item.id == taskId) item.copy(progress = prog, sizeBytes = totalLen) else item
                                    }
                                }
                            }
                        }
                    }

                    if (acceptMime == "application/pdf") {
                        val header = ByteArray(PDF_MAGIC.size)
                        val count = tempFile.inputStream().use { it.read(header) }
                        if (count < PDF_MAGIC.size || !header.contentEquals(PDF_MAGIC)) {
                            throw IOException("Berkas yang diunduh bukan dokumen PDF yang valid")
                        }
                    }

                    if (destFile.exists()) destFile.delete()
                    if (!tempFile.renameTo(destFile)) {
                        tempFile.copyTo(destFile, overwrite = true)
                        tempFile.delete()
                    }
                }

                val timestamp = SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(Date())
                _downloads.value = _downloads.value.map { item ->
                    if (item.id == taskId) {
                        item.copy(
                            sizeBytes = destFile.length(),
                            progress = 1f,
                            isCompleted = true,
                            isFailed = false,
                            localFilePath = destFile.absolutePath,
                            downloadedAt = timestamp,
                        )
                    } else {
                        item
                    }
                }
            } catch (e: Exception) {
                tempFile.delete()
                _downloads.value = _downloads.value.map { item ->
                    if (item.id == taskId) {
                        item.copy(
                            isCompleted = false,
                            isFailed = true,
                            downloadedAt = "Gagal mengunduh: ${e.localizedMessage ?: "Kesalahan jaringan"}",
                        )
                    } else {
                        item
                    }
                }
            }
        }
    }

    private suspend fun pollProgress(systemId: Long) {
        while (true) {
            val (status, bytesDownloaded, bytesTotal) = queryStatus(systemId) ?: return
            val progress = if (bytesTotal > 0) bytesDownloaded.toFloat() / bytesTotal else 0f
            _downloads.value = _downloads.value.map { item ->
                if (item.id == systemId.toString()) item.copy(progress = progress) else item
            }
            if (status == SystemDownloadManager.STATUS_SUCCESSFUL || status == SystemDownloadManager.STATUS_FAILED) {
                refreshTask(systemId)
                return
            }
            delay(400)
        }
    }

    private fun queryStatus(systemId: Long): Triple<Int, Long, Long>? {
        val dm = systemDownloadManager ?: return null
        val query = SystemDownloadManager.Query().setFilterById(systemId)
        dm.query(query)?.use { cursor: Cursor ->
            if (cursor.moveToFirst()) {
                val status = cursor.getInt(cursor.getColumnIndexOrThrow(SystemDownloadManager.COLUMN_STATUS))
                val bytesDownloaded = cursor.getLong(cursor.getColumnIndexOrThrow(SystemDownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                val bytesTotal = cursor.getLong(cursor.getColumnIndexOrThrow(SystemDownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                return Triple(status, bytesDownloaded, bytesTotal)
            }
        }
        return null
    }

    private fun refreshTask(systemId: Long) {
        val dm = systemDownloadManager ?: return
        val query = SystemDownloadManager.Query().setFilterById(systemId)
        dm.query(query)?.use { cursor: Cursor ->
            if (cursor.moveToFirst()) {
                val item = cursorToTask(cursor)
                _downloads.value = listOf(item) + _downloads.value.filterNot { it.id == item.id }
            }
        }
    }

    private fun refreshExistingAppDownloads() {
        val downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return
        val existingFiles = downloadsDir.listFiles()
            ?.filter { it.isFile && !it.name.endsWith(".tmp", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()

        val fmt = SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID"))
        _downloads.value = existingFiles.map { file ->
            DownloadTaskItem(
                id = "file_${file.name.hashCode()}",
                title = file.name,
                fileType = file.extension.ifBlank { "PDF" }.uppercase(),
                sizeBytes = file.length(),
                progress = 1f,
                isCompleted = true,
                isFailed = false,
                localFilePath = file.absolutePath,
                downloadedAt = fmt.format(Date(file.lastModified())),
            )
        }
    }

    private fun cursorToTask(cursor: Cursor): DownloadTaskItem {
        val id = cursor.getLong(cursor.getColumnIndexOrThrow(SystemDownloadManager.COLUMN_ID))
        val title = cursor.getString(cursor.getColumnIndexOrThrow(SystemDownloadManager.COLUMN_TITLE)) ?: "Berkas"
        val status = cursor.getInt(cursor.getColumnIndexOrThrow(SystemDownloadManager.COLUMN_STATUS))
        val bytesTotal = cursor.getLong(cursor.getColumnIndexOrThrow(SystemDownloadManager.COLUMN_TOTAL_SIZE_BYTES))
        val bytesDownloaded = cursor.getLong(cursor.getColumnIndexOrThrow(SystemDownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
        val localUri = cursor.getString(cursor.getColumnIndexOrThrow(SystemDownloadManager.COLUMN_LOCAL_URI))
        val lastModified = cursor.getLong(cursor.getColumnIndexOrThrow(SystemDownloadManager.COLUMN_LAST_MODIFIED_TIMESTAMP))

        return DownloadTaskItem(
            id = id.toString(),
            title = title,
            fileType = title.substringAfterLast('.', "PDF").uppercase(),
            sizeBytes = bytesTotal.coerceAtLeast(0),
            progress = if (bytesTotal > 0) bytesDownloaded.toFloat() / bytesTotal else 0f,
            isCompleted = status == SystemDownloadManager.STATUS_SUCCESSFUL,
            isFailed = status == SystemDownloadManager.STATUS_FAILED,
            localFilePath = localUri?.let { android.net.Uri.parse(it).path },
            downloadedAt = if (lastModified > 0) SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(lastModified)) else "—"
        )
    }

    fun removeDownload(taskId: String) {
        val existing = _downloads.value.firstOrNull { it.id == taskId }
        existing?.localFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        taskId.toLongOrNull()?.let { id -> runCatching { systemDownloadManager?.remove(id) } }
        _downloads.value = _downloads.value.filterNot { it.id == taskId }
    }

    fun clearLocalDownloads() {
        runCatching {
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?.listFiles()
                ?.forEach { file ->
                    if (file.isDirectory) file.deleteRecursively() else file.delete()
                }
        }
        _downloads.value = emptyList()
    }
}

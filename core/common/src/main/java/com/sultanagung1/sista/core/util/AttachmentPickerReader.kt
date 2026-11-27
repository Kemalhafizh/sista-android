package com.sultanagung1.sista.core.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.sultanagung1.sista.data.model.UploadFilePayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

sealed class PickedAttachmentResult {
    data class Ready(val payload: UploadFilePayload) : PickedAttachmentResult()
    data object TooLarge : PickedAttachmentResult()
    data object UnsupportedFormat : PickedAttachmentResult()
    data object Unreadable : PickedAttachmentResult()
}

/**
 * Reads a picked document URI (JPG, JPEG, PNG, or PDF up to 5 MB) off the main thread
 * and validates size and format before uploading.
 */
object AttachmentPickerReader {

    const val MAX_ATTACHMENT_BYTES: Int = 5 * 1024 * 1024

    private val allowedMimeTypes = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "application/pdf",
    )

    private val allowedExtensions = setOf("jpg", "jpeg", "png", "pdf")

    val pickerMimeTypes: Array<String> = arrayOf("image/jpeg", "image/png", "application/pdf")

    suspend fun read(context: Context, uri: Uri): PickedAttachmentResult = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            var displayName: String? = null
            var declaredSize: Long = -1L
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx)
                    }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        declaredSize = cursor.getLong(sizeIdx)
                    }
                }
            }
            if (declaredSize > MAX_ATTACHMENT_BYTES) {
                return@withContext PickedAttachmentResult.TooLarge
            }

            val rawMime = resolver.getType(uri)?.lowercase()?.trim().orEmpty()
            val ext = displayName?.substringAfterLast('.', "")?.lowercase().orEmpty()
            val normalizedMime = when {
                rawMime in allowedMimeTypes -> if (rawMime == "image/jpg") "image/jpeg" else rawMime
                ext == "jpg" || ext == "jpeg" -> "image/jpeg"
                ext == "png" -> "image/png"
                ext == "pdf" -> "application/pdf"
                else -> ""
            }
            if (normalizedMime.isEmpty() && ext !in allowedExtensions) {
                return@withContext PickedAttachmentResult.UnsupportedFormat
            }

            val bytes = resolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_ATTACHMENT_BYTES) {
                        return@withContext PickedAttachmentResult.TooLarge
                    }
                    out.write(buffer, 0, read)
                }
                out.toByteArray()
            } ?: return@withContext PickedAttachmentResult.Unreadable

            if (bytes.isEmpty()) {
                return@withContext PickedAttachmentResult.Unreadable
            }

            val fallbackExt = when (normalizedMime) {
                "application/pdf" -> "pdf"
                "image/png" -> "png"
                else -> "jpg"
            }
            val safeName = displayName?.takeIf { it.isNotBlank() } ?: "lampiran.$fallbackExt"
            PickedAttachmentResult.Ready(
                UploadFilePayload(
                    fileName = safeName,
                    mimeType = normalizedMime.ifEmpty { "application/octet-stream" },
                    bytes = bytes,
                )
            )
        } catch (_: Exception) {
            PickedAttachmentResult.Unreadable
        }
    }
}

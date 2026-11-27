package com.sultanagung1.sista.data.repository

import androidx.annotation.StringRes
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.api.AssetDamageReportApiService
import com.sultanagung1.sista.data.model.AssetDamageTicketItem
import com.sultanagung1.sista.data.model.DownloadedDocument
import com.sultanagung1.sista.data.model.ScannedAssetInfo
import com.sultanagung1.sista.data.model.UploadFilePayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response

/**
 * Repository for Sarpras QR sticker scanning and asset damage reporting.
 */
class AssetDamageReportRepository(
    private val api: AssetDamageReportApiService,
    private val messages: FallbackMessages,
) {

    fun scanAsset(rawQrPayloadOrUuid: String): Flow<NetworkResult<ScannedAssetInfo>> = flow {
        emit(NetworkResult.Loading)
        val assetUuid = extractAssetUuid(rawQrPayloadOrUuid)
        if (assetUuid == null) {
            emit(NetworkResult.Error(messages.get(R.string.asset_qr_invalid), 422))
            return@flow
        }
        try {
            val response = api.scanAsset(assetUuid)
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.asset_scan_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun submitDamageReport(
        assetUuidOrQrPayload: String,
        issueDescription: String,
        priority: String,
        photo: UploadFilePayload? = null,
    ): Flow<NetworkResult<AssetDamageTicketItem>> = flow {
        emit(NetworkResult.Loading)
        val assetUuid = extractAssetUuid(assetUuidOrQrPayload)
        if (assetUuid == null) {
            emit(NetworkResult.Error(messages.get(R.string.asset_qr_invalid), 422))
            return@flow
        }
        try {
            val textMedia = "text/plain".toMediaTypeOrNull()
            val fields = buildMap<String, RequestBody> {
                put("issue_description", issueDescription.trim().toRequestBody(textMedia))
                put("priority", priority.trim().lowercase().toRequestBody(textMedia))
            }
            val photoPart = photo?.let { file ->
                MultipartBody.Part.createFormData(
                    "photo",
                    file.fileName,
                    file.bytes.toRequestBody(file.mimeType.toMediaTypeOrNull()),
                )
            }
            val response = api.submitDamageReport(assetUuid, fields, photoPart)
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.asset_damage_submit_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun getMyDamageReports(): Flow<NetworkResult<List<AssetDamageTicketItem>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = api.getMyDamageReports()
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.asset_damage_list_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun downloadDamagePhoto(ticketUuid: String): Flow<NetworkResult<DownloadedDocument>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = api.downloadDamagePhoto(ticketUuid.trim())
            val body = response.body()
            if (response.isSuccessful && body != null) {
                val bytes = body.use { it.bytes() }
                val mimeType = response.headers()["Content-Type"].orEmpty().ifBlank { "image/jpeg" }
                val disposition = response.headers()["Content-Disposition"].orEmpty()
                val fileName = extractFileName(disposition) ?: "bukti-kerusakan-$ticketUuid.jpg"
                emit(NetworkResult.Success(DownloadedDocument(fileName = fileName, mimeType = mimeType, bytes = bytes)))
            } else {
                emit(NetworkResult.Error(failureOf(response, null, R.string.asset_damage_photo_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    private fun extractFileName(disposition: String): String? {
        val match = Regex("""filename="?([^";]+)"?""", RegexOption.IGNORE_CASE).find(disposition)
        return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun failureOf(response: Response<*>, envelopeMessage: String?, @StringRes fallback: Int): String =
        CbtRepository.describeServerError(response.code(), response.errorBody()?.string(), envelopeMessage)
            ?: messages.get(
                when (response.code()) {
                    401 -> R.string.error_session_expired
                    403 -> R.string.error_forbidden
                    413 -> R.string.error_file_too_large
                    else -> fallback
                },
                response.code(),
            )

    companion object {
        private val UUID_PATTERN = Regex(
            """^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"""
        )
        private val ASSET_SCAN_URL_SEGMENT = Regex(
            """/assets/(?:scan/)?([0-9a-fA-F-]{8,64})(?:[/?#]|$)""",
            RegexOption.IGNORE_CASE,
        )
        private val SAFE_IDENTIFIER = Regex("""^[A-Za-z0-9_-]{4,64}$""")

        /**
         * Extracts the canonical asset UUID from either a bare UUID identifier
         * or a printed SISTA asset QR URL (such as https://.../assets/scan/{uuid}).
         */
        fun extractAssetUuid(rawInput: String): String? {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) return null
            if (UUID_PATTERN.matches(trimmed)) return trimmed

            ASSET_SCAN_URL_SEGMENT.find(trimmed)?.groupValues?.getOrNull(1)?.let { candidate ->
                if (UUID_PATTERN.matches(candidate) || SAFE_IDENTIFIER.matches(candidate)) {
                    return candidate
                }
            }

            return trimmed.takeIf { SAFE_IDENTIFIER.matches(it) }
        }
    }
}

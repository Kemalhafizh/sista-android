package com.sultanagung1.sista.data.repository

import androidx.annotation.StringRes
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.api.ProfileChangeApiService
import com.sultanagung1.sista.data.model.DownloadedDocument
import com.sultanagung1.sista.data.model.ProfileChangeIndexData
import com.sultanagung1.sista.data.model.ProfileChangeRequestItem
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
 * Repository for verified identity profile change requests and private evidence downloads.
 */
class ProfileChangeRepository(
    private val api: ProfileChangeApiService,
    private val messages: FallbackMessages,
) {

    fun getProfileChangeRequests(): Flow<NetworkResult<ProfileChangeIndexData>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = api.getProfileChangeRequests()
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.profile_changes_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun submitProfileChangeRequest(
        targetType: String,
        targetId: Long?,
        fieldName: String,
        newValue: String,
        reason: String?,
        evidence: UploadFilePayload,
    ): Flow<NetworkResult<ProfileChangeRequestItem>> = flow {
        emit(NetworkResult.Loading)
        try {
            val textMedia = "text/plain".toMediaTypeOrNull()
            val fields = buildMap<String, RequestBody> {
                put("target_type", targetType.toRequestBody(textMedia))
                if (targetId != null && targetId > 0L) {
                    put("target_id", targetId.toString().toRequestBody(textMedia))
                }
                put("field_name", fieldName.toRequestBody(textMedia))
                put("new_value", newValue.trim().toRequestBody(textMedia))
                if (!reason.isNullOrBlank()) {
                    put("reason", reason.trim().toRequestBody(textMedia))
                }
            }
            val evidencePart = MultipartBody.Part.createFormData(
                "evidence",
                evidence.fileName,
                evidence.bytes.toRequestBody(evidence.mimeType.toMediaTypeOrNull()),
            )
            val response = api.submitProfileChangeRequest(fields, evidencePart)
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.profile_change_submit_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun cancelProfileChangeRequest(requestIdOrUuid: String): Flow<NetworkResult<ProfileChangeRequestItem>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = api.cancelProfileChangeRequest(requestIdOrUuid)
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.profile_change_cancel_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun downloadEvidence(requestIdOrUuid: String): Flow<NetworkResult<DownloadedDocument>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = api.downloadEvidence(requestIdOrUuid)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                val bytes = body.use { it.bytes() }
                val mimeType = response.headers()["Content-Type"].orEmpty().ifBlank { "application/octet-stream" }
                val disposition = response.headers()["Content-Disposition"].orEmpty()
                val fileName = extractFileName(disposition) ?: "bukti-$requestIdOrUuid"
                emit(NetworkResult.Success(DownloadedDocument(fileName = fileName, mimeType = mimeType, bytes = bytes)))
            } else {
                emit(NetworkResult.Error(failureOf(response, null, R.string.profile_evidence_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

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

    private fun extractFileName(disposition: String): String? {
        val match = Regex("""filename="?([^";]+)"?""", RegexOption.IGNORE_CASE).find(disposition)
        return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }
}

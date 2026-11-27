package com.sultanagung1.sista.data.repository

import androidx.annotation.StringRes
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.api.StudentLeaveApiService
import com.sultanagung1.sista.data.model.DownloadedDocument
import com.sultanagung1.sista.data.model.LeaveDecisionRequest
import com.sultanagung1.sista.data.model.StudentLeaveItem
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
 * Repository for student sick/permit leave requests across parent and teacher workflows.
 */
class StudentLeaveRepository(
    private val api: StudentLeaveApiService,
    private val messages: FallbackMessages,
) {

    fun getParentLeaveRequests(): Flow<NetworkResult<List<StudentLeaveItem>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = api.getParentLeaveRequests()
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.leave_requests_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun submitParentLeaveRequest(
        studentUuid: String?,
        studentId: Long?,
        type: String,
        startDate: String,
        endDate: String?,
        reason: String,
        attachment: UploadFilePayload?,
    ): Flow<NetworkResult<StudentLeaveItem>> = flow {
        emit(NetworkResult.Loading)
        try {
            val textMedia = "text/plain".toMediaTypeOrNull()
            val fields = buildMap<String, RequestBody> {
                if (!studentUuid.isNullOrBlank()) {
                    put("student_uuid", studentUuid.toRequestBody(textMedia))
                } else if (studentId != null && studentId > 0L) {
                    put("student_id", studentId.toString().toRequestBody(textMedia))
                }
                put("type", type.toRequestBody(textMedia))
                put("start_date", startDate.trim().toRequestBody(textMedia))
                if (!endDate.isNullOrBlank()) {
                    put("end_date", endDate.trim().toRequestBody(textMedia))
                }
                put("reason", reason.trim().toRequestBody(textMedia))
            }
            val attachmentPart = attachment?.let {
                MultipartBody.Part.createFormData(
                    "attachment",
                    it.fileName,
                    it.bytes.toRequestBody(it.mimeType.toMediaTypeOrNull()),
                )
            }
            val response = api.submitParentLeaveRequest(fields, attachmentPart)
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.leave_request_submit_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun cancelParentLeaveRequest(leaveIdOrUuid: String): Flow<NetworkResult<StudentLeaveItem>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = api.cancelParentLeaveRequest(leaveIdOrUuid)
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.leave_request_cancel_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun getTeacherLeaveRequests(status: String? = null): Flow<NetworkResult<List<StudentLeaveItem>>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = api.getTeacherLeaveRequests(status?.takeIf { it.isNotBlank() })
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.leave_requests_load_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun approveLeaveRequest(leaveIdOrUuid: String, decisionNotes: String?): Flow<NetworkResult<StudentLeaveItem>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = api.approveLeaveRequest(
                leaveIdOrUuid,
                LeaveDecisionRequest(decisionNotes?.trim()?.takeIf { it.isNotBlank() }),
            )
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.leave_request_decision_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun rejectLeaveRequest(leaveIdOrUuid: String, decisionNotes: String): Flow<NetworkResult<StudentLeaveItem>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = api.rejectLeaveRequest(
                leaveIdOrUuid,
                LeaveDecisionRequest(decisionNotes.trim()),
            )
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.leave_request_decision_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun revokeLeaveRequest(leaveIdOrUuid: String, decisionNotes: String): Flow<NetworkResult<StudentLeaveItem>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = api.revokeLeaveRequest(
                leaveIdOrUuid,
                LeaveDecisionRequest(decisionNotes.trim()),
            )
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.leave_request_decision_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun downloadAttachment(leaveIdOrUuid: String): Flow<NetworkResult<DownloadedDocument>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = api.downloadLeaveAttachment(leaveIdOrUuid)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                val bytes = body.use { it.bytes() }
                val mimeType = response.headers()["Content-Type"].orEmpty().ifBlank { "application/octet-stream" }
                val disposition = response.headers()["Content-Disposition"].orEmpty()
                val fileName = extractFileName(disposition) ?: "lampiran-$leaveIdOrUuid"
                emit(NetworkResult.Success(DownloadedDocument(fileName = fileName, mimeType = mimeType, bytes = bytes)))
            } else {
                emit(NetworkResult.Error(failureOf(response, null, R.string.leave_attachment_load_failed), response.code()))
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

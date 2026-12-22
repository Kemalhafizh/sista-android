package com.sultanagung1.sista.data.repository

import androidx.annotation.StringRes
import com.sultanagung1.sista.core.network.ApiEnvelope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.api.GraduationDocumentApiService
import com.sultanagung1.sista.data.model.DocumentLegalizationDto
import com.sultanagung1.sista.data.model.DocumentLegalizationsBoardDto
import com.sultanagung1.sista.data.model.GraduationDocumentDto
import com.sultanagung1.sista.data.model.GraduationDocumentSyncResultDto
import com.sultanagung1.sista.data.model.GraduationDocumentsBoardDto
import com.sultanagung1.sista.data.model.IssueSklRequest
import com.sultanagung1.sista.data.model.ParentChildGraduationDocumentItemDto
import com.sultanagung1.sista.data.model.PublicSklVerificationDto
import com.sultanagung1.sista.data.model.RecordHandoverRequest
import com.sultanagung1.sista.data.model.RecordIjazahRequest
import com.sultanagung1.sista.data.model.RecordThumbprintRequest
import com.sultanagung1.sista.data.model.StudentGraduationDocumentDto
import com.sultanagung1.sista.data.model.SubmitLegalizationRequest
import com.sultanagung1.sista.data.model.SyncGraduationDocumentsRequest
import com.sultanagung1.sista.data.model.UpdateLegalizationStatusRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import retrofit2.Response

/**
 * Repository for post-graduation TU SMA documents: SKL issuance and public verification,
 * Ijazah registration, Cap 3 Jari, live clearance with leadership override, handover,
 * and alumni legalization requests across staff, student/alumni, and parent roles.
 */
class GraduationDocumentRepository(
    private val api: GraduationDocumentApiService,
    private val messages: FallbackMessages,
) {

    fun verifySklPublic(token: String): Flow<NetworkResult<PublicSklVerificationDto>> =
        execute(R.string.graduation_doc_verify_failed) {
            api.verifySklPublic(token.trim())
        }

    fun getBoard(
        schoolYearId: Long? = null,
        handoverStatus: String? = null,
        thumbprintStatus: String? = null,
        sklIssued: Boolean? = null,
        search: String? = null,
    ): Flow<NetworkResult<GraduationDocumentsBoardDto>> =
        execute(R.string.graduation_doc_board_load_failed) {
            api.getGraduationDocumentsBoard(
                schoolYearId = schoolYearId?.takeIf { it > 0L },
                handoverStatus = handoverStatus?.trim()?.takeIf { it.isNotBlank() },
                thumbprintStatus = thumbprintStatus?.trim()?.takeIf { it.isNotBlank() },
                sklIssued = sklIssued?.let { if (it) 1 else 0 },
                search = search?.trim()?.takeIf { it.isNotBlank() },
            )
        }

    fun syncFromApprovedBatch(
        graduationBatchId: Long? = null,
        schoolYearId: Long? = null,
    ): Flow<NetworkResult<GraduationDocumentSyncResultDto>> =
        execute(R.string.graduation_doc_sync_failed) {
            api.syncGraduationDocuments(
                SyncGraduationDocumentsRequest(
                    graduationBatchId = graduationBatchId?.takeIf { it > 0L },
                    schoolYearId = schoolYearId?.takeIf { it > 0L },
                )
            )
        }

    fun getDocumentDetail(documentKey: String): Flow<NetworkResult<GraduationDocumentDto>> =
        execute(R.string.graduation_doc_board_load_failed) {
            api.getGraduationDocumentDetail(documentKey.trim())
        }

    fun issueSkl(
        documentKey: String,
        sklNumber: String? = null,
        finalExamAverage: Double? = null,
    ): Flow<NetworkResult<GraduationDocumentDto>> =
        execute(R.string.graduation_doc_skl_issue_failed) {
            api.issueSkl(
                documentKey = documentKey.trim(),
                request = IssueSklRequest(
                    sklNumber = sklNumber?.trim()?.takeIf { it.isNotBlank() },
                    finalExamAverage = finalExamAverage,
                ),
            )
        }

    fun refreshClearance(documentKey: String): Flow<NetworkResult<GraduationDocumentDto>> =
        execute(R.string.graduation_doc_clearance_failed) {
            api.refreshClearance(documentKey.trim())
        }

    fun recordIjazah(
        documentKey: String,
        request: RecordIjazahRequest,
    ): Flow<NetworkResult<GraduationDocumentDto>> =
        execute(R.string.graduation_doc_ijazah_save_failed) {
            api.recordIjazah(documentKey.trim(), request)
        }

    fun recordThumbprint(
        documentKey: String,
        thumbprintStatus: String = "completed",
        notes: String? = null,
    ): Flow<NetworkResult<GraduationDocumentDto>> =
        execute(R.string.graduation_doc_ijazah_save_failed) {
            api.recordThumbprint(
                documentKey = documentKey.trim(),
                request = RecordThumbprintRequest(
                    thumbprintStatus = thumbprintStatus.trim(),
                    notes = notes?.trim()?.takeIf { it.isNotBlank() },
                ),
            )
        }

    fun recordHandover(
        documentKey: String,
        request: RecordHandoverRequest,
    ): Flow<NetworkResult<GraduationDocumentDto>> =
        execute(R.string.graduation_doc_handover_failed) {
            api.recordHandover(documentKey.trim(), request)
        }

    fun getLegalizationsQueue(
        status: String? = null,
        documentType: String? = null,
        schoolYearId: Long? = null,
    ): Flow<NetworkResult<DocumentLegalizationsBoardDto>> =
        execute(R.string.graduation_doc_legalization_load_failed) {
            api.getLegalizationsQueue(
                status = status?.trim()?.takeIf { it.isNotBlank() },
                documentType = documentType?.trim()?.takeIf { it.isNotBlank() },
                schoolYearId = schoolYearId?.takeIf { it > 0L },
            )
        }

    fun updateLegalizationStatus(
        legalizationKey: String,
        status: String,
        notes: String? = null,
        rejectedReason: String? = null,
    ): Flow<NetworkResult<DocumentLegalizationDto>> =
        execute(R.string.graduation_doc_legalization_save_failed) {
            api.updateLegalizationStatus(
                legalizationKey = legalizationKey.trim(),
                request = UpdateLegalizationStatusRequest(
                    status = status.trim(),
                    notes = notes?.trim()?.takeIf { it.isNotBlank() },
                    rejectedReason = rejectedReason?.trim()?.takeIf { it.isNotBlank() },
                ),
            )
        }

    fun getMyGraduationDocument(): Flow<NetworkResult<StudentGraduationDocumentDto>> =
        execute(R.string.graduation_doc_board_load_failed) {
            api.getMyGraduationDocument()
        }

    fun submitMyLegalization(
        request: SubmitLegalizationRequest,
    ): Flow<NetworkResult<DocumentLegalizationDto>> =
        execute(R.string.graduation_doc_legalization_save_failed) {
            api.submitMyLegalization(request)
        }

    fun getParentGraduationDocuments(): Flow<NetworkResult<List<ParentChildGraduationDocumentItemDto>>> =
        execute(R.string.graduation_doc_board_load_failed) {
            api.getParentGraduationDocuments()
        }

    fun getParentChildGraduationDocument(studentKey: String): Flow<NetworkResult<StudentGraduationDocumentDto>> =
        execute(R.string.graduation_doc_board_load_failed) {
            api.getParentChildGraduationDocument(studentKey.trim())
        }

    private fun <T> execute(
        @StringRes fallbackRes: Int,
        call: suspend () -> Response<ApiEnvelope<T>>,
    ): Flow<NetworkResult<T>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = call()
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, fallbackRes), response.code()))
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
                    else -> fallback
                },
                response.code(),
            )
}

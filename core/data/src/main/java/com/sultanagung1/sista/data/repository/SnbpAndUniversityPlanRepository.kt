package com.sultanagung1.sista.data.repository

import androidx.annotation.StringRes
import com.sultanagung1.sista.core.network.ApiEnvelope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.api.SnbpAndUniversityPlanApiService
import com.sultanagung1.sista.data.model.ApproveSnbpBatchRequest
import com.sultanagung1.sista.data.model.GenerateSnbpBatchRequest
import com.sultanagung1.sista.data.model.ParentChildSnbpItemDto
import com.sultanagung1.sista.data.model.RecordSnbpOptOutRequest
import com.sultanagung1.sista.data.model.SnbpBatchDto
import com.sultanagung1.sista.data.model.SnbpBoardDto
import com.sultanagung1.sista.data.model.SnbpGenerateResultDto
import com.sultanagung1.sista.data.model.SnbpOptOutResultDto
import com.sultanagung1.sista.data.model.SnbpRankingDto
import com.sultanagung1.sista.data.model.SnbpSubmitResultDto
import com.sultanagung1.sista.data.model.StudentPrivateSnbpDto
import com.sultanagung1.sista.data.model.StudentUniversityPlanDto
import com.sultanagung1.sista.data.model.SubmitSnbpBatchRequest
import com.sultanagung1.sista.data.model.UniversityPlansBoardDto
import com.sultanagung1.sista.data.model.UpsertUniversityPlanRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import retrofit2.Response

/**
 * Repository for Grade XII SNBP eligibility ranking, PDSS tracking, opt-out promotion,
 * and university pathway planning across staff, student, and parent roles.
 */
class SnbpAndUniversityPlanRepository(
    private val api: SnbpAndUniversityPlanApiService,
    private val messages: FallbackMessages,
) {

    fun getSnbpBoard(
        schoolYearId: Long? = null,
        eligibilityStatus: String? = null,
        classroomId: Long? = null,
    ): Flow<NetworkResult<SnbpBoardDto>> =
        execute(R.string.snbp_board_load_failed) {
            api.getSnbpBoard(
                schoolYearId = schoolYearId?.takeIf { it > 0L },
                eligibilityStatus = eligibilityStatus?.trim()?.takeIf { it.isNotBlank() },
                classroomId = classroomId?.takeIf { it > 0L },
            )
        }

    fun generateSnbpBatch(
        request: GenerateSnbpBatchRequest = GenerateSnbpBatchRequest(),
    ): Flow<NetworkResult<SnbpGenerateResultDto>> =
        execute(R.string.snbp_generate_failed) {
            api.generateSnbpBatch(request)
        }

    fun submitSnbpBatch(
        batchKey: String,
        notes: String? = null,
    ): Flow<NetworkResult<SnbpSubmitResultDto>> =
        execute(R.string.snbp_workflow_failed) {
            api.submitSnbpBatch(batchKey.trim(), SubmitSnbpBatchRequest(notes))
        }

    fun approveSnbpBatch(
        batchKey: String,
        remarks: String? = null,
    ): Flow<NetworkResult<SnbpBatchDto>> =
        execute(R.string.snbp_workflow_failed) {
            api.approveSnbpBatch(batchKey.trim(), ApproveSnbpBatchRequest(remarks))
        }

    fun publishSnbpBatch(batchKey: String): Flow<NetworkResult<SnbpBatchDto>> =
        execute(R.string.snbp_workflow_failed) {
            api.publishSnbpBatch(batchKey.trim())
        }

    fun recordSnbpOptOut(
        rankingKey: String,
        reason: String,
    ): Flow<NetworkResult<SnbpOptOutResultDto>> =
        execute(R.string.snbp_opt_out_failed) {
            api.recordSnbpOptOut(rankingKey.trim(), RecordSnbpOptOutRequest(reason))
        }

    fun markPdssSynced(rankingKey: String): Flow<NetworkResult<SnbpRankingDto>> =
        execute(R.string.snbp_pdss_sync_failed) {
            api.markPdssSynced(rankingKey.trim())
        }

    fun getUniversityPlans(
        schoolYearId: Long? = null,
        pathway: String? = null,
        admissionStatus: String? = null,
        classroomId: Long? = null,
    ): Flow<NetworkResult<UniversityPlansBoardDto>> =
        execute(R.string.university_plan_load_failed) {
            api.getUniversityPlans(
                schoolYearId = schoolYearId?.takeIf { it > 0L },
                pathway = pathway?.trim()?.takeIf { it.isNotBlank() },
                admissionStatus = admissionStatus?.trim()?.takeIf { it.isNotBlank() },
                classroomId = classroomId?.takeIf { it > 0L },
            )
        }

    fun upsertStaffUniversityPlan(
        request: UpsertUniversityPlanRequest,
    ): Flow<NetworkResult<StudentUniversityPlanDto>> =
        execute(R.string.university_plan_save_failed) {
            api.upsertStaffUniversityPlan(request)
        }

    fun getStudentSnbp(): Flow<NetworkResult<StudentPrivateSnbpDto>> =
        execute(R.string.snbp_board_load_failed) {
            api.getStudentSnbp()
        }

    fun getStudentUniversityPlan(): Flow<NetworkResult<StudentUniversityPlanDto?>> =
        executeNullable(R.string.university_plan_load_failed) {
            api.getStudentUniversityPlan()
        }

    fun saveStudentUniversityPlan(
        request: UpsertUniversityPlanRequest,
    ): Flow<NetworkResult<StudentUniversityPlanDto>> =
        execute(R.string.university_plan_save_failed) {
            api.saveStudentUniversityPlan(request)
        }

    fun getParentSnbp(): Flow<NetworkResult<List<ParentChildSnbpItemDto>>> =
        execute(R.string.snbp_board_load_failed) {
            api.getParentSnbp()
        }

    fun getParentChildSnbp(studentKey: String): Flow<NetworkResult<StudentPrivateSnbpDto>> =
        execute(R.string.snbp_board_load_failed) {
            api.getParentChildSnbp(studentKey.trim())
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

    private fun <T> executeNullable(
        @StringRes fallbackRes: Int,
        call: suspend () -> Response<ApiEnvelope<T?>>,
    ): Flow<NetworkResult<T?>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = call()
            val body = response.body()
            if (response.isSuccessful && body != null && body.success) {
                emit(NetworkResult.Success(body.data))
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

package com.sultanagung1.sista.data.repository

import androidx.annotation.StringRes
import com.sultanagung1.sista.core.network.ApiEnvelope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.api.DutyAndGatePassApiService
import com.sultanagung1.sista.data.model.AssignSubstitutionRequest
import com.sultanagung1.sista.data.model.CancelSubstitutionRequest
import com.sultanagung1.sista.data.model.CreateGatePassRequest
import com.sultanagung1.sista.data.model.DailyDutyLogDto
import com.sultanagung1.sista.data.model.DutyBoardDataDto
import com.sultanagung1.sista.data.model.DutyTeacherScheduleDto
import com.sultanagung1.sista.data.model.GatePassApproveRequest
import com.sultanagung1.sista.data.model.GatePassQrScanRequest
import com.sultanagung1.sista.data.model.GatePassRejectRequest
import com.sultanagung1.sista.data.model.MonthlyInvalRecapDto
import com.sultanagung1.sista.data.model.PublicGatePassVerificationDto
import com.sultanagung1.sista.data.model.RecordMorningTardyRequest
import com.sultanagung1.sista.data.model.ReviewDailyDutyLogRequest
import com.sultanagung1.sista.data.model.SaveDailyDutyLogRequest
import com.sultanagung1.sista.data.model.StudentGatePassDto
import com.sultanagung1.sista.data.model.TardyRecordResultDto
import com.sultanagung1.sista.data.model.TeacherSubstitutionDto
import com.sultanagung1.sista.data.model.UpsertDutyScheduleRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import retrofit2.Response

/**
 * Repository for daily school duty operations, substitute teachers (inval),
 * daily duty logs, QR gate passes, and morning tardy recording.
 */
class DutyAndGatePassRepository(
    private val api: DutyAndGatePassApiService,
    private val messages: FallbackMessages,
) {

    fun verifyGatePassPublic(token: String): Flow<NetworkResult<PublicGatePassVerificationDto>> =
        execute(R.string.gate_pass_verify_failed) {
            api.verifyGatePassPublic(token.trim())
        }

    fun getDutyBoard(date: String? = null): Flow<NetworkResult<DutyBoardDataDto>> =
        execute(R.string.duty_board_load_failed) {
            api.getDutyBoard(date = date?.trim()?.takeIf { it.isNotBlank() })
        }

    fun getDutySchedules(
        schoolYearId: Long? = null,
        dayOfWeek: Int? = null,
    ): Flow<NetworkResult<List<DutyTeacherScheduleDto>>> =
        execute(R.string.duty_schedule_load_failed) {
            api.getDutySchedules(schoolYearId = schoolYearId, dayOfWeek = dayOfWeek)
        }

    fun upsertDutySchedule(request: UpsertDutyScheduleRequest): Flow<NetworkResult<DutyTeacherScheduleDto>> =
        execute(R.string.duty_schedule_save_failed) {
            api.upsertDutySchedule(request)
        }

    fun deleteDutySchedule(scheduleId: Long): Flow<NetworkResult<Unit>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = api.deleteDutySchedule(scheduleId)
            val body = response.body()
            if (response.isSuccessful && body != null && body.success) {
                emit(NetworkResult.Success(Unit))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.duty_schedule_delete_failed), response.code()))
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun getSubstitutions(
        date: String? = null,
        status: String? = null,
    ): Flow<NetworkResult<List<TeacherSubstitutionDto>>> =
        execute(R.string.substitution_load_failed) {
            api.getSubstitutions(
                date = date?.trim()?.takeIf { it.isNotBlank() },
                status = status?.trim()?.takeIf { it.isNotBlank() },
            )
        }

    fun assignSubstitution(request: AssignSubstitutionRequest): Flow<NetworkResult<TeacherSubstitutionDto>> =
        execute(R.string.substitution_save_failed) {
            api.assignSubstitution(request)
        }

    fun cancelSubstitution(
        substitutionKey: String,
        reason: String? = null,
    ): Flow<NetworkResult<TeacherSubstitutionDto>> =
        execute(R.string.substitution_cancel_failed) {
            api.cancelSubstitution(substitutionKey.trim(), CancelSubstitutionRequest(reason))
        }

    fun getMonthlyInvalRecap(
        year: Int? = null,
        month: Int? = null,
    ): Flow<NetworkResult<MonthlyInvalRecapDto>> =
        execute(R.string.substitution_recap_load_failed) {
            api.getMonthlyInvalRecap(year = year, month = month)
        }

    fun getDailyDutyLogs(
        date: String? = null,
        status: String? = null,
    ): Flow<NetworkResult<List<DailyDutyLogDto>>> =
        execute(R.string.duty_log_load_failed) {
            api.getDailyDutyLogs(
                date = date?.trim()?.takeIf { it.isNotBlank() },
                status = status?.trim()?.takeIf { it.isNotBlank() },
            )
        }

    fun saveDailyDutyLog(request: SaveDailyDutyLogRequest): Flow<NetworkResult<DailyDutyLogDto>> =
        execute(R.string.duty_log_save_failed) {
            api.saveDailyDutyLog(request)
        }

    fun submitDailyDutyLog(logKey: String): Flow<NetworkResult<DailyDutyLogDto>> =
        execute(R.string.duty_log_submit_failed) {
            api.submitDailyDutyLog(logKey.trim())
        }

    fun reviewDailyDutyLog(
        logKey: String,
        reviewNotes: String? = null,
    ): Flow<NetworkResult<DailyDutyLogDto>> =
        execute(R.string.duty_log_review_failed) {
            api.reviewDailyDutyLog(logKey.trim(), ReviewDailyDutyLogRequest(reviewNotes))
        }

    fun getStaffGatePasses(
        date: String? = null,
        status: String? = null,
        passType: String? = null,
        studentId: Long? = null,
    ): Flow<NetworkResult<List<StudentGatePassDto>>> =
        execute(R.string.gate_pass_load_failed) {
            api.getStaffGatePasses(
                date = date?.trim()?.takeIf { it.isNotBlank() },
                status = status?.trim()?.takeIf { it.isNotBlank() },
                passType = passType?.trim()?.takeIf { it.isNotBlank() },
                studentId = studentId?.takeIf { it > 0L },
            )
        }

    fun createGatePass(request: CreateGatePassRequest): Flow<NetworkResult<StudentGatePassDto>> =
        execute(R.string.gate_pass_create_failed) {
            api.createGatePass(request)
        }

    fun approveGatePass(
        passKey: String,
        notes: String? = null,
    ): Flow<NetworkResult<StudentGatePassDto>> =
        execute(R.string.gate_pass_decision_failed) {
            api.approveGatePass(passKey.trim(), GatePassApproveRequest(notes))
        }

    fun rejectGatePass(
        passKey: String,
        reason: String,
    ): Flow<NetworkResult<StudentGatePassDto>> =
        execute(R.string.gate_pass_decision_failed) {
            api.rejectGatePass(passKey.trim(), GatePassRejectRequest(reason))
        }

    fun verifyGateExit(
        qrToken: String,
        notes: String? = null,
    ): Flow<NetworkResult<StudentGatePassDto>> =
        execute(R.string.gate_pass_verify_failed) {
            api.verifyGateExit(GatePassQrScanRequest(qrToken.trim(), notes))
        }

    fun verifyGateReturn(
        qrToken: String,
        notes: String? = null,
    ): Flow<NetworkResult<StudentGatePassDto>> =
        execute(R.string.gate_pass_verify_failed) {
            api.verifyGateReturn(GatePassQrScanRequest(qrToken.trim(), notes))
        }

    fun recordMorningTardy(request: RecordMorningTardyRequest): Flow<NetworkResult<TardyRecordResultDto>> =
        execute(R.string.gate_tardy_record_failed) {
            api.recordMorningTardy(request)
        }

    fun getStudentGatePasses(): Flow<NetworkResult<List<StudentGatePassDto>>> =
        execute(R.string.gate_pass_load_failed) {
            api.getStudentGatePasses()
        }

    fun getParentGatePasses(): Flow<NetworkResult<List<StudentGatePassDto>>> =
        execute(R.string.gate_pass_load_failed) {
            api.getParentGatePasses()
        }

    fun getParentChildGatePasses(studentKey: String): Flow<NetworkResult<List<StudentGatePassDto>>> =
        execute(R.string.gate_pass_load_failed) {
            api.getParentChildGatePasses(studentKey.trim())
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

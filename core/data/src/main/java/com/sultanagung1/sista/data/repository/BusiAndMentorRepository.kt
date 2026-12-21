package com.sultanagung1.sista.data.repository

import androidx.annotation.StringRes
import com.sultanagung1.sista.core.network.ApiEnvelope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.api.BusiAndMentorApiService
import com.sultanagung1.sista.data.model.AssignMentorTeacherRequest
import com.sultanagung1.sista.data.model.BusiDailyBoardDto
import com.sultanagung1.sista.data.model.BusiDailyRecordDto
import com.sultanagung1.sista.data.model.BusiDailySummaryDto
import com.sultanagung1.sista.data.model.CarryOverAssignmentsResultDto
import com.sultanagung1.sista.data.model.CarryOverMentorAssignmentsRequest
import com.sultanagung1.sista.data.model.IslamicCertificationDto
import com.sultanagung1.sista.data.model.MenteeSummary360Dto
import com.sultanagung1.sista.data.model.MentorAssignmentDto
import com.sultanagung1.sista.data.model.MentorMenteesBoardDto
import com.sultanagung1.sista.data.model.MentorMentoringLogDto
import com.sultanagung1.sista.data.model.MorningCharityCollectionDto
import com.sultanagung1.sista.data.model.MorningCharityRecapDto
import com.sultanagung1.sista.data.model.PublicSyahadahVerificationDto
import com.sultanagung1.sista.data.model.RecordBusiDailyRequest
import com.sultanagung1.sista.data.model.RecordMentoringLogRequest
import com.sultanagung1.sista.data.model.RejectMorningCharityRequest
import com.sultanagung1.sista.data.model.StudentMentoringPortalDto
import com.sultanagung1.sista.data.model.SubmitMorningCharityRequest
import com.sultanagung1.sista.data.model.UpsertIslamicCertificationRequest
import com.sultanagung1.sista.data.model.VerifyIslamicCertificationRequest
import com.sultanagung1.sista.data.model.VerifyMorningCharityRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import retrofit2.Response

/**
 * Repository for BUSI daily culture, collective morning charity,
 * Islamic graduation certification (Syahadah), and Guru Wali / 7 KASIAT mentoring.
 */
class BusiAndMentorRepository(
    private val api: BusiAndMentorApiService,
    private val messages: FallbackMessages,
) {

    fun verifySyahadahPublic(token: String): Flow<NetworkResult<PublicSyahadahVerificationDto>> =
        execute(R.string.syahadah_verify_failed) {
            api.verifySyahadahPublic(token.trim())
        }

    fun getBusiDailyBoard(
        date: String? = null,
        classroomId: Long? = null,
        activityType: String? = null,
    ): Flow<NetworkResult<BusiDailyBoardDto>> =
        execute(R.string.busi_daily_load_failed) {
            api.getBusiDailyBoard(
                date = date?.trim()?.takeIf { it.isNotBlank() },
                classroomId = classroomId?.takeIf { it > 0L },
                activityType = activityType?.trim()?.takeIf { it.isNotBlank() },
            )
        }

    fun getBusiDailySummary(date: String? = null): Flow<NetworkResult<BusiDailySummaryDto>> =
        execute(R.string.busi_daily_load_failed) {
            api.getBusiDailySummary(date = date?.trim()?.takeIf { it.isNotBlank() })
        }

    fun recordBusiDaily(request: RecordBusiDailyRequest): Flow<NetworkResult<BusiDailyRecordDto>> =
        execute(R.string.busi_daily_save_failed) {
            api.recordBusiDaily(request)
        }

    fun getMorningCharities(
        date: String? = null,
        status: String? = null,
        classroomId: Long? = null,
    ): Flow<NetworkResult<List<MorningCharityCollectionDto>>> =
        execute(R.string.morning_charity_load_failed) {
            api.getMorningCharities(
                date = date?.trim()?.takeIf { it.isNotBlank() },
                status = status?.trim()?.takeIf { it.isNotBlank() },
                classroomId = classroomId?.takeIf { it > 0L },
            )
        }

    fun submitMorningCharity(request: SubmitMorningCharityRequest): Flow<NetworkResult<MorningCharityCollectionDto>> =
        execute(R.string.morning_charity_save_failed) {
            api.submitMorningCharity(request)
        }

    fun getMorningCharityRecap(year: Int? = null, month: Int? = null): Flow<NetworkResult<MorningCharityRecapDto>> =
        execute(R.string.morning_charity_recap_load_failed) {
            api.getMorningCharityRecap(year = year, month = month)
        }

    fun verifyMorningCharity(
        collectionKey: String,
        charityCampaignId: Long? = null,
        notes: String? = null,
    ): Flow<NetworkResult<MorningCharityCollectionDto>> =
        execute(R.string.morning_charity_verify_failed) {
            api.verifyMorningCharity(collectionKey.trim(), VerifyMorningCharityRequest(charityCampaignId, notes))
        }

    fun rejectMorningCharity(
        collectionKey: String,
        reason: String,
    ): Flow<NetworkResult<MorningCharityCollectionDto>> =
        execute(R.string.morning_charity_verify_failed) {
            api.rejectMorningCharity(collectionKey.trim(), RejectMorningCharityRequest(reason))
        }

    fun getIslamicCertifications(
        schoolYearId: Long? = null,
        status: String? = null,
        classroomId: Long? = null,
    ): Flow<NetworkResult<List<IslamicCertificationDto>>> =
        execute(R.string.syahadah_load_failed) {
            api.getIslamicCertifications(
                schoolYearId = schoolYearId?.takeIf { it > 0L },
                status = status?.trim()?.takeIf { it.isNotBlank() },
                classroomId = classroomId?.takeIf { it > 0L },
            )
        }

    fun upsertIslamicCertification(request: UpsertIslamicCertificationRequest): Flow<NetworkResult<IslamicCertificationDto>> =
        execute(R.string.syahadah_save_failed) {
            api.upsertIslamicCertification(request)
        }

    fun verifyIslamicCertification(
        certificationKey: String,
        certificateNumber: String? = null,
    ): Flow<NetworkResult<IslamicCertificationDto>> =
        execute(R.string.syahadah_verify_failed) {
            api.verifyIslamicCertification(certificationKey.trim(), VerifyIslamicCertificationRequest(certificateNumber))
        }

    fun getMentorMentees(
        schoolYearId: Long? = null,
        teacherId: Long? = null,
    ): Flow<NetworkResult<MentorMenteesBoardDto>> =
        execute(R.string.mentor_mentees_load_failed) {
            api.getMentorMentees(
                schoolYearId = schoolYearId?.takeIf { it > 0L },
                teacherId = teacherId?.takeIf { it > 0L },
            )
        }

    fun getMenteeSummary(studentKey: String): Flow<NetworkResult<MenteeSummary360Dto>> =
        execute(R.string.mentor_summary_load_failed) {
            api.getMenteeSummary(studentKey.trim())
        }

    fun getMentorAssignments(
        schoolYearId: Long? = null,
        teacherId: Long? = null,
        status: String? = null,
    ): Flow<NetworkResult<List<MentorAssignmentDto>>> =
        execute(R.string.mentor_assignments_load_failed) {
            api.getMentorAssignments(
                schoolYearId = schoolYearId?.takeIf { it > 0L },
                teacherId = teacherId?.takeIf { it > 0L },
                status = status?.trim()?.takeIf { it.isNotBlank() },
            )
        }

    fun assignMentorTeacher(request: AssignMentorTeacherRequest): Flow<NetworkResult<MentorAssignmentDto>> =
        execute(R.string.mentor_assignment_save_failed) {
            api.assignMentorTeacher(request)
        }

    fun carryOverMentorAssignments(
        fromSchoolYearId: Long,
        toSchoolYearId: Long,
    ): Flow<NetworkResult<CarryOverAssignmentsResultDto>> =
        execute(R.string.mentor_assignment_save_failed) {
            api.carryOverMentorAssignments(CarryOverMentorAssignmentsRequest(fromSchoolYearId, toSchoolYearId))
        }

    fun endMentorAssignment(assignmentId: Long): Flow<NetworkResult<MentorAssignmentDto>> =
        execute(R.string.mentor_assignment_save_failed) {
            api.endMentorAssignment(assignmentId)
        }

    fun getMentorLogs(
        studentId: Long? = null,
        domain: String? = null,
    ): Flow<NetworkResult<List<MentorMentoringLogDto>>> =
        execute(R.string.mentor_logs_load_failed) {
            api.getMentorLogs(
                studentId = studentId?.takeIf { it > 0L },
                domain = domain?.trim()?.takeIf { it.isNotBlank() },
            )
        }

    fun recordMentoringLog(request: RecordMentoringLogRequest): Flow<NetworkResult<MentorMentoringLogDto>> =
        execute(R.string.mentor_log_save_failed) {
            api.recordMentoringLog(request)
        }

    fun getStudentIslamicCertification(): Flow<NetworkResult<IslamicCertificationDto?>> =
        executeNullable(R.string.syahadah_load_failed) {
            api.getStudentIslamicCertification()
        }

    fun getStudentMentoring(): Flow<NetworkResult<StudentMentoringPortalDto>> =
        execute(R.string.mentor_logs_load_failed) {
            api.getStudentMentoring()
        }

    fun getParentMentoring(): Flow<NetworkResult<List<MentorMentoringLogDto>>> =
        execute(R.string.mentor_logs_load_failed) {
            api.getParentMentoring()
        }

    fun getParentChildMentoring(studentKey: String): Flow<NetworkResult<StudentMentoringPortalDto>> =
        execute(R.string.mentor_logs_load_failed) {
            api.getParentChildMentoring(studentKey.trim())
        }

    fun getParentChildIslamicCertification(studentKey: String): Flow<NetworkResult<IslamicCertificationDto?>> =
        executeNullable(R.string.syahadah_load_failed) {
            api.getParentChildIslamicCertification(studentKey.trim())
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

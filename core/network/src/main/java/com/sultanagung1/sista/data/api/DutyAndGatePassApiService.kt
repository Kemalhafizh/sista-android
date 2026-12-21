package com.sultanagung1.sista.data.api

import com.sultanagung1.sista.core.network.ApiEnvelope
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
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit endpoints for daily duty board, substitute teachers (inval),
 * daily duty logs, QR gate passes, and morning tardy recording.
 */
interface DutyAndGatePassApiService {

    @GET("gate-pass/verify/{token}")
    suspend fun verifyGatePassPublic(
        @Path("token") token: String,
    ): Response<ApiEnvelope<PublicGatePassVerificationDto>>

    @GET("piket/board")
    suspend fun getDutyBoard(
        @Query("date") date: String? = null,
    ): Response<ApiEnvelope<DutyBoardDataDto>>

    @GET("piket/schedules")
    suspend fun getDutySchedules(
        @Query("school_year_id") schoolYearId: Long? = null,
        @Query("day_of_week") dayOfWeek: Int? = null,
    ): Response<ApiEnvelope<List<DutyTeacherScheduleDto>>>

    @POST("piket/schedules")
    suspend fun upsertDutySchedule(
        @Body request: UpsertDutyScheduleRequest,
    ): Response<ApiEnvelope<DutyTeacherScheduleDto>>

    @DELETE("piket/schedules/{schedule}")
    suspend fun deleteDutySchedule(
        @Path("schedule") scheduleId: Long,
    ): Response<ApiEnvelope<Unit>>

    @GET("piket/substitutions")
    suspend fun getSubstitutions(
        @Query("date") date: String? = null,
        @Query("status") status: String? = null,
    ): Response<ApiEnvelope<List<TeacherSubstitutionDto>>>

    @POST("piket/substitutions")
    suspend fun assignSubstitution(
        @Body request: AssignSubstitutionRequest,
    ): Response<ApiEnvelope<TeacherSubstitutionDto>>

    @POST("piket/substitutions/{substitution}/cancel")
    suspend fun cancelSubstitution(
        @Path("substitution") substitutionKey: String,
        @Body request: CancelSubstitutionRequest = CancelSubstitutionRequest(),
    ): Response<ApiEnvelope<TeacherSubstitutionDto>>

    @GET("piket/substitutions/recap")
    suspend fun getMonthlyInvalRecap(
        @Query("year") year: Int? = null,
        @Query("month") month: Int? = null,
    ): Response<ApiEnvelope<MonthlyInvalRecapDto>>

    @GET("piket/daily-logs")
    suspend fun getDailyDutyLogs(
        @Query("date") date: String? = null,
        @Query("status") status: String? = null,
    ): Response<ApiEnvelope<List<DailyDutyLogDto>>>

    @POST("piket/daily-logs")
    suspend fun saveDailyDutyLog(
        @Body request: SaveDailyDutyLogRequest,
    ): Response<ApiEnvelope<DailyDutyLogDto>>

    @POST("piket/daily-logs/{log}/submit")
    suspend fun submitDailyDutyLog(
        @Path("log") logKey: String,
    ): Response<ApiEnvelope<DailyDutyLogDto>>

    @POST("piket/daily-logs/{log}/review")
    suspend fun reviewDailyDutyLog(
        @Path("log") logKey: String,
        @Body request: ReviewDailyDutyLogRequest = ReviewDailyDutyLogRequest(),
    ): Response<ApiEnvelope<DailyDutyLogDto>>

    @GET("piket/gate-passes")
    suspend fun getStaffGatePasses(
        @Query("date") date: String? = null,
        @Query("status") status: String? = null,
        @Query("pass_type") passType: String? = null,
        @Query("student_id") studentId: Long? = null,
    ): Response<ApiEnvelope<List<StudentGatePassDto>>>

    @POST("piket/gate-passes")
    suspend fun createGatePass(
        @Body request: CreateGatePassRequest,
    ): Response<ApiEnvelope<StudentGatePassDto>>

    @POST("piket/gate-passes/{pass}/approve")
    suspend fun approveGatePass(
        @Path("pass") passKey: String,
        @Body request: GatePassApproveRequest = GatePassApproveRequest(),
    ): Response<ApiEnvelope<StudentGatePassDto>>

    @POST("piket/gate-passes/{pass}/reject")
    suspend fun rejectGatePass(
        @Path("pass") passKey: String,
        @Body request: GatePassRejectRequest,
    ): Response<ApiEnvelope<StudentGatePassDto>>

    @POST("piket/gate-passes/verify-exit")
    suspend fun verifyGateExit(
        @Body request: GatePassQrScanRequest,
    ): Response<ApiEnvelope<StudentGatePassDto>>

    @POST("piket/gate-passes/verify-return")
    suspend fun verifyGateReturn(
        @Body request: GatePassQrScanRequest,
    ): Response<ApiEnvelope<StudentGatePassDto>>

    @POST("piket/tardy")
    suspend fun recordMorningTardy(
        @Body request: RecordMorningTardyRequest,
    ): Response<ApiEnvelope<TardyRecordResultDto>>

    @GET("student/gate-passes")
    suspend fun getStudentGatePasses(): Response<ApiEnvelope<List<StudentGatePassDto>>>

    @GET("parent/gate-passes")
    suspend fun getParentGatePasses(): Response<ApiEnvelope<List<StudentGatePassDto>>>

    @GET("parent/child/{student}/gate-passes")
    suspend fun getParentChildGatePasses(
        @Path("student") studentKey: String,
    ): Response<ApiEnvelope<List<StudentGatePassDto>>>
}

package com.sultanagung1.sista.data.api

import com.sultanagung1.sista.core.network.ApiEnvelope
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
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit endpoints for BUSI daily culture, collective morning charity,
 * Islamic graduation certification (Syahadah), and Guru Wali / 7 KASIAT mentoring.
 */
interface BusiAndMentorApiService {

    @GET("syahadah/verify/{token}")
    suspend fun verifySyahadahPublic(
        @Path("token") token: String,
    ): Response<ApiEnvelope<PublicSyahadahVerificationDto>>

    @GET("busi/daily")
    suspend fun getBusiDailyBoard(
        @Query("date") date: String? = null,
        @Query("classroom_id") classroomId: Long? = null,
        @Query("activity_type") activityType: String? = null,
    ): Response<ApiEnvelope<BusiDailyBoardDto>>

    @GET("busi/daily/summary")
    suspend fun getBusiDailySummary(
        @Query("date") date: String? = null,
    ): Response<ApiEnvelope<BusiDailySummaryDto>>

    @POST("busi/daily")
    suspend fun recordBusiDaily(
        @Body request: RecordBusiDailyRequest,
    ): Response<ApiEnvelope<BusiDailyRecordDto>>

    @GET("busi/morning-charity")
    suspend fun getMorningCharities(
        @Query("date") date: String? = null,
        @Query("status") status: String? = null,
        @Query("classroom_id") classroomId: Long? = null,
    ): Response<ApiEnvelope<List<MorningCharityCollectionDto>>>

    @POST("busi/morning-charity")
    suspend fun submitMorningCharity(
        @Body request: SubmitMorningCharityRequest,
    ): Response<ApiEnvelope<MorningCharityCollectionDto>>

    @GET("busi/morning-charity/recap")
    suspend fun getMorningCharityRecap(
        @Query("year") year: Int? = null,
        @Query("month") month: Int? = null,
    ): Response<ApiEnvelope<MorningCharityRecapDto>>

    @POST("busi/morning-charity/{collection}/verify")
    suspend fun verifyMorningCharity(
        @Path("collection") collectionKey: String,
        @Body request: VerifyMorningCharityRequest = VerifyMorningCharityRequest(),
    ): Response<ApiEnvelope<MorningCharityCollectionDto>>

    @POST("busi/morning-charity/{collection}/reject")
    suspend fun rejectMorningCharity(
        @Path("collection") collectionKey: String,
        @Body request: RejectMorningCharityRequest,
    ): Response<ApiEnvelope<MorningCharityCollectionDto>>

    @GET("busi/certifications")
    suspend fun getIslamicCertifications(
        @Query("school_year_id") schoolYearId: Long? = null,
        @Query("status") status: String? = null,
        @Query("classroom_id") classroomId: Long? = null,
    ): Response<ApiEnvelope<List<IslamicCertificationDto>>>

    @POST("busi/certifications")
    suspend fun upsertIslamicCertification(
        @Body request: UpsertIslamicCertificationRequest,
    ): Response<ApiEnvelope<IslamicCertificationDto>>

    @POST("busi/certifications/{certification}/verify")
    suspend fun verifyIslamicCertification(
        @Path("certification") certificationKey: String,
        @Body request: VerifyIslamicCertificationRequest = VerifyIslamicCertificationRequest(),
    ): Response<ApiEnvelope<IslamicCertificationDto>>

    @GET("mentor/mentees")
    suspend fun getMentorMentees(
        @Query("school_year_id") schoolYearId: Long? = null,
        @Query("teacher_id") teacherId: Long? = null,
    ): Response<ApiEnvelope<MentorMenteesBoardDto>>

    @GET("mentor/mentees/{student}/summary")
    suspend fun getMenteeSummary(
        @Path("student") studentKey: String,
    ): Response<ApiEnvelope<MenteeSummary360Dto>>

    @GET("mentor/assignments")
    suspend fun getMentorAssignments(
        @Query("school_year_id") schoolYearId: Long? = null,
        @Query("teacher_id") teacherId: Long? = null,
        @Query("status") status: String? = null,
    ): Response<ApiEnvelope<List<MentorAssignmentDto>>>

    @POST("mentor/assignments")
    suspend fun assignMentorTeacher(
        @Body request: AssignMentorTeacherRequest,
    ): Response<ApiEnvelope<MentorAssignmentDto>>

    @POST("mentor/assignments/carry-over")
    suspend fun carryOverMentorAssignments(
        @Body request: CarryOverMentorAssignmentsRequest,
    ): Response<ApiEnvelope<CarryOverAssignmentsResultDto>>

    @DELETE("mentor/assignments/{assignment}")
    suspend fun endMentorAssignment(
        @Path("assignment") assignmentId: Long,
    ): Response<ApiEnvelope<MentorAssignmentDto>>

    @GET("mentor/logs")
    suspend fun getMentorLogs(
        @Query("student_id") studentId: Long? = null,
        @Query("domain") domain: String? = null,
    ): Response<ApiEnvelope<List<MentorMentoringLogDto>>>

    @POST("mentor/logs")
    suspend fun recordMentoringLog(
        @Body request: RecordMentoringLogRequest,
    ): Response<ApiEnvelope<MentorMentoringLogDto>>

    @GET("student/islamic-certification")
    suspend fun getStudentIslamicCertification(): Response<ApiEnvelope<IslamicCertificationDto?>>

    @GET("student/mentoring")
    suspend fun getStudentMentoring(): Response<ApiEnvelope<StudentMentoringPortalDto>>

    @GET("parent/mentoring")
    suspend fun getParentMentoring(): Response<ApiEnvelope<List<MentorMentoringLogDto>>>

    @GET("parent/child/{student}/mentoring")
    suspend fun getParentChildMentoring(
        @Path("student") studentKey: String,
    ): Response<ApiEnvelope<StudentMentoringPortalDto>>

    @GET("parent/child/{student}/islamic-certification")
    suspend fun getParentChildIslamicCertification(
        @Path("student") studentKey: String,
    ): Response<ApiEnvelope<IslamicCertificationDto?>>
}

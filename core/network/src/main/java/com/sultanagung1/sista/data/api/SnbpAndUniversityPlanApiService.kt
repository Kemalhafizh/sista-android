package com.sultanagung1.sista.data.api

import com.sultanagung1.sista.core.network.ApiEnvelope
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
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit endpoints for Grade XII SNBP eligibility ranking (40% quota),
 * PDSS tracking, opt-out reserve promotion, and university pathway planning.
 */
interface SnbpAndUniversityPlanApiService {

    @GET("snbp/batch")
    suspend fun getSnbpBoard(
        @Query("school_year_id") schoolYearId: Long? = null,
        @Query("eligibility_status") eligibilityStatus: String? = null,
        @Query("classroom_id") classroomId: Long? = null,
    ): Response<ApiEnvelope<SnbpBoardDto>>

    @POST("snbp/batch/generate")
    suspend fun generateSnbpBatch(
        @Body request: GenerateSnbpBatchRequest = GenerateSnbpBatchRequest(),
    ): Response<ApiEnvelope<SnbpGenerateResultDto>>

    @POST("snbp/batch/{batch}/submit")
    suspend fun submitSnbpBatch(
        @Path("batch") batchKey: String,
        @Body request: SubmitSnbpBatchRequest = SubmitSnbpBatchRequest(),
    ): Response<ApiEnvelope<SnbpSubmitResultDto>>

    @POST("snbp/batch/{batch}/approve")
    suspend fun approveSnbpBatch(
        @Path("batch") batchKey: String,
        @Body request: ApproveSnbpBatchRequest = ApproveSnbpBatchRequest(),
    ): Response<ApiEnvelope<SnbpBatchDto>>

    @POST("snbp/batch/{batch}/publish")
    suspend fun publishSnbpBatch(
        @Path("batch") batchKey: String,
    ): Response<ApiEnvelope<SnbpBatchDto>>

    @POST("snbp/rankings/{ranking}/opt-out")
    suspend fun recordSnbpOptOut(
        @Path("ranking") rankingKey: String,
        @Body request: RecordSnbpOptOutRequest,
    ): Response<ApiEnvelope<SnbpOptOutResultDto>>

    @POST("snbp/rankings/{ranking}/pdss-sync")
    suspend fun markPdssSynced(
        @Path("ranking") rankingKey: String,
    ): Response<ApiEnvelope<SnbpRankingDto>>

    @GET("snbp/university-plans")
    suspend fun getUniversityPlans(
        @Query("school_year_id") schoolYearId: Long? = null,
        @Query("pathway") pathway: String? = null,
        @Query("admission_status") admissionStatus: String? = null,
        @Query("classroom_id") classroomId: Long? = null,
    ): Response<ApiEnvelope<UniversityPlansBoardDto>>

    @POST("snbp/university-plans")
    suspend fun upsertStaffUniversityPlan(
        @Body request: UpsertUniversityPlanRequest,
    ): Response<ApiEnvelope<StudentUniversityPlanDto>>

    @GET("student/snbp")
    suspend fun getStudentSnbp(): Response<ApiEnvelope<StudentPrivateSnbpDto>>

    @GET("student/university-plan")
    suspend fun getStudentUniversityPlan(): Response<ApiEnvelope<StudentUniversityPlanDto?>>

    @POST("student/university-plan")
    suspend fun saveStudentUniversityPlan(
        @Body request: UpsertUniversityPlanRequest,
    ): Response<ApiEnvelope<StudentUniversityPlanDto>>

    @GET("parent/snbp")
    suspend fun getParentSnbp(): Response<ApiEnvelope<List<ParentChildSnbpItemDto>>>

    @GET("parent/child/{student}/snbp")
    suspend fun getParentChildSnbp(
        @Path("student") studentKey: String,
    ): Response<ApiEnvelope<StudentPrivateSnbpDto>>
}

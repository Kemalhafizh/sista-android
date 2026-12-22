package com.sultanagung1.sista.data.api

import com.sultanagung1.sista.core.network.ApiEnvelope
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
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit endpoints for post-graduation TU SMA documents: SKL issuance and public QR
 * verification, Ijazah blanko serial registration, Cap 3 Jari, live clearance with
 * leadership override, handover, and alumni legalization queue.
 */
interface GraduationDocumentApiService {

    @GET("skl/verify/{token}")
    suspend fun verifySklPublic(
        @Path("token") token: String,
    ): Response<ApiEnvelope<PublicSklVerificationDto>>

    @GET("graduation-documents")
    suspend fun getGraduationDocumentsBoard(
        @Query("school_year_id") schoolYearId: Long? = null,
        @Query("handover_status") handoverStatus: String? = null,
        @Query("thumbprint_status") thumbprintStatus: String? = null,
        @Query("skl_issued") sklIssued: Int? = null,
        @Query("search") search: String? = null,
    ): Response<ApiEnvelope<GraduationDocumentsBoardDto>>

    @POST("graduation-documents/sync")
    suspend fun syncGraduationDocuments(
        @Body request: SyncGraduationDocumentsRequest = SyncGraduationDocumentsRequest(),
    ): Response<ApiEnvelope<GraduationDocumentSyncResultDto>>

    @GET("graduation-documents/{document}")
    suspend fun getGraduationDocumentDetail(
        @Path("document") documentKey: String,
    ): Response<ApiEnvelope<GraduationDocumentDto>>

    @POST("graduation-documents/{document}/issue-skl")
    suspend fun issueSkl(
        @Path("document") documentKey: String,
        @Body request: IssueSklRequest = IssueSklRequest(),
    ): Response<ApiEnvelope<GraduationDocumentDto>>

    @POST("graduation-documents/{document}/refresh-clearance")
    suspend fun refreshClearance(
        @Path("document") documentKey: String,
    ): Response<ApiEnvelope<GraduationDocumentDto>>

    @POST("graduation-documents/{document}/ijazah")
    suspend fun recordIjazah(
        @Path("document") documentKey: String,
        @Body request: RecordIjazahRequest,
    ): Response<ApiEnvelope<GraduationDocumentDto>>

    @POST("graduation-documents/{document}/thumbprint")
    suspend fun recordThumbprint(
        @Path("document") documentKey: String,
        @Body request: RecordThumbprintRequest = RecordThumbprintRequest(),
    ): Response<ApiEnvelope<GraduationDocumentDto>>

    @POST("graduation-documents/{document}/handover")
    suspend fun recordHandover(
        @Path("document") documentKey: String,
        @Body request: RecordHandoverRequest,
    ): Response<ApiEnvelope<GraduationDocumentDto>>

    @GET("graduation-documents/legalizations")
    suspend fun getLegalizationsQueue(
        @Query("status") status: String? = null,
        @Query("document_type") documentType: String? = null,
        @Query("school_year_id") schoolYearId: Long? = null,
    ): Response<ApiEnvelope<DocumentLegalizationsBoardDto>>

    @POST("graduation-documents/legalizations/{legalization}/status")
    suspend fun updateLegalizationStatus(
        @Path("legalization") legalizationKey: String,
        @Body request: UpdateLegalizationStatusRequest,
    ): Response<ApiEnvelope<DocumentLegalizationDto>>

    @GET("graduation-documents/my")
    suspend fun getMyGraduationDocument(): Response<ApiEnvelope<StudentGraduationDocumentDto>>

    @POST("graduation-documents/my/legalizations")
    suspend fun submitMyLegalization(
        @Body request: SubmitLegalizationRequest,
    ): Response<ApiEnvelope<DocumentLegalizationDto>>

    @GET("parent/graduation-documents")
    suspend fun getParentGraduationDocuments(): Response<ApiEnvelope<List<ParentChildGraduationDocumentItemDto>>>

    @GET("parent/child/{student}/graduation-documents")
    suspend fun getParentChildGraduationDocument(
        @Path("student") studentKey: String,
    ): Response<ApiEnvelope<StudentGraduationDocumentDto>>
}

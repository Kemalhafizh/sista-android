package com.sultanagung1.sista.data.api

import com.sultanagung1.sista.core.network.ApiEnvelope
import com.sultanagung1.sista.data.model.ProfileChangeIndexData
import com.sultanagung1.sista.data.model.ProfileChangeRequestItem
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.Path
import retrofit2.http.Streaming

/**
 * Verified identity profile change request endpoints for any authenticated account.
 */
interface ProfileChangeApiService {

    @GET("profile-change-requests")
    suspend fun getProfileChangeRequests(): Response<ApiEnvelope<ProfileChangeIndexData>>

    @Multipart
    @POST("profile-change-requests")
    suspend fun submitProfileChangeRequest(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part evidence: MultipartBody.Part,
    ): Response<ApiEnvelope<ProfileChangeRequestItem>>

    @POST("profile-change-requests/{changeRequest}/cancel")
    suspend fun cancelProfileChangeRequest(
        @Path("changeRequest") changeRequestIdOrUuid: String,
    ): Response<ApiEnvelope<ProfileChangeRequestItem>>

    @Streaming
    @GET("profile-change-requests/{changeRequest}/evidence")
    suspend fun downloadEvidence(
        @Path("changeRequest") changeRequestIdOrUuid: String,
    ): Response<ResponseBody>
}

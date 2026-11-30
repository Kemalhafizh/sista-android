package com.sultanagung1.sista.data.api

import com.sultanagung1.sista.core.network.ApiEnvelope
import com.sultanagung1.sista.data.model.AssetDamageTicketItem
import com.sultanagung1.sista.data.model.ScannedAssetInfo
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
 * Retrofit endpoints for Sarpras QR sticker scanning and damage ticket reporting (I3).
 */
interface AssetDamageReportApiService {

    @GET("assets/scan/{assetUuid}")
    suspend fun scanAsset(
        @Path("assetUuid") assetUuid: String,
    ): Response<ApiEnvelope<ScannedAssetInfo>>

    @Multipart
    @POST("assets/scan/{assetUuid}/report")
    suspend fun submitDamageReport(
        @Path("assetUuid") assetUuid: String,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part photo: MultipartBody.Part? = null,
    ): Response<ApiEnvelope<AssetDamageTicketItem>>

    @GET("assets/damage-reports/my")
    suspend fun getMyDamageReports(): Response<ApiEnvelope<List<AssetDamageTicketItem>>>

    @Streaming
    @GET("assets/damage-reports/{ticketUuid}/attachment")
    suspend fun downloadDamagePhoto(
        @Path("ticketUuid") ticketUuid: String,
    ): Response<ResponseBody>
}

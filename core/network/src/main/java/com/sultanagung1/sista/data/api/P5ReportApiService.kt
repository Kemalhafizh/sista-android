package com.sultanagung1.sista.data.api

import com.sultanagung1.sista.core.network.ApiEnvelope
import com.sultanagung1.sista.data.model.P5StudentReportData
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit endpoints for Kurikulum Merdeka Projek P5 report cards (D4).
 */
interface P5ReportApiService {

    @GET("p5/report")
    suspend fun getStudentP5Report(
        @Query("student_uuid") studentUuid: String? = null,
        @Query("school_year_id") schoolYearId: Long? = null,
    ): Response<ApiEnvelope<P5StudentReportData>>
}

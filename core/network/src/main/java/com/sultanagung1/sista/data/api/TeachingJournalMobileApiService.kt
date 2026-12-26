package com.sultanagung1.sista.data.api

import com.sultanagung1.sista.core.network.ApiEnvelope
import com.sultanagung1.sista.data.model.StoreJournalRequest
import com.sultanagung1.sista.data.model.TeacherScheduleSlot
import com.sultanagung1.sista.data.model.TeachingJournalEntry
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * Teacher-scoped endpoints (role:guru,bk) for `teacher/schedule` and
 * `teacher/journals` (Schedule + TeachingJournal Eloquent models).
 */
interface TeachingJournalMobileApiService {

    @GET("teacher/schedule")
    suspend fun getTeacherSchedule(): Response<ApiEnvelope<List<TeacherScheduleSlot>>>

    @GET("teacher/journals")
    suspend fun getTeacherJournals(): Response<ApiEnvelope<List<TeachingJournalEntry>>>

    @POST("teacher/journals")
    suspend fun storeJournal(
        @Body request: StoreJournalRequest,
        @Header("Idempotency-Key") idempotencyKey: String? = null
    ): Response<ApiEnvelope<TeachingJournalEntry>>
}
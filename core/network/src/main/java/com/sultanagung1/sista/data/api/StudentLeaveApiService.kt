package com.sultanagung1.sista.data.api

import com.sultanagung1.sista.core.network.ApiEnvelope
import com.sultanagung1.sista.data.model.LeaveDecisionRequest
import com.sultanagung1.sista.data.model.StudentLeaveItem
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

/**
 * Student sick and permit leave request endpoints for parents and homeroom/kesiswaan teachers.
 */
interface StudentLeaveApiService {

    @GET("parent/leave-requests")
    suspend fun getParentLeaveRequests(): Response<ApiEnvelope<List<StudentLeaveItem>>>

    @Multipart
    @POST("parent/leave-requests")
    suspend fun submitParentLeaveRequest(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part attachment: MultipartBody.Part? = null,
    ): Response<ApiEnvelope<StudentLeaveItem>>

    @POST("parent/leave-requests/{leaveRequest}/cancel")
    suspend fun cancelParentLeaveRequest(
        @Path("leaveRequest") leaveRequestIdOrUuid: String,
    ): Response<ApiEnvelope<StudentLeaveItem>>

    @GET("teacher/leave-requests")
    suspend fun getTeacherLeaveRequests(
        @Query("status") status: String? = null,
    ): Response<ApiEnvelope<List<StudentLeaveItem>>>

    @POST("teacher/leave-requests/{leaveRequest}/approve")
    suspend fun approveLeaveRequest(
        @Path("leaveRequest") leaveRequestIdOrUuid: String,
        @Body body: LeaveDecisionRequest,
    ): Response<ApiEnvelope<StudentLeaveItem>>

    @POST("teacher/leave-requests/{leaveRequest}/reject")
    suspend fun rejectLeaveRequest(
        @Path("leaveRequest") leaveRequestIdOrUuid: String,
        @Body body: LeaveDecisionRequest,
    ): Response<ApiEnvelope<StudentLeaveItem>>

    @POST("teacher/leave-requests/{leaveRequest}/revoke")
    suspend fun revokeLeaveRequest(
        @Path("leaveRequest") leaveRequestIdOrUuid: String,
        @Body body: LeaveDecisionRequest,
    ): Response<ApiEnvelope<StudentLeaveItem>>

    @Streaming
    @GET("student-leave-requests/{leaveRequest}/attachment")
    suspend fun downloadLeaveAttachment(
        @Path("leaveRequest") leaveRequestIdOrUuid: String,
    ): Response<ResponseBody>
}

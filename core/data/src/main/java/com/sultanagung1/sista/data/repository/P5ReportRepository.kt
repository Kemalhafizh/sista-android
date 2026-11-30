package com.sultanagung1.sista.data.repository

import androidx.annotation.StringRes
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.api.P5ReportApiService
import com.sultanagung1.sista.data.model.P5StudentReportData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import retrofit2.Response

/**
 * Repository for Kurikulum Merdeka Projek P5 report cards (GET /api/v1/p5/report).
 */
class P5ReportRepository(
    private val api: P5ReportApiService,
    private val messages: FallbackMessages,
) {

    fun getStudentP5Report(
        studentUuid: String? = null,
        schoolYearId: Long? = null,
    ): Flow<NetworkResult<P5StudentReportData>> = flow {
        emit(NetworkResult.Loading)
        try {
            val normalizedUuid = studentUuid?.trim()?.takeIf { it.isNotBlank() }
            val normalizedYearId = schoolYearId?.takeIf { it > 0L }
            val response = api.getStudentP5Report(
                studentUuid = normalizedUuid,
                schoolYearId = normalizedYearId,
            )
            val body = response.body()
            if (response.isSuccessful && body != null && body.success && body.data != null) {
                emit(NetworkResult.Success(body.data!!))
            } else {
                emit(NetworkResult.Error(failureOf(response, body?.message, R.string.p5_report_load_failed), response.code()))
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

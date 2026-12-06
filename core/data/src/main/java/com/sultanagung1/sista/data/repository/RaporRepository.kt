package com.sultanagung1.sista.data.repository

import androidx.annotation.StringRes
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.api.ERaporApiService
import com.sultanagung1.sista.data.model.DownloadedDocument
import com.sultanagung1.sista.data.model.RaporDetailData
import com.sultanagung1.sista.data.model.RaporVerificationData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import retrofit2.Response

class RaporRepository(
    private val apiService: ERaporApiService,
    private val messages: FallbackMessages? = null,
) {

    fun getStudentRapor(childId: Long? = null): Flow<NetworkResult<RaporDetailData>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = if (childId != null) apiService.getChildRapor(childId) else apiService.getCurrentRapor()
            val body = response.body()
            if (response.isSuccessful && body != null && body.success) {
                emit(NetworkResult.Success(body.data))
            } else {
                emit(
                    NetworkResult.Error(
                        failureOf(response, body?.message, R.string.rapor_load_failed, "Data rapor belum bisa dimuat"),
                        response.code(),
                    )
                )
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(connectionMessage(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun generatePdf(reportCardId: Long, studentId: Long): Flow<NetworkResult<String>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiService.generatePdf(reportCardId, studentId)
            val body = response.body()
            if (response.isSuccessful && (body == null || body.success)) {
                val successText = body?.message?.takeIf { it.isNotBlank() }
                    ?: messages?.get(R.string.rapor_pdf_generate_done)
                    ?: "Berkas PDF rapor siap diunduh."
                emit(NetworkResult.Success(successText))
            } else {
                emit(
                    NetworkResult.Error(
                        failureOf(response, body?.message, R.string.rapor_pdf_generate_failed, "Berkas PDF rapor belum bisa disiapkan"),
                        response.code(),
                    )
                )
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(connectionMessage(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun verifyPdfHash(sha256Hash: String): Flow<NetworkResult<RaporVerificationData>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiService.verifyRaporHash(sha256Hash.trim())
            val body = response.body()
            if (response.isSuccessful && body != null && body.success) {
                emit(NetworkResult.Success(body.data))
            } else {
                emit(
                    NetworkResult.Error(
                        failureOf(response, body?.message, R.string.rapor_verify_failed, "Sertifikat rapor belum bisa diverifikasi"),
                        response.code(),
                    )
                )
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(connectionMessage(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun downloadOfficialPdf(signedUrl: String): Flow<NetworkResult<DownloadedDocument>> = flow {
        emit(NetworkResult.Loading)
        try {
            val cleanUrl = signedUrl.trim()
            val parsedUri = runCatching { java.net.URI(cleanUrl) }.getOrNull()
            val scheme = parsedUri?.scheme?.lowercase()
            val host = parsedUri?.host?.lowercase().orEmpty()
            val isLoopback = host == "10.0.2.2" || host == "127.0.0.1" || host == "localhost"
            val allowedUrl = host.isNotBlank() && (
                scheme == "https" ||
                    (scheme == "http" && isLoopback && com.sultanagung1.sista.core.network.BuildConfig.DEBUG)
                )
            if (!allowedUrl) {
                emit(NetworkResult.Error("Tautan unduhan rapor tidak aman atau tidak valid."))
                return@flow
            }

            val response = apiService.downloadSignedPdf(cleanUrl)
            val body = response.body()
            if (response.isSuccessful && body != null) {
                val bytes = body.use { it.bytes() }
                val mimeType = response.headers()["Content-Type"].orEmpty().ifBlank { "application/pdf" }
                val disposition = response.headers()["Content-Disposition"].orEmpty()
                val fileName = extractFileName(disposition) ?: "rapor-resmi.pdf"
                emit(NetworkResult.Success(DownloadedDocument(fileName = fileName, mimeType = mimeType, bytes = bytes)))
            } else {
                emit(
                    NetworkResult.Error(
                        failureOf(response, null, R.string.rapor_pdf_download_failed, "Berkas PDF rapor belum bisa diunduh"),
                        response.code(),
                    )
                )
            }
        } catch (e: Exception) {
            emit(NetworkResult.Error(connectionMessage(e)))
        }
    }.flowOn(Dispatchers.IO)

    private fun connectionMessage(e: Exception): String =
        messages?.connection(e) ?: (e.localizedMessage ?: "Tidak bisa terhubung ke server.")

    private fun failureOf(
        response: Response<*>,
        envelopeMessage: String?,
        @StringRes fallbackRes: Int,
        defaultFallback: String,
    ): String =
        CbtRepository.describeServerError(response.code(), response.errorBody()?.string(), envelopeMessage)
            ?: messages?.get(
                when (response.code()) {
                    401 -> R.string.error_session_expired
                    403 -> R.string.error_forbidden
                    else -> fallbackRes
                },
                response.code(),
            )
            ?: "$defaultFallback (${response.code()})"

    private fun extractFileName(disposition: String): String? {
        val match = Regex("""filename="?([^";]+)"?""", RegexOption.IGNORE_CASE).find(disposition)
        return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }
}

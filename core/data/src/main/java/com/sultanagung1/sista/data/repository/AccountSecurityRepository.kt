package com.sultanagung1.sista.data.repository

import com.sultanagung1.sista.core.network.ApiClient
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.data.model.ChangePasswordRequest
import com.sultanagung1.sista.data.model.UpdateContactData
import com.sultanagung1.sista.data.model.UpdateContactRequest
import com.sultanagung1.sista.data.model.WhatsappOtpChallengeData
import com.sultanagung1.sista.data.model.WhatsappOtpRequestRequest
import com.sultanagung1.sista.data.model.WhatsappOtpResetRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

class AccountSecurityRepository(
    private val apiClient: ApiClient,
    private val sessionManager: SessionManager,
    private val messages: FallbackMessages
) {

    fun requestWhatsappOtp(identifier: String): Flow<NetworkResult<WhatsappOtpChallengeData>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.authApi.requestWhatsappOtp(
                WhatsappOtpRequestRequest(identifier = identifier.trim())
            )
            val body = response.body()
            val data = body?.data
            if (response.isSuccessful && body?.success == true && data != null) {
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.whatsapp_otp_request_failed), response.code()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun resetPasswordWithWhatsappOtp(
        identifier: String,
        otp: String,
        password: String,
        passwordConfirmation: String
    ): Flow<NetworkResult<String>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.authApi.resetPasswordWithWhatsappOtp(
                WhatsappOtpResetRequest(
                    identifier = identifier.trim(),
                    otp = otp.trim(),
                    password = password,
                    passwordConfirmation = passwordConfirmation
                )
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                sessionManager.setMustChangePassword(false)
                emit(NetworkResult.Success(body.message ?: ""))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.whatsapp_otp_reset_failed), response.code()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun updatePassword(
        currentPassword: String,
        password: String,
        passwordConfirmation: String
    ): Flow<NetworkResult<String>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.authApi.updatePassword(
                ChangePasswordRequest(
                    currentPassword = currentPassword,
                    password = password,
                    passwordConfirmation = passwordConfirmation
                )
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                sessionManager.setMustChangePassword(body.data?.mustChangePassword ?: false)
                emit(NetworkResult.Success(body.message ?: ""))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.password_change_failed), response.code()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)

    fun updateContact(phoneNumber: String?, email: String?): Flow<NetworkResult<UpdateContactData>> = flow {
        emit(NetworkResult.Loading)
        try {
            val response = apiClient.authApi.updateContact(
                UpdateContactRequest(
                    phoneNumber = phoneNumber?.trim()?.takeIf { it.isNotEmpty() },
                    email = email?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
            val body = response.body()
            val data = body?.data
            if (response.isSuccessful && body?.success == true && data != null) {
                emit(NetworkResult.Success(data))
            } else {
                emit(NetworkResult.Error(messages.failure(response, R.string.contact_update_failed), response.code()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(NetworkResult.Error(messages.connection(e)))
        }
    }.flowOn(Dispatchers.IO)
}

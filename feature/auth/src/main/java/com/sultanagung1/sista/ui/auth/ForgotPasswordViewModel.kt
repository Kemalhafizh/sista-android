package com.sultanagung1.sista.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.core.ui.text.UiText
import com.sultanagung1.sista.core.ui.text.asUiText
import com.sultanagung1.sista.data.repository.AccountSecurityRepository
import com.sultanagung1.sista.feature.auth.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ForgotPasswordUiState(
    val identifier: String = "",
    val otp: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val phoneMasked: String? = null,
    val expiresInMinutes: Int = 5,
    val otpRequested: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: UiText? = null,
    val successMessage: String? = null,
    val resetSucceeded: Boolean = false,
)

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    private val accountSecurityRepository: AccountSecurityRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun onIdentifierChange(value: String) {
        _uiState.update { it.copy(identifier = value, errorMessage = null) }
    }

    fun onOtpChange(value: String) {
        _uiState.update { it.copy(otp = value, errorMessage = null) }
    }

    fun onNewPasswordChange(value: String) {
        _uiState.update { it.copy(newPassword = value, errorMessage = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, errorMessage = null) }
    }

    fun backToStepOne() {
        _uiState.update {
            it.copy(otpRequested = false, otp = "", phoneMasked = null, errorMessage = null, successMessage = null)
        }
    }

    fun requestOtp() {
        val identifier = _uiState.value.identifier.trim()
        if (identifier.isEmpty()) {
            _uiState.update { it.copy(errorMessage = UiText.Res(R.string.forgot_pw_err_identifier)) }
            return
        }
        viewModelScope.launch {
            accountSecurityRepository.requestWhatsappOtp(identifier).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update {
                        it.copy(isLoading = true, errorMessage = null, successMessage = null)
                    }
                    is NetworkResult.Success -> _uiState.update {
                        it.copy(
                            isLoading = false,
                            otpRequested = true,
                            phoneMasked = result.data.phoneMasked,
                            expiresInMinutes = result.data.expiresInMinutes,
                            errorMessage = null,
                        )
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message.asUiText())
                    }
                }
            }
        }
    }

    fun resetPassword() {
        val state = _uiState.value
        val identifier = state.identifier.trim()
        val otp = state.otp.trim()
        when {
            identifier.isEmpty() -> {
                _uiState.update { it.copy(errorMessage = UiText.Res(R.string.forgot_pw_err_identifier)) }
                return
            }
            otp.isEmpty() -> {
                _uiState.update { it.copy(errorMessage = UiText.Res(R.string.forgot_pw_err_otp)) }
                return
            }
            state.newPassword.length < 8 -> {
                _uiState.update { it.copy(errorMessage = UiText.Res(R.string.forgot_pw_err_pw_min)) }
                return
            }
            state.newPassword != state.confirmPassword -> {
                _uiState.update { it.copy(errorMessage = UiText.Res(R.string.forgot_pw_err_pw_match)) }
                return
            }
        }
        viewModelScope.launch {
            accountSecurityRepository.resetPasswordWithWhatsappOtp(
                identifier = identifier,
                otp = otp,
                password = state.newPassword,
                passwordConfirmation = state.confirmPassword,
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    is NetworkResult.Success -> _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = null,
                            successMessage = result.data,
                            resetSucceeded = true,
                        )
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message.asUiText())
                    }
                }
            }
        }
    }
}

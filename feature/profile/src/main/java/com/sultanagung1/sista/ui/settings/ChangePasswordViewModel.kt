package com.sultanagung1.sista.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.core.ui.text.UiText
import com.sultanagung1.sista.core.ui.text.asUiText
import com.sultanagung1.sista.data.repository.AccountSecurityRepository
import com.sultanagung1.sista.feature.profile.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChangePasswordUiState(
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val isSaving: Boolean = false,
    val errorMessage: UiText? = null,
    val successMessage: String? = null,
    val updated: Boolean = false,
)

@HiltViewModel
class ChangePasswordViewModel @Inject constructor(
    private val accountSecurityRepository: AccountSecurityRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChangePasswordUiState())
    val uiState: StateFlow<ChangePasswordUiState> = _uiState.asStateFlow()

    fun onCurrentPasswordChange(value: String) {
        _uiState.update { it.copy(currentPassword = value, errorMessage = null) }
    }

    fun onNewPasswordChange(value: String) {
        _uiState.update { it.copy(newPassword = value, errorMessage = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, errorMessage = null) }
    }

    fun submit() {
        val state = _uiState.value
        when {
            state.currentPassword.isBlank() -> {
                _uiState.update { it.copy(errorMessage = UiText.Res(R.string.pw_err_current)) }
                return
            }
            state.newPassword.length < 8 -> {
                _uiState.update { it.copy(errorMessage = UiText.Res(R.string.pw_err_min)) }
                return
            }
            state.newPassword != state.confirmPassword -> {
                _uiState.update { it.copy(errorMessage = UiText.Res(R.string.pw_err_mismatch)) }
                return
            }
        }
        viewModelScope.launch {
            accountSecurityRepository.updatePassword(
                currentPassword = state.currentPassword,
                password = state.newPassword,
                passwordConfirmation = state.confirmPassword,
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update { it.copy(isSaving = true, errorMessage = null) }
                    is NetworkResult.Success -> _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = null,
                            successMessage = result.data,
                            updated = true,
                        )
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(isSaving = false, errorMessage = result.message.asUiText())
                    }
                }
            }
        }
    }
}

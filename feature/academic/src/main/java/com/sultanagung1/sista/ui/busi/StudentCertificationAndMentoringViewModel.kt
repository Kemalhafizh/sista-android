package com.sultanagung1.sista.ui.busi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.IslamicCertificationDto
import com.sultanagung1.sista.data.model.StudentMentoringPortalDto
import com.sultanagung1.sista.data.repository.BusiAndMentorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StudentCertificationAndMentoringUiState(
    val isLoadingCertification: Boolean = true,
    val isLoadingMentoring: Boolean = true,
    val certification: IslamicCertificationDto? = null,
    val mentoring: StudentMentoringPortalDto? = null,
    val errorMessage: String? = null,
) {
    val isLoading: Boolean
        get() = isLoadingCertification || isLoadingMentoring

    val qrPayload: String?
        get() {
            val cert = certification ?: return null
            if (cert.status != "passed") return null
            return cert.verifyUrl?.takeIf { it.isNotBlank() }
                ?: cert.verificationToken?.takeIf { it.isNotBlank() }
        }
}

@HiltViewModel
class StudentCertificationAndMentoringViewModel @Inject constructor(
    private val repository: BusiAndMentorRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudentCertificationAndMentoringUiState())
    val uiState: StateFlow<StudentCertificationAndMentoringUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        loadCertification()
        loadMentoring()
    }

    private fun loadCertification() {
        viewModelScope.launch {
            repository.getStudentIslamicCertification().collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoadingCertification = true, errorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoadingCertification = false,
                                certification = result.data,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoadingCertification = false,
                                errorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun loadMentoring() {
        viewModelScope.launch {
            repository.getStudentMentoring().collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoadingMentoring = true) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoadingMentoring = false,
                                mentoring = result.data,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoadingMentoring = false,
                                errorMessage = it.errorMessage ?: result.message,
                            )
                        }
                    }
                }
            }
        }
    }
}

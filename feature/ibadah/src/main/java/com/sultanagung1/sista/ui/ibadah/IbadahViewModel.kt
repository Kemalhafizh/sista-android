package com.sultanagung1.sista.ui.ibadah

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.MutabaahLogItem
import com.sultanagung1.sista.data.model.StoreMutabaahRequest
import com.sultanagung1.sista.data.repository.StudentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class IbadahUiState(
    val isLoading: Boolean = false,
    val mutabaahLogs: List<MutabaahLogItem> = emptyList(),
    val errorMessage: String? = null,
    val isSubmitting: Boolean = false,
    val submitErrorMessage: String? = null,
    val submitSucceeded: Boolean = false,
) {
    /** Most recent recorded day returned by GET /api/v1/student/mutabaah. */
    val latestLog: MutabaahLogItem? get() = mutabaahLogs.maxByOrNull { it.date }
}

@HiltViewModel
class IbadahViewModel @Inject constructor(
    private val studentRepository: StudentRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(IbadahUiState())
    val uiState: StateFlow<IbadahUiState> = _uiState.asStateFlow()

    init {
        loadMutabaah()
    }

    fun loadMutabaah() {
        viewModelScope.launch {
            studentRepository.getMutabaah().collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { it.copy(isLoading = false, mutabaahLogs = result.data, errorMessage = null) }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                    }
                }
            }
        }
    }

    fun submitMutabaah(request: StoreMutabaahRequest) {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch {
            studentRepository.submitMutabaah(request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update {
                            it.copy(
                                isSubmitting = true,
                                submitErrorMessage = null,
                                submitSucceeded = false,
                            )
                        }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { state ->
                            val updated = listOf(result.data) + state.mutabaahLogs.filterNot {
                                it.date == result.data.date
                            }
                            state.copy(
                                isSubmitting = false,
                                mutabaahLogs = updated,
                                submitErrorMessage = null,
                                submitSucceeded = true,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                submitErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun dismissSubmitFeedback() {
        _uiState.update { it.copy(submitSucceeded = false, submitErrorMessage = null) }
    }
}

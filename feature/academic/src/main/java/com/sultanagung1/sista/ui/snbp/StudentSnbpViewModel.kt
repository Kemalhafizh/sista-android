package com.sultanagung1.sista.ui.snbp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.StudentPrivateSnbpDto
import com.sultanagung1.sista.data.repository.SnbpAndUniversityPlanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StudentSnbpUiState(
    val isLoading: Boolean = true,
    val payload: StudentPrivateSnbpDto? = null,
    val errorMessage: String? = null,
) {
    val isPublished: Boolean
        get() {
            val current = payload ?: return false
            return current.published && current.ranking != null
        }
}

@HiltViewModel
class StudentSnbpViewModel @Inject constructor(
    private val repository: SnbpAndUniversityPlanRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudentSnbpUiState())
    val uiState: StateFlow<StudentSnbpUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            repository.getStudentSnbp().collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                payload = result.data,
                                errorMessage = null,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }
}

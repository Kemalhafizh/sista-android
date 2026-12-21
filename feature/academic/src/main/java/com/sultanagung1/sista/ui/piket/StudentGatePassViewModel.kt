package com.sultanagung1.sista.ui.piket

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.StudentGatePassDto
import com.sultanagung1.sista.data.repository.DutyAndGatePassRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StudentGatePassUiState(
    val isLoading: Boolean = true,
    val passes: List<StudentGatePassDto> = emptyList(),
    val errorMessage: String? = null,
) {
    val activeAndRegularPasses: List<StudentGatePassDto>
        get() = passes.filter { it.passType != "keterlambatan_masuk" }

    val morningTardies: List<StudentGatePassDto>
        get() = passes.filter { it.passType == "keterlambatan_masuk" }
}

@HiltViewModel
class StudentGatePassViewModel @Inject constructor(
    private val repository: DutyAndGatePassRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudentGatePassUiState())
    val uiState: StateFlow<StudentGatePassUiState> = _uiState.asStateFlow()

    init {
        loadPasses()
    }

    fun loadPasses() {
        viewModelScope.launch {
            repository.getStudentGatePasses().collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                passes = result.data,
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

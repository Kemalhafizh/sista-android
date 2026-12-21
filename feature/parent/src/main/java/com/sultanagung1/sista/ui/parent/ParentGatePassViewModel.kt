package com.sultanagung1.sista.ui.parent

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.ParentChildItem
import com.sultanagung1.sista.data.model.StudentGatePassDto
import com.sultanagung1.sista.data.repository.DutyAndGatePassRepository
import com.sultanagung1.sista.data.repository.ParentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ParentGatePassUiState(
    val isLoading: Boolean = true,
    val children: List<ParentChildItem> = emptyList(),
    val selectedChildUuid: String? = null,
    val passes: List<StudentGatePassDto> = emptyList(),
    val errorMessage: String? = null,
)

@HiltViewModel
class ParentGatePassViewModel @Inject constructor(
    private val gatePassRepository: DutyAndGatePassRepository,
    private val parentRepository: ParentRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val initialChildUuid: String? =
        savedStateHandle.get<String>("studentUuid")?.takeIf { it.isNotBlank() }

    private val _uiState = MutableStateFlow(
        ParentGatePassUiState(selectedChildUuid = initialChildUuid)
    )
    val uiState: StateFlow<ParentGatePassUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        loadChildren()
        loadPasses(_uiState.value.selectedChildUuid)
    }

    private fun loadChildren() {
        viewModelScope.launch {
            parentRepository.getChildren().collect { result ->
                if (result is NetworkResult.Success) {
                    _uiState.update { state ->
                        val children = result.data
                        val resolvedSelected = state.selectedChildUuid
                            ?.takeIf { uuid -> children.any { it.uuid == uuid } }
                        state.copy(children = children, selectedChildUuid = resolvedSelected)
                    }
                }
            }
        }
    }

    fun selectChild(childUuid: String?) {
        _uiState.update { it.copy(selectedChildUuid = childUuid) }
        loadPasses(childUuid)
    }

    fun loadPasses(childUuid: String? = _uiState.value.selectedChildUuid) {
        viewModelScope.launch {
            val flow = if (childUuid.isNullOrBlank()) {
                gatePassRepository.getParentGatePasses()
            } else {
                gatePassRepository.getParentChildGatePasses(childUuid)
            }
            flow.collect { result ->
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

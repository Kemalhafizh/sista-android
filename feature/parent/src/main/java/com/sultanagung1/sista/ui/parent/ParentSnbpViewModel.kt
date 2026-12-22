package com.sultanagung1.sista.ui.parent

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.ParentChildItem
import com.sultanagung1.sista.data.model.ParentChildSnbpItemDto
import com.sultanagung1.sista.data.repository.ParentRepository
import com.sultanagung1.sista.data.repository.SnbpAndUniversityPlanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ParentSnbpUiState(
    val isLoading: Boolean = true,
    val children: List<ParentChildItem> = emptyList(),
    val selectedChildUuid: String? = null,
    val items: List<ParentChildSnbpItemDto> = emptyList(),
    val errorMessage: String? = null,
)

@HiltViewModel
class ParentSnbpViewModel @Inject constructor(
    private val snbpRepository: SnbpAndUniversityPlanRepository,
    private val parentRepository: ParentRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val initialChildUuid: String? =
        savedStateHandle.get<String>("studentUuid")?.takeIf { it.isNotBlank() }

    private val _uiState = MutableStateFlow(
        ParentSnbpUiState(selectedChildUuid = initialChildUuid),
    )
    val uiState: StateFlow<ParentSnbpUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        loadChildren()
        loadSnbp(_uiState.value.selectedChildUuid)
    }

    private fun loadChildren() {
        viewModelScope.launch {
            parentRepository.getChildren().collect { result ->
                if (result is NetworkResult.Success) {
                    val children = result.data
                    val resolvedSelected = _uiState.value.selectedChildUuid
                        ?.takeIf { uuid -> children.any { it.uuid == uuid } }
                        ?: if (children.size == 1) children.first().uuid else null

                    _uiState.update {
                        it.copy(children = children, selectedChildUuid = resolvedSelected)
                    }
                }
            }
        }
    }

    fun selectChild(childUuid: String?) {
        _uiState.update { it.copy(selectedChildUuid = childUuid) }
        loadSnbp(childUuid)
    }

    private fun loadSnbp(childUuid: String?) {
        if (childUuid.isNullOrBlank()) {
            viewModelScope.launch {
                snbpRepository.getParentSnbp().collect { result ->
                    when (result) {
                        is NetworkResult.Loading -> {
                            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                        }
                        is NetworkResult.Success -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    items = result.data,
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
        } else {
            val childMeta = _uiState.value.children.firstOrNull { it.uuid == childUuid }
            viewModelScope.launch {
                snbpRepository.getParentChildSnbp(childUuid).collect { result ->
                    when (result) {
                        is NetworkResult.Loading -> {
                            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                        }
                        is NetworkResult.Success -> {
                            val payload = result.data
                            val item = ParentChildSnbpItemDto(
                                studentId = payload.ranking?.studentId ?: payload.universityPlan?.studentId ?: 0L,
                                studentUuid = childUuid,
                                studentName = childMeta?.name
                                    ?: payload.ranking?.studentName
                                    ?: payload.universityPlan?.studentName,
                                classroomName = childMeta?.classroom
                                    ?: payload.ranking?.classroomName
                                    ?: payload.universityPlan?.classroomName,
                                published = payload.published,
                                batch = payload.batch,
                                ranking = payload.ranking,
                                universityPlan = payload.universityPlan,
                            )
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    items = listOf(item),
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
}

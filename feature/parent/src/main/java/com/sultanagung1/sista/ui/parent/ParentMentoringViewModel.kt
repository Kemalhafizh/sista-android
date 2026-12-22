package com.sultanagung1.sista.ui.parent

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.IslamicCertificationDto
import com.sultanagung1.sista.data.model.MentorAssignmentDto
import com.sultanagung1.sista.data.model.MentorMentoringLogDto
import com.sultanagung1.sista.data.model.ParentChildItem
import com.sultanagung1.sista.data.repository.BusiAndMentorRepository
import com.sultanagung1.sista.data.repository.ParentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ParentMentoringUiState(
    val isLoading: Boolean = true,
    val children: List<ParentChildItem> = emptyList(),
    val selectedChildUuid: String? = null,
    val activeAssignment: MentorAssignmentDto? = null,
    val certification: IslamicCertificationDto? = null,
    val logs: List<MentorMentoringLogDto> = emptyList(),
    val errorMessage: String? = null,
) {
    val qrPayload: String?
        get() {
            val cert = certification ?: return null
            if (cert.status != "passed") return null
            return cert.verifyUrl?.takeIf { it.isNotBlank() }
                ?: cert.verificationToken?.takeIf { it.isNotBlank() }
        }
}

@HiltViewModel
class ParentMentoringViewModel @Inject constructor(
    private val busiAndMentorRepository: BusiAndMentorRepository,
    private val parentRepository: ParentRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val initialChildUuid: String? =
        savedStateHandle.get<String>("studentUuid")?.takeIf { it.isNotBlank() }

    private val _uiState = MutableStateFlow(
        ParentMentoringUiState(selectedChildUuid = initialChildUuid),
    )
    val uiState: StateFlow<ParentMentoringUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        loadChildren()
        loadMentoring(_uiState.value.selectedChildUuid)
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
                    if (!resolvedSelected.isNullOrBlank()) {
                        loadChildCertification(resolvedSelected)
                    }
                }
            }
        }
    }

    fun selectChild(childUuid: String?) {
        _uiState.update {
            it.copy(
                selectedChildUuid = childUuid,
                activeAssignment = if (childUuid.isNullOrBlank()) null else it.activeAssignment,
                certification = if (childUuid.isNullOrBlank()) null else it.certification,
            )
        }
        loadMentoring(childUuid)
    }

    private fun loadMentoring(childUuid: String?) {
        if (childUuid.isNullOrBlank()) {
            viewModelScope.launch {
                busiAndMentorRepository.getParentMentoring().collect { result ->
                    when (result) {
                        is NetworkResult.Loading -> {
                            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                        }
                        is NetworkResult.Success -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    activeAssignment = null,
                                    logs = result.data,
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
            loadChildCertification(childUuid)
            viewModelScope.launch {
                busiAndMentorRepository.getParentChildMentoring(childUuid).collect { result ->
                    when (result) {
                        is NetworkResult.Loading -> {
                            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                        }
                        is NetworkResult.Success -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    activeAssignment = result.data.assignment,
                                    logs = result.data.logs,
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

    private fun loadChildCertification(childUuid: String) {
        viewModelScope.launch {
            busiAndMentorRepository.getParentChildIslamicCertification(childUuid).collect { result ->
                if (result is NetworkResult.Success) {
                    _uiState.update { it.copy(certification = result.data) }
                }
            }
        }
    }
}

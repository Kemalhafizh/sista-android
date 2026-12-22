package com.sultanagung1.sista.ui.parent

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.ParentChildGraduationDocumentItemDto
import com.sultanagung1.sista.data.model.ParentChildItem
import com.sultanagung1.sista.data.repository.GraduationDocumentRepository
import com.sultanagung1.sista.data.repository.ParentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ParentGraduationDocumentsUiState(
    val isLoading: Boolean = true,
    val children: List<ParentChildItem> = emptyList(),
    val selectedChildUuid: String? = null,
    val items: List<ParentChildGraduationDocumentItemDto> = emptyList(),
    val errorMessage: String? = null,
    val linkCopied: Boolean = false,
)

@HiltViewModel
class ParentGraduationDocumentsViewModel @Inject constructor(
    private val graduationDocumentRepository: GraduationDocumentRepository,
    private val parentRepository: ParentRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val initialChildUuid: String? =
        savedStateHandle.get<String>("studentUuid")?.takeIf { it.isNotBlank() }

    private val _uiState = MutableStateFlow(
        ParentGraduationDocumentsUiState(selectedChildUuid = initialChildUuid),
    )
    val uiState: StateFlow<ParentGraduationDocumentsUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        loadChildren()
        loadDocuments(_uiState.value.selectedChildUuid)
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
        loadDocuments(childUuid)
    }

    fun notifyLinkCopied() {
        _uiState.update { it.copy(linkCopied = true) }
    }

    fun dismissLinkCopied() {
        _uiState.update { it.copy(linkCopied = false) }
    }

    private fun loadDocuments(childUuid: String?) {
        if (childUuid.isNullOrBlank()) {
            viewModelScope.launch {
                graduationDocumentRepository.getParentGraduationDocuments().collect { result ->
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
                graduationDocumentRepository.getParentChildGraduationDocument(childUuid).collect { result ->
                    when (result) {
                        is NetworkResult.Loading -> {
                            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                        }
                        is NetworkResult.Success -> {
                            val payload = result.data
                            val doc = payload.document
                            val item = ParentChildGraduationDocumentItemDto(
                                studentId = payload.studentId ?: doc?.studentId ?: 0L,
                                studentName = childMeta?.name?.takeIf { it.isNotBlank() }
                                    ?: doc?.studentName?.takeIf { it.isNotBlank() }
                                    ?: "",
                                nis = childMeta?.nis ?: doc?.nis,
                                classroomName = childMeta?.classroom ?: doc?.classroomName,
                                document = doc,
                                legalizations = payload.legalizations,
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

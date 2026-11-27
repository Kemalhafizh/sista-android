package com.sultanagung1.sista.ui.parent

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.DownloadedDocument
import com.sultanagung1.sista.data.model.ParentChildItem
import com.sultanagung1.sista.data.model.StudentLeaveItem
import com.sultanagung1.sista.data.model.UploadFilePayload
import com.sultanagung1.sista.data.repository.ParentRepository
import com.sultanagung1.sista.data.repository.StudentLeaveRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ParentLeaveFeedback {
    SubmittedPending,
    SubmittedAutoApproved,
    Cancelled,
}

data class ParentLeaveRequestsUiState(
    val isLoading: Boolean = true,
    val children: List<ParentChildItem> = emptyList(),
    val selectedChildUuid: String? = null,
    val requests: List<StudentLeaveItem> = emptyList(),
    val errorMessage: String? = null,
    val isSubmitting: Boolean = false,
    val submitErrorMessage: String? = null,
    val feedback: ParentLeaveFeedback? = null,
    val cancellingKey: String? = null,
    val loadingAttachmentKey: String? = null,
    val previewDocument: DownloadedDocument? = null,
)

@HiltViewModel
class ParentLeaveRequestsViewModel @Inject constructor(
    private val leaveRepository: StudentLeaveRepository,
    private val parentRepository: ParentRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val initialChildUuid: String? = savedStateHandle.get<String>("studentUuid")?.takeIf { it.isNotBlank() }

    private val _uiState = MutableStateFlow(
        ParentLeaveRequestsUiState(selectedChildUuid = initialChildUuid)
    )
    val uiState: StateFlow<ParentLeaveRequestsUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        loadChildren()
        loadLeaveRequests()
    }

    private fun loadChildren() {
        viewModelScope.launch {
            parentRepository.getChildren().collect { result ->
                if (result is NetworkResult.Success) {
                    _uiState.update { state ->
                        val children = result.data
                        val resolvedSelected = state.selectedChildUuid
                            ?.takeIf { uuid -> children.any { it.uuid == uuid } }
                            ?: children.firstOrNull()?.uuid
                        state.copy(children = children, selectedChildUuid = resolvedSelected)
                    }
                }
            }
        }
    }

    fun loadLeaveRequests() {
        viewModelScope.launch {
            leaveRepository.getParentLeaveRequests().collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update {
                        it.copy(isLoading = true, errorMessage = null)
                    }
                    is NetworkResult.Success -> _uiState.update {
                        it.copy(isLoading = false, requests = result.data, errorMessage = null)
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun selectChild(uuid: String?) {
        _uiState.update { it.copy(selectedChildUuid = uuid) }
    }

    fun submit(
        studentUuid: String,
        type: String,
        startDate: String,
        endDate: String?,
        reason: String,
        attachment: UploadFilePayload?,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            leaveRepository.submitParentLeaveRequest(
                studentUuid = studentUuid,
                studentId = null,
                type = type,
                startDate = startDate,
                endDate = endDate,
                reason = reason,
                attachment = attachment,
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update {
                        it.copy(isSubmitting = true, submitErrorMessage = null, feedback = null)
                    }
                    is NetworkResult.Success -> {
                        val auto = result.data.autoApproved || result.data.status.equals("auto_approved", ignoreCase = true)
                        _uiState.update { state ->
                            state.copy(
                                isSubmitting = false,
                                submitErrorMessage = null,
                                feedback = if (auto) ParentLeaveFeedback.SubmittedAutoApproved else ParentLeaveFeedback.SubmittedPending,
                                requests = listOf(result.data) + state.requests.filterNot { it.id == result.data.id && result.data.id > 0L },
                            )
                        }
                        onSuccess()
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(isSubmitting = false, submitErrorMessage = result.message)
                    }
                }
            }
        }
    }

    fun cancelRequest(item: StudentLeaveItem) {
        val key = item.uuid.ifBlank { item.id.toString() }
        if (key.isBlank()) return
        viewModelScope.launch {
            leaveRepository.cancelParentLeaveRequest(key).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update {
                        it.copy(cancellingKey = key, errorMessage = null, feedback = null)
                    }
                    is NetworkResult.Success -> _uiState.update { state ->
                        state.copy(
                            cancellingKey = null,
                            feedback = ParentLeaveFeedback.Cancelled,
                            requests = state.requests.map { existing ->
                                val existingKey = existing.uuid.ifBlank { existing.id.toString() }
                                if (existingKey == key) result.data else existing
                            },
                        )
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(cancellingKey = null, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun openAttachment(item: StudentLeaveItem) {
        val key = item.uuid.ifBlank { item.id.toString() }
        if (key.isBlank()) return
        viewModelScope.launch {
            leaveRepository.downloadAttachment(key).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update {
                        it.copy(loadingAttachmentKey = key, errorMessage = null)
                    }
                    is NetworkResult.Success -> _uiState.update {
                        it.copy(loadingAttachmentKey = null, previewDocument = result.data)
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(loadingAttachmentKey = null, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun dismissPreview() {
        _uiState.update { it.copy(previewDocument = null) }
    }

    fun clearSubmitError() {
        _uiState.update { it.copy(submitErrorMessage = null) }
    }
}

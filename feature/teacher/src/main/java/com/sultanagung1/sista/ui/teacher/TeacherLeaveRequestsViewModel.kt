package com.sultanagung1.sista.ui.teacher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.DownloadedDocument
import com.sultanagung1.sista.data.model.StudentLeaveItem
import com.sultanagung1.sista.data.repository.StudentLeaveRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LeaveDecisionMode {
    Approve,
    Reject,
    Revoke,
}

enum class TeacherLeaveFeedback {
    Approved,
    Rejected,
    Revoked,
}

data class TeacherLeaveRequestsUiState(
    val isLoading: Boolean = true,
    val statusFilter: String = "",
    val requests: List<StudentLeaveItem> = emptyList(),
    val errorMessage: String? = null,
    val isSubmittingDecision: Boolean = false,
    val decisionErrorMessage: String? = null,
    val feedback: TeacherLeaveFeedback? = null,
    val loadingAttachmentKey: String? = null,
    val previewDocument: DownloadedDocument? = null,
)

@HiltViewModel
class TeacherLeaveRequestsViewModel @Inject constructor(
    private val repository: StudentLeaveRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TeacherLeaveRequestsUiState())
    val uiState: StateFlow<TeacherLeaveRequestsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun selectStatusFilter(status: String) {
        if (_uiState.value.statusFilter == status && !_uiState.value.isLoading) return
        _uiState.update { it.copy(statusFilter = status, feedback = null) }
        load(status)
    }

    fun load(status: String = _uiState.value.statusFilter) {
        viewModelScope.launch {
            repository.getTeacherLeaveRequests(status.takeIf { it.isNotBlank() }).collect { result ->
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

    fun submitDecision(
        item: StudentLeaveItem,
        mode: LeaveDecisionMode,
        decisionNotes: String,
        onSuccess: () -> Unit,
    ) {
        val key = item.uuid.ifBlank { item.id.toString() }
        if (key.isBlank()) return
        viewModelScope.launch {
            val flow = when (mode) {
                LeaveDecisionMode.Approve -> repository.approveLeaveRequest(key, decisionNotes)
                LeaveDecisionMode.Reject -> repository.rejectLeaveRequest(key, decisionNotes)
                LeaveDecisionMode.Revoke -> repository.revokeLeaveRequest(key, decisionNotes)
            }
            flow.collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update {
                        it.copy(isSubmittingDecision = true, decisionErrorMessage = null, feedback = null)
                    }
                    is NetworkResult.Success -> {
                        val updatedItem = result.data
                        val feedback = when (mode) {
                            LeaveDecisionMode.Approve -> TeacherLeaveFeedback.Approved
                            LeaveDecisionMode.Reject -> TeacherLeaveFeedback.Rejected
                            LeaveDecisionMode.Revoke -> TeacherLeaveFeedback.Revoked
                        }
                        _uiState.update { state ->
                            val filter = state.statusFilter
                            val updatedList = state.requests.mapNotNull { existing ->
                                val existingKey = existing.uuid.ifBlank { existing.id.toString() }
                                if (existingKey != key) existing
                                else if (filter.isBlank() || updatedItem.status.equals(filter, ignoreCase = true)) updatedItem
                                else null
                            }
                            state.copy(
                                isSubmittingDecision = false,
                                decisionErrorMessage = null,
                                feedback = feedback,
                                requests = updatedList,
                            )
                        }
                        onSuccess()
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(isSubmittingDecision = false, decisionErrorMessage = result.message)
                    }
                }
            }
        }
    }

    fun openAttachment(item: StudentLeaveItem) {
        val key = item.uuid.ifBlank { item.id.toString() }
        if (key.isBlank()) return
        viewModelScope.launch {
            repository.downloadAttachment(key).collect { result ->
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

    fun clearDecisionError() {
        _uiState.update { it.copy(decisionErrorMessage = null) }
    }
}

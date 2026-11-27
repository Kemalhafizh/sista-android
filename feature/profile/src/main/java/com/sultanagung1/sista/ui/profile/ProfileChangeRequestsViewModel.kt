package com.sultanagung1.sista.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.DownloadedDocument
import com.sultanagung1.sista.data.model.ProfileChangeRequestItem
import com.sultanagung1.sista.data.model.ProfileChangeTarget
import com.sultanagung1.sista.data.model.UploadFilePayload
import com.sultanagung1.sista.data.repository.ProfileChangeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileChangeRequestsUiState(
    val isLoading: Boolean = true,
    val targets: List<ProfileChangeTarget> = emptyList(),
    val requests: List<ProfileChangeRequestItem> = emptyList(),
    val errorMessage: String? = null,
    val isSubmitting: Boolean = false,
    val submitErrorMessage: String? = null,
    val actionSuccessKind: ProfileChangeFeedback? = null,
    val cancellingKey: String? = null,
    val loadingEvidenceKey: String? = null,
    val previewDocument: DownloadedDocument? = null,
)

enum class ProfileChangeFeedback {
    Submitted,
    Cancelled,
}

@HiltViewModel
class ProfileChangeRequestsViewModel @Inject constructor(
    private val repository: ProfileChangeRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileChangeRequestsUiState())
    val uiState: StateFlow<ProfileChangeRequestsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            repository.getProfileChangeRequests().collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update {
                        it.copy(isLoading = true, errorMessage = null)
                    }
                    is NetworkResult.Success -> _uiState.update {
                        it.copy(
                            isLoading = false,
                            targets = result.data.targets,
                            requests = result.data.requests,
                            errorMessage = null,
                        )
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun submit(
        targetType: String,
        targetId: Long?,
        fieldName: String,
        newValue: String,
        reason: String?,
        evidence: UploadFilePayload,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.submitProfileChangeRequest(
                targetType = targetType,
                targetId = targetId,
                fieldName = fieldName,
                newValue = newValue,
                reason = reason,
                evidence = evidence,
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update {
                        it.copy(isSubmitting = true, submitErrorMessage = null, actionSuccessKind = null)
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { state ->
                            state.copy(
                                isSubmitting = false,
                                submitErrorMessage = null,
                                actionSuccessKind = ProfileChangeFeedback.Submitted,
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

    fun cancelRequest(item: ProfileChangeRequestItem) {
        val key = item.uuid.ifBlank { item.id.toString() }
        if (key.isBlank()) return
        viewModelScope.launch {
            repository.cancelProfileChangeRequest(key).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update {
                        it.copy(cancellingKey = key, errorMessage = null, actionSuccessKind = null)
                    }
                    is NetworkResult.Success -> _uiState.update { state ->
                        state.copy(
                            cancellingKey = null,
                            actionSuccessKind = ProfileChangeFeedback.Cancelled,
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

    fun openEvidence(item: ProfileChangeRequestItem) {
        val key = item.uuid.ifBlank { item.id.toString() }
        if (key.isBlank()) return
        viewModelScope.launch {
            repository.downloadEvidence(key).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update {
                        it.copy(loadingEvidenceKey = key, errorMessage = null)
                    }
                    is NetworkResult.Success -> _uiState.update {
                        it.copy(loadingEvidenceKey = null, previewDocument = result.data)
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(loadingEvidenceKey = null, errorMessage = result.message)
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

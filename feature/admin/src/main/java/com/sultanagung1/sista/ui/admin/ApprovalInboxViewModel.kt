package com.sultanagung1.sista.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.PendingApprovalItem
import com.sultanagung1.sista.data.repository.AdminRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ApprovalInboxUiState(
    val isLoading: Boolean = true,
    val items: List<PendingApprovalItem> = emptyList(),
    val errorMessage: String? = null,
    val processingId: Long? = null,
    val outcome: ApprovalOutcome? = null,
)

@HiltViewModel
class ApprovalInboxViewModel @Inject constructor(
    private val adminRepository: AdminRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ApprovalInboxUiState())
    val uiState: StateFlow<ApprovalInboxUiState> = _uiState.asStateFlow()

    init {
        loadInbox()
    }

    fun loadInbox() {
        viewModelScope.launch {
            adminRepository.getPendingApprovals().collect { result ->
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
    }

    fun decide(id: Long, action: String, notes: String? = null) {
        if (_uiState.value.processingId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(processingId = id, outcome = null) }
            adminRepository.processApproval(id.toString(), action, notes).collect { result ->
                when (result) {
                    is NetworkResult.Success -> {
                        _uiState.update { state ->
                            state.copy(
                                processingId = null,
                                items = state.items.filterNot { it.id == id },
                                outcome = ApprovalOutcome(result.data, succeeded = true),
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                processingId = null,
                                outcome = ApprovalOutcome(result.message, succeeded = false),
                            )
                        }
                        loadInbox()
                    }
                    is NetworkResult.Loading -> Unit
                }
            }
        }
    }

    fun dismissOutcome() {
        _uiState.update { it.copy(outcome = null) }
    }
}

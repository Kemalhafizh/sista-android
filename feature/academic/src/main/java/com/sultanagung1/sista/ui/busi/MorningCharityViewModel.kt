package com.sultanagung1.sista.ui.busi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.data.model.MorningCharityCollectionDto
import com.sultanagung1.sista.data.model.MorningCharityRecapDto
import com.sultanagung1.sista.data.model.SubmitMorningCharityRequest
import com.sultanagung1.sista.data.repository.BusiAndMentorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class MorningCharityFeedback {
    Submitted,
    Verified,
    Rejected,
}

data class MorningCharityUiState(
    val isLoadingCollections: Boolean = true,
    val selectedStatus: String? = null,
    val currentUserId: Long? = null,
    val canVerifyMorningCharity: Boolean = false,
    val collections: List<MorningCharityCollectionDto> = emptyList(),
    val errorMessage: String? = null,
    val isLoadingRecap: Boolean = false,
    val recap: MorningCharityRecapDto? = null,
    val recapErrorMessage: String? = null,
    val isMutating: Boolean = false,
    val actionErrorMessage: String? = null,
    val feedback: MorningCharityFeedback? = null,
) {
    val isLoading: Boolean
        get() = isLoadingCollections || isLoadingRecap
}

@HiltViewModel
class MorningCharityViewModel @Inject constructor(
    private val repository: BusiAndMentorRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MorningCharityUiState())
    val uiState: StateFlow<MorningCharityUiState> = _uiState.asStateFlow()

    init {
        observeCurrentUserId()
        loadAll()
    }

    private fun observeCurrentUserId() {
        viewModelScope.launch {
            sessionManager.userIdFlow.collect { rawId ->
                _uiState.update { it.copy(currentUserId = rawId?.trim()?.toLongOrNull()) }
            }
        }
    }

    fun loadAll() {
        loadPermissions()
        loadCollections()
        loadRecap()
    }

    private fun loadPermissions() {
        viewModelScope.launch {
            repository.getBusiDailyBoard().collect { result ->
                if (result is NetworkResult.Success) {
                    _uiState.update {
                        it.copy(canVerifyMorningCharity = result.data.permissions.canVerifyMorningCharity)
                    }
                }
            }
        }
    }

    fun selectStatusFilter(status: String?) {
        _uiState.update { it.copy(selectedStatus = status) }
        loadCollections(status = status)
    }

    fun loadCollections(status: String? = _uiState.value.selectedStatus) {
        viewModelScope.launch {
            repository.getMorningCharities(status = status).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoadingCollections = true, errorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoadingCollections = false,
                                collections = result.data,
                                errorMessage = null,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoadingCollections = false,
                                errorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun loadRecap(year: Int? = null, month: Int? = null) {
        viewModelScope.launch {
            repository.getMorningCharityRecap(year = year, month = month).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoadingRecap = true, recapErrorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoadingRecap = false,
                                recap = result.data,
                                recapErrorMessage = null,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoadingRecap = false,
                                recapErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun submitMorningCharity(
        classroomId: Long,
        amount: Double,
        charityCampaignId: Long?,
        notes: String?,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val request = SubmitMorningCharityRequest(
                classroomId = classroomId,
                amount = amount,
                charityCampaignId = charityCampaignId?.takeIf { it > 0L },
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
            )
            repository.submitMorningCharity(request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { it.copy(isMutating = false, feedback = MorningCharityFeedback.Submitted) }
                        onSuccess()
                        loadCollections()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update { it.copy(isMutating = false, actionErrorMessage = result.message) }
                    }
                }
            }
        }
    }

    fun verifyMorningCharity(collectionKey: String, notes: String? = null) {
        viewModelScope.launch {
            repository.verifyMorningCharity(
                collectionKey = collectionKey,
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { it.copy(isMutating = false, feedback = MorningCharityFeedback.Verified) }
                        loadCollections()
                        loadRecap()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update { it.copy(isMutating = false, actionErrorMessage = result.message) }
                    }
                }
            }
        }
    }

    fun rejectMorningCharity(collectionKey: String, reason: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.rejectMorningCharity(collectionKey = collectionKey, reason = reason.trim()).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { it.copy(isMutating = false, feedback = MorningCharityFeedback.Rejected) }
                        onSuccess()
                        loadCollections()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update { it.copy(isMutating = false, actionErrorMessage = result.message) }
                    }
                }
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(actionErrorMessage = null, feedback = null) }
    }

    companion object {
        fun canVerifyOrReject(
            item: MorningCharityCollectionDto,
            canVerifyMorningCharity: Boolean,
            currentUserId: Long?,
        ): Boolean {
            if (!canVerifyMorningCharity) return false
            if (item.status != "submitted") return false
            if (item.collectedBy != null && currentUserId != null && item.collectedBy == currentUserId) return false
            return true
        }
    }
}

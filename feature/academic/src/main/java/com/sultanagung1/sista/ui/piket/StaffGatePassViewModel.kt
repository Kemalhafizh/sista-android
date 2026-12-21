package com.sultanagung1.sista.ui.piket

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.data.model.CreateGatePassRequest
import com.sultanagung1.sista.data.model.DutyBoardPermissionsDto
import com.sultanagung1.sista.data.model.RecordMorningTardyRequest
import com.sultanagung1.sista.data.model.StudentGatePassDto
import com.sultanagung1.sista.data.model.TardyRecordResultDto
import com.sultanagung1.sista.data.repository.DutyAndGatePassRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class StaffGatePassFeedback {
    Created,
    Approved,
    Rejected,
    ExitVerified,
    ReturnVerified,
    TardyRecorded,
}

data class StaffGatePassUiState(
    val isLoading: Boolean = true,
    val currentUserId: Long? = null,
    val permissions: DutyBoardPermissionsDto = DutyBoardPermissionsDto(),
    val selectedStatusFilter: String? = null,
    val selectedTypeFilter: String? = null,
    val passes: List<StudentGatePassDto> = emptyList(),
    val morningTardies: List<StudentGatePassDto> = emptyList(),
    val errorMessage: String? = null,
    val isMutating: Boolean = false,
    val actionErrorMessage: String? = null,
    val feedback: StaffGatePassFeedback? = null,
    val lastTardyResult: TardyRecordResultDto? = null,
)

@HiltViewModel
class StaffGatePassViewModel @Inject constructor(
    private val repository: DutyAndGatePassRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StaffGatePassUiState())
    val uiState: StateFlow<StaffGatePassUiState> = _uiState.asStateFlow()

    init {
        observeCurrentUserId()
        refreshAll()
    }

    private fun observeCurrentUserId() {
        viewModelScope.launch {
            sessionManager.userIdFlow.collect { rawId ->
                _uiState.update { it.copy(currentUserId = rawId?.trim()?.toLongOrNull()) }
            }
        }
    }

    fun refreshAll() {
        loadPermissionsAndTardies()
        loadPasses()
    }

    private fun loadPermissionsAndTardies() {
        viewModelScope.launch {
            repository.getDutyBoard().collect { result ->
                if (result is NetworkResult.Success) {
                    _uiState.update {
                        it.copy(
                            permissions = result.data.permissions,
                            morningTardies = result.data.morningTardies,
                        )
                    }
                }
            }
        }
    }

    fun setStatusFilter(status: String?) {
        _uiState.update { it.copy(selectedStatusFilter = status) }
        loadPasses(status = status, passType = _uiState.value.selectedTypeFilter)
    }

    fun setTypeFilter(passType: String?) {
        _uiState.update { it.copy(selectedTypeFilter = passType) }
        loadPasses(status = _uiState.value.selectedStatusFilter, passType = passType)
    }

    fun loadPasses(
        status: String? = _uiState.value.selectedStatusFilter,
        passType: String? = _uiState.value.selectedTypeFilter,
    ) {
        viewModelScope.launch {
            repository.getStaffGatePasses(status = status, passType = passType).collect { result ->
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

    fun createGatePass(
        studentIdentifier: String,
        passType: String,
        reason: String,
        destination: String?,
        pickupPersonName: String?,
        pickupPersonRelation: String?,
        onSuccess: () -> Unit = {},
    ) {
        if (_uiState.value.isMutating) return
        val trimmedId = studentIdentifier.trim()
        val numericId = trimmedId.toLongOrNull()
        val request = CreateGatePassRequest(
            studentId = numericId,
            studentUuid = if (numericId == null && trimmedId.isNotBlank()) trimmedId else null,
            passType = passType,
            reason = reason.trim(),
            destination = destination?.trim()?.takeIf { it.isNotBlank() },
            pickupPersonName = pickupPersonName?.trim()?.takeIf { it.isNotBlank() },
            pickupPersonRelation = pickupPersonRelation?.trim()?.takeIf { it.isNotBlank() },
        )

        viewModelScope.launch {
            repository.createGatePass(request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = null,
                                feedback = StaffGatePassFeedback.Created,
                            )
                        }
                        onSuccess()
                        refreshAll()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun approveGatePass(passKey: String, notes: String? = null) {
        if (_uiState.value.isMutating) return
        viewModelScope.launch {
            repository.approveGatePass(passKey, notes?.trim()?.takeIf { it.isNotBlank() }).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = null,
                                feedback = StaffGatePassFeedback.Approved,
                            )
                        }
                        refreshAll()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun rejectGatePass(passKey: String, reason: String, onSuccess: () -> Unit = {}) {
        if (_uiState.value.isMutating) return
        viewModelScope.launch {
            repository.rejectGatePass(passKey, reason.trim()).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = null,
                                feedback = StaffGatePassFeedback.Rejected,
                            )
                        }
                        onSuccess()
                        refreshAll()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun verifyGateExit(rawQrPayload: String, notes: String? = null) {
        if (_uiState.value.isMutating) return
        val token = extractGatePassToken(rawQrPayload)
        if (token.isBlank()) return

        viewModelScope.launch {
            repository.verifyGateExit(token, notes?.trim()?.takeIf { it.isNotBlank() }).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = null,
                                feedback = StaffGatePassFeedback.ExitVerified,
                            )
                        }
                        refreshAll()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun verifyGateReturn(rawQrPayload: String, notes: String? = null) {
        if (_uiState.value.isMutating) return
        val token = extractGatePassToken(rawQrPayload)
        if (token.isBlank()) return

        viewModelScope.launch {
            repository.verifyGateReturn(token, notes?.trim()?.takeIf { it.isNotBlank() }).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = null,
                                feedback = StaffGatePassFeedback.ReturnVerified,
                            )
                        }
                        refreshAll()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun recordMorningTardy(
        studentIdentifier: String,
        lateMinutes: Int,
        reason: String?,
        onSuccess: () -> Unit = {},
    ) {
        if (_uiState.value.isMutating) return
        val trimmedId = studentIdentifier.trim()
        val numericId = trimmedId.toLongOrNull()
        val request = RecordMorningTardyRequest(
            studentId = numericId,
            studentUuid = if (numericId == null && trimmedId.isNotBlank()) trimmedId else null,
            lateMinutes = lateMinutes.coerceIn(1, 360),
            reason = reason?.trim()?.takeIf { it.isNotBlank() },
        )

        viewModelScope.launch {
            repository.recordMorningTardy(request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = null,
                                feedback = StaffGatePassFeedback.TardyRecorded,
                                lastTardyResult = result.data,
                            )
                        }
                        onSuccess()
                        refreshAll()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun dismissFeedback() {
        _uiState.update { it.copy(actionErrorMessage = null, feedback = null) }
    }

    companion object {
        private val TOKEN_PATTERN = Regex("""GP-[A-Za-z0-9_-]+""", RegexOption.IGNORE_CASE)

        fun extractGatePassToken(rawPayload: String): String {
            val trimmed = rawPayload.trim()
            if (trimmed.isEmpty()) return ""
            return TOKEN_PATTERN.find(trimmed)?.value?.uppercase() ?: trimmed
        }
    }
}

package com.sultanagung1.sista.ui.piket

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.data.model.AssignSubstitutionRequest
import com.sultanagung1.sista.data.model.DutyBoardDataDto
import com.sultanagung1.sista.data.model.MonthlyInvalRecapDto
import com.sultanagung1.sista.data.model.SaveDailyDutyLogRequest
import com.sultanagung1.sista.data.repository.DutyAndGatePassRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class DutyBoardFeedback {
    SubstitutionAssigned,
    SubstitutionCancelled,
    DailyLogSaved,
    DailyLogSubmitted,
    DailyLogReviewed,
}

data class DutyBoardUiState(
    val isLoading: Boolean = true,
    val selectedDate: String? = null,
    val currentUserId: Long? = null,
    val board: DutyBoardDataDto? = null,
    val errorMessage: String? = null,
    val isLoadingRecap: Boolean = false,
    val monthlyRecap: MonthlyInvalRecapDto? = null,
    val recapErrorMessage: String? = null,
    val isMutating: Boolean = false,
    val actionErrorMessage: String? = null,
    val feedback: DutyBoardFeedback? = null,
)

@HiltViewModel
class DutyBoardViewModel @Inject constructor(
    private val repository: DutyAndGatePassRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DutyBoardUiState())
    val uiState: StateFlow<DutyBoardUiState> = _uiState.asStateFlow()

    init {
        observeCurrentUserId()
        loadBoard()
        loadMonthlyRecap()
    }

    private fun observeCurrentUserId() {
        viewModelScope.launch {
            sessionManager.userIdFlow.collect { rawId ->
                _uiState.update { it.copy(currentUserId = rawId?.trim()?.toLongOrNull()) }
            }
        }
    }

    fun loadBoard(date: String? = _uiState.value.selectedDate) {
        viewModelScope.launch {
            repository.getDutyBoard(date = date).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                selectedDate = result.data.date.takeIf { d -> d.isNotBlank() } ?: date,
                                board = result.data,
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

    fun loadMonthlyRecap(year: Int? = null, month: Int? = null) {
        viewModelScope.launch {
            repository.getMonthlyInvalRecap(year = year, month = month).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoadingRecap = true, recapErrorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoadingRecap = false,
                                monthlyRecap = result.data,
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

    fun assignSubstitution(
        scheduleId: Long,
        mode: String,
        substituteTeacherId: Long?,
        leaveRequestId: Long?,
        taskInstruction: String?,
        notes: String?,
        onSuccess: () -> Unit = {},
    ) {
        val dutyDate = _uiState.value.board?.date?.takeIf { it.isNotBlank() }
            ?: _uiState.value.selectedDate
            ?: return
        if (_uiState.value.isMutating) return

        val request = AssignSubstitutionRequest(
            dutyDate = dutyDate,
            scheduleId = scheduleId,
            mode = mode,
            substituteTeacherId = substituteTeacherId,
            leaveRequestId = leaveRequestId,
            taskInstruction = taskInstruction?.trim()?.takeIf { it.isNotBlank() },
            honorEligible = mode == "inval_teacher",
            notes = notes?.trim()?.takeIf { it.isNotBlank() },
        )

        viewModelScope.launch {
            repository.assignSubstitution(request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = null,
                                feedback = DutyBoardFeedback.SubstitutionAssigned,
                            )
                        }
                        onSuccess()
                        loadBoard(dutyDate)
                        loadMonthlyRecap()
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

    fun cancelSubstitution(substitutionKey: String, reason: String?) {
        if (_uiState.value.isMutating) return
        viewModelScope.launch {
            repository.cancelSubstitution(
                substitutionKey = substitutionKey,
                reason = reason?.trim()?.takeIf { it.isNotBlank() },
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = null,
                                feedback = DutyBoardFeedback.SubstitutionCancelled,
                            )
                        }
                        loadBoard()
                        loadMonthlyRecap()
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

    fun saveDailyLog(
        summaryNotes: String,
        incidentsNotes: String,
        guestCount: Int?,
        emptyClassCount: Int?,
    ) {
        val dutyDate = _uiState.value.board?.date?.takeIf { it.isNotBlank() }
            ?: _uiState.value.selectedDate
            ?: return
        if (_uiState.value.isMutating) return

        val request = SaveDailyDutyLogRequest(
            dutyDate = dutyDate,
            summaryNotes = summaryNotes.trim().takeIf { it.isNotBlank() },
            incidentsNotes = incidentsNotes.trim().takeIf { it.isNotBlank() },
            guestCount = guestCount,
            emptyClassCount = emptyClassCount,
        )

        viewModelScope.launch {
            repository.saveDailyDutyLog(request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = null,
                                feedback = DutyBoardFeedback.DailyLogSaved,
                            )
                        }
                        loadBoard(dutyDate)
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

    fun submitDailyLog(logKey: String) {
        if (_uiState.value.isMutating) return
        viewModelScope.launch {
            repository.submitDailyDutyLog(logKey).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = null,
                                feedback = DutyBoardFeedback.DailyLogSubmitted,
                            )
                        }
                        loadBoard()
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

    fun reviewDailyLog(logKey: String, reviewNotes: String?) {
        if (_uiState.value.isMutating) return
        viewModelScope.launch {
            repository.reviewDailyDutyLog(
                logKey = logKey,
                reviewNotes = reviewNotes?.trim()?.takeIf { it.isNotBlank() },
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                actionErrorMessage = null,
                                feedback = DutyBoardFeedback.DailyLogReviewed,
                            )
                        }
                        loadBoard()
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

    fun dismissBanner() {
        _uiState.update { it.copy(actionErrorMessage = null, feedback = null) }
    }
}

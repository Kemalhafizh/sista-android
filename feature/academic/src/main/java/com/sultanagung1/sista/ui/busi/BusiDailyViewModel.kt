package com.sultanagung1.sista.ui.busi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.data.model.BusiDailyBoardDto
import com.sultanagung1.sista.data.model.BusiExceptionInput
import com.sultanagung1.sista.data.model.IslamicCertificationDto
import com.sultanagung1.sista.data.model.RecordBusiDailyRequest
import com.sultanagung1.sista.data.model.UpsertIslamicCertificationRequest
import com.sultanagung1.sista.data.repository.BusiAndMentorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class BusiDailyFeedback {
    DailyRecorded,
    CertificationSaved,
    CertificationVerified,
}

data class BusiDailyUiState(
    val isLoadingBoard: Boolean = true,
    val selectedDate: String? = null,
    val selectedActivityType: String? = null,
    val currentUserId: Long? = null,
    val board: BusiDailyBoardDto? = null,
    val boardErrorMessage: String? = null,
    val isLoadingCertifications: Boolean = true,
    val certifications: List<IslamicCertificationDto> = emptyList(),
    val certificationsErrorMessage: String? = null,
    val isMutating: Boolean = false,
    val actionErrorMessage: String? = null,
    val feedback: BusiDailyFeedback? = null,
) {
    val isLoading: Boolean
        get() = isLoadingBoard || isLoadingCertifications
}

@HiltViewModel
class BusiDailyViewModel @Inject constructor(
    private val repository: BusiAndMentorRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BusiDailyUiState())
    val uiState: StateFlow<BusiDailyUiState> = _uiState.asStateFlow()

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
        loadBoard()
        loadCertifications()
    }

    fun selectActivityFilter(activityType: String?) {
        _uiState.update { it.copy(selectedActivityType = activityType) }
        loadBoard(activityType = activityType)
    }

    fun loadBoard(
        date: String? = _uiState.value.selectedDate,
        activityType: String? = _uiState.value.selectedActivityType,
    ) {
        viewModelScope.launch {
            repository.getBusiDailyBoard(date = date, activityType = activityType).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoadingBoard = true, boardErrorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoadingBoard = false,
                                selectedDate = result.data.date.takeIf { d -> d.isNotBlank() } ?: date,
                                board = result.data,
                                boardErrorMessage = null,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoadingBoard = false,
                                boardErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun loadCertifications() {
        viewModelScope.launch {
            repository.getIslamicCertifications().collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoadingCertifications = true, certificationsErrorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoadingCertifications = false,
                                certifications = result.data,
                                certificationsErrorMessage = null,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoadingCertifications = false,
                                certificationsErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun recordDaily(
        classroomId: Long,
        activityType: String,
        surahName: String?,
        ayahRange: String?,
        notes: String?,
        exceptions: List<BusiExceptionInput>,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val request = RecordBusiDailyRequest(
                classroomId = classroomId,
                recordDate = _uiState.value.selectedDate,
                activityType = activityType,
                surahName = surahName?.trim()?.takeIf { it.isNotBlank() },
                ayahRange = ayahRange?.trim()?.takeIf { it.isNotBlank() },
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
                exceptions = exceptions,
            )
            repository.recordBusiDaily(request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { it.copy(isMutating = false, feedback = BusiDailyFeedback.DailyRecorded) }
                        onSuccess()
                        loadBoard()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update { it.copy(isMutating = false, actionErrorMessage = result.message) }
                    }
                }
            }
        }
    }

    fun upsertCertification(
        studentId: Long,
        tahfidzJuzAchieved: Double?,
        btaqPredicate: String?,
        ibadahPracticePredicate: String?,
        notes: String?,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val request = UpsertIslamicCertificationRequest(
                studentId = studentId,
                tahfidzJuzAchieved = tahfidzJuzAchieved,
                btaqPredicate = btaqPredicate?.takeIf { it.isNotBlank() },
                ibadahPracticePredicate = ibadahPracticePredicate?.takeIf { it.isNotBlank() },
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
            )
            repository.upsertIslamicCertification(request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { it.copy(isMutating = false, feedback = BusiDailyFeedback.CertificationSaved) }
                        onSuccess()
                        loadCertifications()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update { it.copy(isMutating = false, actionErrorMessage = result.message) }
                    }
                }
            }
        }
    }

    fun verifyCertification(certificationKey: String, certificateNumber: String? = null) {
        viewModelScope.launch {
            repository.verifyIslamicCertification(
                certificationKey = certificationKey,
                certificateNumber = certificateNumber?.trim()?.takeIf { it.isNotBlank() },
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { it.copy(isMutating = false, feedback = BusiDailyFeedback.CertificationVerified) }
                        loadCertifications()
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
        fun canVerifyCertification(
            cert: IslamicCertificationDto,
            canManageCertifications: Boolean,
            currentUserId: Long?,
        ): Boolean {
            if (!canManageCertifications) return false
            if (cert.status == "passed" || cert.status == "remedial") return false
            if (cert.btaqPredicate.isNullOrBlank() || cert.ibadahPracticePredicate.isNullOrBlank()) return false
            if (cert.examinerId != null && currentUserId != null && cert.examinerId == currentUserId) return false
            return true
        }
    }
}

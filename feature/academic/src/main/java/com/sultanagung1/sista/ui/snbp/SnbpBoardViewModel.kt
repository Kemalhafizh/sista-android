package com.sultanagung1.sista.ui.snbp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.data.model.GenerateSnbpBatchRequest
import com.sultanagung1.sista.data.model.SnbpBatchDto
import com.sultanagung1.sista.data.model.SnbpBoardDto
import com.sultanagung1.sista.data.model.SnbpPermissionsDto
import com.sultanagung1.sista.data.model.UniversityPlansBoardDto
import com.sultanagung1.sista.data.model.UpsertUniversityPlanRequest
import com.sultanagung1.sista.data.repository.SnbpAndUniversityPlanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SnbpBoardTab {
    Ranking,
    UniversityPlans,
}

enum class SnbpBoardFeedback {
    BatchGenerated,
    BatchSubmitted,
    BatchApproved,
    BatchPublished,
    OptOutRecorded,
    OptOutRecordedWithPromotion,
    PdssSynced,
    UniversityPlanSaved,
}

data class SnbpBoardUiState(
    val activeTab: SnbpBoardTab = SnbpBoardTab.Ranking,
    val isLoadingBoard: Boolean = true,
    val isLoadingPlans: Boolean = false,
    val board: SnbpBoardDto? = null,
    val plansBoard: UniversityPlansBoardDto? = null,
    val currentUserId: Long? = null,
    val selectedStatusFilter: String? = null,
    val selectedPathwayFilter: String? = null,
    val errorMessage: String? = null,
    val plansErrorMessage: String? = null,
    val isMutating: Boolean = false,
    val actionErrorMessage: String? = null,
    val feedback: SnbpBoardFeedback? = null,
    val promotedStudentName: String? = null,
)

@HiltViewModel
class SnbpBoardViewModel @Inject constructor(
    private val repository: SnbpAndUniversityPlanRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SnbpBoardUiState())
    val uiState: StateFlow<SnbpBoardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val uid = sessionManager.userIdFlow.first()?.toLongOrNull()
            _uiState.update { it.copy(currentUserId = uid) }
        }
        loadAll()
    }

    fun selectTab(tab: SnbpBoardTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == SnbpBoardTab.UniversityPlans && _uiState.value.plansBoard == null) {
            loadUniversityPlans()
        }
    }

    fun selectStatusFilter(status: String?) {
        _uiState.update { it.copy(selectedStatusFilter = status) }
        loadBoard()
    }

    fun selectPathwayFilter(pathway: String?) {
        _uiState.update { it.copy(selectedPathwayFilter = pathway) }
        loadUniversityPlans()
    }

    fun loadAll() {
        loadBoard()
        loadUniversityPlans()
    }

    fun loadBoard() {
        val statusFilter = _uiState.value.selectedStatusFilter
        viewModelScope.launch {
            repository.getSnbpBoard(eligibilityStatus = statusFilter).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoadingBoard = true, errorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoadingBoard = false,
                                board = result.data,
                                errorMessage = null,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoadingBoard = false,
                                errorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun loadUniversityPlans() {
        val pathwayFilter = _uiState.value.selectedPathwayFilter
        viewModelScope.launch {
            repository.getUniversityPlans(pathway = pathwayFilter).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoadingPlans = true, plansErrorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoadingPlans = false,
                                plansBoard = result.data,
                                plansErrorMessage = null,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoadingPlans = false,
                                plansErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun generateBatch(
        accreditationGrade: String,
        quotaPercent: Int?,
        notes: String?,
        onSuccess: () -> Unit = {},
    ) {
        val schoolYearId = _uiState.value.board?.schoolYear?.id?.takeIf { it > 0L }
        viewModelScope.launch {
            val request = GenerateSnbpBatchRequest(
                schoolYearId = schoolYearId,
                accreditationGrade = accreditationGrade,
                quotaPercent = quotaPercent,
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
            )
            repository.generateSnbpBatch(request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update {
                            it.copy(isMutating = true, actionErrorMessage = null, feedback = null, promotedStudentName = null)
                        }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(isMutating = false, feedback = SnbpBoardFeedback.BatchGenerated)
                        }
                        onSuccess()
                        loadBoard()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(isMutating = false, actionErrorMessage = result.message)
                        }
                    }
                }
            }
        }
    }

    fun submitBatch(batchKey: String, notes: String? = null) {
        viewModelScope.launch {
            repository.submitSnbpBatch(batchKey, notes?.trim()?.takeIf { it.isNotBlank() }).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { it.copy(isMutating = false, feedback = SnbpBoardFeedback.BatchSubmitted) }
                        loadBoard()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update { it.copy(isMutating = false, actionErrorMessage = result.message) }
                    }
                }
            }
        }
    }

    fun approveBatch(batchKey: String, remarks: String? = null) {
        viewModelScope.launch {
            repository.approveSnbpBatch(batchKey, remarks?.trim()?.takeIf { it.isNotBlank() }).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { it.copy(isMutating = false, feedback = SnbpBoardFeedback.BatchApproved) }
                        loadBoard()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update { it.copy(isMutating = false, actionErrorMessage = result.message) }
                    }
                }
            }
        }
    }

    fun publishBatch(batchKey: String) {
        viewModelScope.launch {
            repository.publishSnbpBatch(batchKey).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { it.copy(isMutating = false, feedback = SnbpBoardFeedback.BatchPublished) }
                        loadBoard()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update { it.copy(isMutating = false, actionErrorMessage = result.message) }
                    }
                }
            }
        }
    }

    fun recordOptOut(
        rankingKey: String,
        reason: String,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.recordSnbpOptOut(rankingKey, reason.trim()).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update {
                            it.copy(isMutating = true, actionErrorMessage = null, feedback = null, promotedStudentName = null)
                        }
                    }
                    is NetworkResult.Success -> {
                        val promoted = result.data.promoted
                        val promotedName = promoted?.studentName?.takeIf { it.isNotBlank() }
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                feedback = if (promoted != null && promotedName != null) {
                                    SnbpBoardFeedback.OptOutRecordedWithPromotion
                                } else {
                                    SnbpBoardFeedback.OptOutRecorded
                                },
                                promotedStudentName = promotedName,
                            )
                        }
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

    fun markPdssSynced(rankingKey: String) {
        viewModelScope.launch {
            repository.markPdssSynced(rankingKey).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { it.copy(isMutating = false, feedback = SnbpBoardFeedback.PdssSynced) }
                        loadBoard()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update { it.copy(isMutating = false, actionErrorMessage = result.message) }
                    }
                }
            }
        }
    }

    fun saveStaffUniversityPlan(
        studentId: Long,
        pathway: String,
        firstChoiceUniversity: String,
        firstChoiceMajor: String,
        secondChoiceUniversity: String?,
        secondChoiceMajor: String?,
        latestTryoutScore: Double?,
        admissionStatus: String,
        acceptedUniversity: String?,
        acceptedMajor: String?,
        counselorNotes: String?,
        onSuccess: () -> Unit = {},
    ) {
        val schoolYearId = _uiState.value.board?.schoolYear?.id?.takeIf { it > 0L }
            ?: _uiState.value.plansBoard?.analytics?.schoolYearId?.takeIf { it > 0L }
        viewModelScope.launch {
            val request = UpsertUniversityPlanRequest(
                studentId = studentId,
                schoolYearId = schoolYearId,
                pathway = pathway,
                firstChoiceUniversity = firstChoiceUniversity.trim(),
                firstChoiceMajor = firstChoiceMajor.trim(),
                secondChoiceUniversity = secondChoiceUniversity?.trim()?.takeIf { it.isNotBlank() },
                secondChoiceMajor = secondChoiceMajor?.trim()?.takeIf { it.isNotBlank() },
                latestTryoutScore = latestTryoutScore,
                admissionStatus = admissionStatus,
                acceptedUniversity = acceptedUniversity?.trim()?.takeIf { it.isNotBlank() },
                acceptedMajor = acceptedMajor?.trim()?.takeIf { it.isNotBlank() },
                counselorNotes = counselorNotes?.trim()?.takeIf { it.isNotBlank() },
            )
            repository.upsertStaffUniversityPlan(request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { it.copy(isMutating = false, feedback = SnbpBoardFeedback.UniversityPlanSaved) }
                        onSuccess()
                        loadUniversityPlans()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update { it.copy(isMutating = false, actionErrorMessage = result.message) }
                    }
                }
            }
        }
    }

    fun dismissBanner() {
        _uiState.update {
            it.copy(actionErrorMessage = null, feedback = null, promotedStudentName = null)
        }
    }

    companion object {
        val VALID_ACCREDITATION_GRADES: List<String> = listOf("A", "B", "C")
        val VALID_RANKING_STATUSES: List<String> = listOf("eligible", "reserve", "opted_out", "not_eligible")
        val VALID_PATHWAYS: List<String> = listOf(
            "snbp",
            "snbt",
            "mandiri",
            "ybwsa_unissula",
            "kedinasan",
            "kerja_wirausaha",
        )
        val VALID_ADMISSION_STATUSES: List<String> = listOf(
            "planning",
            "registered",
            "accepted",
            "not_accepted",
        )

        fun defaultQuotaForGrade(grade: String): Int = when (grade.uppercase()) {
            "A" -> 40
            "B" -> 25
            "C" -> 5
            else -> 40
        }

        fun canRecalculate(batch: SnbpBatchDto?): Boolean =
            batch == null || batch.status in setOf("draft", "revision", "rejected")

        fun canApproveBatch(
            batch: SnbpBatchDto?,
            canApproveSnbp: Boolean,
            currentUserId: Long?,
        ): Boolean {
            if (!canApproveSnbp || batch == null || batch.status != "pending") return false
            val submitter = batch.submittedBy
            return submitter == null || currentUserId == null || submitter != currentUserId
        }

        fun canPublishBatch(
            batch: SnbpBatchDto?,
            permissions: SnbpPermissionsDto,
        ): Boolean = (permissions.canManageSnbp || permissions.canApproveSnbp) &&
            batch != null &&
            batch.status == "approved"
    }
}

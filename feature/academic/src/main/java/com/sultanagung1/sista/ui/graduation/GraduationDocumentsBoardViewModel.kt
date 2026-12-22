package com.sultanagung1.sista.ui.graduation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.DocumentLegalizationsBoardDto
import com.sultanagung1.sista.data.model.GraduationDocumentDto
import com.sultanagung1.sista.data.model.GraduationDocumentsBoardDto
import com.sultanagung1.sista.data.model.RecordHandoverRequest
import com.sultanagung1.sista.data.model.RecordIjazahRequest
import com.sultanagung1.sista.data.repository.GraduationDocumentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class GraduationBoardTab {
    Register,
    Legalizations,
}

enum class GraduationBoardFeedback {
    Synced,
    SklIssued,
    ClearanceRefreshed,
    IjazahRecorded,
    ThumbprintRecorded,
    HandoverRecorded,
    LegalizationUpdated,
    LinkCopied,
}

data class GraduationDocumentsBoardUiState(
    val activeTab: GraduationBoardTab = GraduationBoardTab.Register,
    val isLoadingBoard: Boolean = true,
    val isLoadingLegalizations: Boolean = false,
    val board: GraduationDocumentsBoardDto? = null,
    val legalizationsBoard: DocumentLegalizationsBoardDto? = null,
    val selectedHandoverFilter: String? = null,
    val selectedLegalizationStatusFilter: String? = null,
    val searchQuery: String = "",
    val errorMessage: String? = null,
    val legalizationsErrorMessage: String? = null,
    val isMutating: Boolean = false,
    val actionErrorMessage: String? = null,
    val feedback: GraduationBoardFeedback? = null,
    val syncedCount: Int = 0,
)

@HiltViewModel
class GraduationDocumentsBoardViewModel @Inject constructor(
    private val repository: GraduationDocumentRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(GraduationDocumentsBoardUiState())
    val uiState: StateFlow<GraduationDocumentsBoardUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun selectTab(tab: GraduationBoardTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == GraduationBoardTab.Legalizations && _uiState.value.legalizationsBoard == null) {
            loadLegalizations()
        }
    }

    fun selectHandoverFilter(status: String?) {
        _uiState.update { it.copy(selectedHandoverFilter = status) }
        loadBoard()
    }

    fun selectLegalizationStatusFilter(status: String?) {
        _uiState.update { it.copy(selectedLegalizationStatusFilter = status) }
        loadLegalizations()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun applySearch() {
        loadBoard()
    }

    fun loadAll() {
        loadBoard()
        loadLegalizations()
    }

    fun loadBoard() {
        val handoverFilter = _uiState.value.selectedHandoverFilter
        val search = _uiState.value.searchQuery.trim().takeIf { it.isNotBlank() }
        viewModelScope.launch {
            repository.getBoard(
                handoverStatus = handoverFilter,
                search = search,
            ).collect { result ->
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

    fun loadLegalizations() {
        val statusFilter = _uiState.value.selectedLegalizationStatusFilter
        viewModelScope.launch {
            repository.getLegalizationsQueue(status = statusFilter).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update {
                            it.copy(isLoadingLegalizations = true, legalizationsErrorMessage = null)
                        }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoadingLegalizations = false,
                                legalizationsBoard = result.data,
                                legalizationsErrorMessage = null,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoadingLegalizations = false,
                                legalizationsErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun syncFromApprovedBatch(
        graduationBatchId: Long?,
        onSuccess: () -> Unit = {},
    ) {
        val schoolYearId = _uiState.value.board?.schoolYear?.id?.takeIf { it > 0L }
        viewModelScope.launch {
            repository.syncFromApprovedBatch(
                graduationBatchId = graduationBatchId?.takeIf { it > 0L },
                schoolYearId = schoolYearId,
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update {
                            it.copy(isMutating = true, actionErrorMessage = null, feedback = null)
                        }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                feedback = GraduationBoardFeedback.Synced,
                                syncedCount = result.data.syncedCount,
                            )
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

    fun issueSkl(
        documentKey: String,
        sklNumber: String? = null,
        finalExamAverage: Double? = null,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.issueSkl(
                documentKey = documentKey,
                sklNumber = sklNumber?.trim()?.takeIf { it.isNotBlank() },
                finalExamAverage = finalExamAverage,
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update {
                            it.copy(isMutating = true, actionErrorMessage = null, feedback = null)
                        }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(isMutating = false, feedback = GraduationBoardFeedback.SklIssued)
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

    fun refreshClearance(documentKey: String) {
        viewModelScope.launch {
            repository.refreshClearance(documentKey).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update {
                            it.copy(isMutating = true, actionErrorMessage = null, feedback = null)
                        }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                feedback = GraduationBoardFeedback.ClearanceRefreshed,
                            )
                        }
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

    fun recordIjazah(
        documentKey: String,
        serialNumber: String,
        handoverStatus: String?,
        notes: String?,
        onSuccess: () -> Unit = {},
    ) {
        val trimmedSerial = serialNumber.trim()
        if (trimmedSerial.isEmpty()) return
        viewModelScope.launch {
            val request = RecordIjazahRequest(
                ijazahSerialNumber = trimmedSerial,
                handoverStatus = handoverStatus?.takeIf { it == "stored" || it == "ready" },
                handoverNotes = notes?.trim()?.takeIf { it.isNotBlank() },
            )
            repository.recordIjazah(documentKey, request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update {
                            it.copy(isMutating = true, actionErrorMessage = null, feedback = null)
                        }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                feedback = GraduationBoardFeedback.IjazahRecorded,
                            )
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

    fun recordThumbprint(
        documentKey: String,
        notes: String? = null,
    ) {
        viewModelScope.launch {
            repository.recordThumbprint(
                documentKey = documentKey,
                thumbprintStatus = "completed",
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update {
                            it.copy(isMutating = true, actionErrorMessage = null, feedback = null)
                        }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                feedback = GraduationBoardFeedback.ThumbprintRecorded,
                            )
                        }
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

    fun recordHandover(
        documentKey: String,
        handedOverTo: String,
        handedOverRelation: String,
        overrideReason: String?,
        notes: String?,
        onSuccess: () -> Unit = {},
    ) {
        val trimmedRecipient = handedOverTo.trim()
        if (trimmedRecipient.isEmpty()) return
        val relation = handedOverRelation.takeIf { it in VALID_HANDOVER_RELATIONS } ?: "siswa_sendiri"
        viewModelScope.launch {
            val request = RecordHandoverRequest(
                handedOverTo = trimmedRecipient,
                handedOverRelation = relation,
                handoverOverrideReason = overrideReason?.trim()?.takeIf { it.isNotBlank() },
                handoverNotes = notes?.trim()?.takeIf { it.isNotBlank() },
            )
            repository.recordHandover(documentKey, request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update {
                            it.copy(isMutating = true, actionErrorMessage = null, feedback = null)
                        }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                feedback = GraduationBoardFeedback.HandoverRecorded,
                            )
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

    fun updateLegalizationStatus(
        legalizationKey: String,
        status: String,
        notes: String? = null,
        rejectedReason: String? = null,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.updateLegalizationStatus(
                legalizationKey = legalizationKey,
                status = status,
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
                rejectedReason = rejectedReason?.trim()?.takeIf { it.isNotBlank() },
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update {
                            it.copy(isMutating = true, actionErrorMessage = null, feedback = null)
                        }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                feedback = GraduationBoardFeedback.LegalizationUpdated,
                            )
                        }
                        onSuccess()
                        loadLegalizations()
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

    fun notifyLinkCopied() {
        _uiState.update {
            it.copy(feedback = GraduationBoardFeedback.LinkCopied, actionErrorMessage = null)
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(feedback = null, actionErrorMessage = null) }
    }

    companion object {
        val VALID_THUMBPRINT_STATUSES: List<String> = listOf("pending", "completed")
        val VALID_HANDOVER_STATUSES: List<String> = listOf("stored", "ready", "handed_over")
        val VALID_HANDOVER_RELATIONS: List<String> = listOf("siswa_sendiri", "orang_tua", "wali_kuasa")
        val VALID_LEGALIZATION_TYPES: List<String> = listOf("ijazah", "skl", "transkrip")
        val VALID_LEGALIZATION_STATUSES: List<String> = listOf(
            "submitted",
            "verified",
            "ready_for_pickup",
            "completed",
            "rejected",
        )
        const val MIN_OVERRIDE_REASON_LENGTH: Int = 10

        /**
         * Validates diploma handover preconditions matching backend clearance policy:
         * - Ijazah serial must be recorded and not already handed over.
         * - Recipient name must not be blank.
         * - Unpaid billings never block handover (billingBlocksHandover is always false).
         * - Active library/asset loans require leadership override (min 10 chars) and permission.
         */
        fun canSubmitHandover(
            doc: GraduationDocumentDto,
            canOverrideClearance: Boolean,
            handedOverTo: String,
            overrideReason: String,
        ): Boolean {
            val serial = doc.ijazahSerialNumber?.trim()
            if (serial.isNullOrEmpty()) return false
            if (doc.handoverStatus == "handed_over") return false
            if (handedOverTo.trim().isEmpty()) return false
            if (doc.clearance.requiresLeadershipOverride) {
                return canOverrideClearance && overrideReason.trim().length >= MIN_OVERRIDE_REASON_LENGTH
            }
            return true
        }

        fun nextLegalizationStatuses(currentStatus: String): List<String> = when (currentStatus) {
            "submitted" -> listOf("verified", "ready_for_pickup", "rejected")
            "verified" -> listOf("ready_for_pickup", "completed", "rejected")
            "ready_for_pickup" -> listOf("completed", "rejected")
            else -> emptyList()
        }
    }
}

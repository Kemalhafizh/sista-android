package com.sultanagung1.sista.ui.graduation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.GraduationDocumentDto
import com.sultanagung1.sista.data.model.StudentGraduationDocumentDto
import com.sultanagung1.sista.data.model.SubmitLegalizationRequest
import com.sultanagung1.sista.data.repository.GraduationDocumentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class MyGraduationFeedback {
    LegalizationSubmitted,
    LinkCopied,
}

data class MyGraduationDocumentsUiState(
    val isLoading: Boolean = true,
    val payload: StudentGraduationDocumentDto? = null,
    val errorMessage: String? = null,
    val isSubmitting: Boolean = false,
    val actionErrorMessage: String? = null,
    val feedback: MyGraduationFeedback? = null,
)

@HiltViewModel
class MyGraduationDocumentsViewModel @Inject constructor(
    private val repository: GraduationDocumentRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyGraduationDocumentsUiState())
    val uiState: StateFlow<MyGraduationDocumentsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            repository.getMyGraduationDocument().collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                payload = result.data,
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

    fun submitLegalization(
        documentType: String,
        copiesCount: Int,
        purpose: String,
        notes: String?,
        onSuccess: () -> Unit = {},
    ) {
        val doc = _uiState.value.payload?.document
        if (!canSubmitLegalization(doc, documentType, copiesCount, purpose)) return
        viewModelScope.launch {
            val request = SubmitLegalizationRequest(
                documentType = documentType,
                copiesCount = copiesCount,
                purpose = purpose.trim(),
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
            )
            repository.submitMyLegalization(request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update {
                            it.copy(isSubmitting = true, actionErrorMessage = null, feedback = null)
                        }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                feedback = MyGraduationFeedback.LegalizationSubmitted,
                            )
                        }
                        onSuccess()
                        load()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(isSubmitting = false, actionErrorMessage = result.message)
                        }
                    }
                }
            }
        }
    }

    fun notifyLinkCopied() {
        _uiState.update {
            it.copy(feedback = MyGraduationFeedback.LinkCopied, actionErrorMessage = null)
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(feedback = null, actionErrorMessage = null) }
    }

    companion object {
        const val MIN_COPIES: Int = 1
        const val MAX_COPIES: Int = 20
        const val MIN_PURPOSE_LENGTH: Int = 3

        fun canSubmitLegalization(
            document: GraduationDocumentDto?,
            documentType: String,
            copiesCount: Int,
            purpose: String,
        ): Boolean {
            if (document == null) return false
            if (documentType !in GraduationDocumentsBoardViewModel.VALID_LEGALIZATION_TYPES) return false
            if (copiesCount !in MIN_COPIES..MAX_COPIES) return false
            if (purpose.trim().length < MIN_PURPOSE_LENGTH) return false
            val sklNo = document.sklNumber?.trim()
            if (documentType == "skl" && sklNo.isNullOrEmpty()) return false
            val ijazahNo = document.ijazahSerialNumber?.trim()
            if (documentType == "ijazah" && ijazahNo.isNullOrEmpty()) return false
            return true
        }
    }
}

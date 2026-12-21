package com.sultanagung1.sista.ui.mentor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.MenteeSummary360Dto
import com.sultanagung1.sista.data.model.RecordMentoringLogRequest
import com.sultanagung1.sista.data.repository.BusiAndMentorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class MenteeSummaryFeedback {
    LogSaved,
    LogEscalatedToBk,
}

data class MenteeSummaryUiState(
    val isLoading: Boolean = true,
    val studentKey: String = "",
    val summary: MenteeSummary360Dto? = null,
    val errorMessage: String? = null,
    val isMutating: Boolean = false,
    val actionErrorMessage: String? = null,
    val feedback: MenteeSummaryFeedback? = null,
)

@HiltViewModel
class MenteeSummaryViewModel @Inject constructor(
    private val repository: BusiAndMentorRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val studentKey: String = savedStateHandle.get<String>("studentKey").orEmpty()

    private val _uiState = MutableStateFlow(MenteeSummaryUiState(studentKey = studentKey))
    val uiState: StateFlow<MenteeSummaryUiState> = _uiState.asStateFlow()

    init {
        loadSummary()
    }

    fun loadSummary() {
        if (studentKey.isBlank()) {
            _uiState.update { it.copy(isLoading = false) }
            return
        }
        viewModelScope.launch {
            repository.getMenteeSummary(studentKey).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                summary = result.data,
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

    fun recordMentoringLog(
        domain: String,
        habitScores: Map<String, Int>,
        summaryText: String,
        followUpAction: String?,
        escalateToBk: Boolean,
        visibleToParent: Boolean,
        onSuccess: () -> Unit = {},
    ) {
        val currentSummary = _uiState.value.summary ?: return
        val resolvedVisibleToParent = resolveVisibleToParent(escalateToBk, visibleToParent)
        val cleanScores = habitScores.filterValues { it in 1..4 }.takeIf { it.isNotEmpty() }

        viewModelScope.launch {
            val request = RecordMentoringLogRequest(
                studentId = currentSummary.student.id.takeIf { it > 0L },
                studentUuid = currentSummary.student.uuid.takeIf { it.isNotBlank() },
                domain = domain,
                habitScores = cleanScores,
                summary = summaryText.trim(),
                followUpAction = followUpAction?.trim()?.takeIf { it.isNotBlank() },
                escalateToBk = escalateToBk,
                visibleToParent = resolvedVisibleToParent,
            )
            repository.recordMentoringLog(request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        val fb = if (escalateToBk) {
                            MenteeSummaryFeedback.LogEscalatedToBk
                        } else {
                            MenteeSummaryFeedback.LogSaved
                        }
                        _uiState.update { it.copy(isMutating = false, feedback = fb) }
                        onSuccess()
                        loadSummary()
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
        val VALID_DOMAINS: List<String> = listOf(
            "akademik",
            "ibadah_busi",
            "karakter_7_kasiat",
            "kesehatan_mental",
            "karier_ptn",
        )

        val HABIT_KEYS: List<String> = listOf(
            "bangun_pagi",
            "beribadah",
            "berolahraga",
            "makan_sehat",
            "gemar_belajar",
            "bermasyarakat",
            "tidur_cepat",
        )

        fun resolveVisibleToParent(escalateToBk: Boolean, requestedVisibleToParent: Boolean): Boolean =
            if (escalateToBk) false else requestedVisibleToParent
    }
}

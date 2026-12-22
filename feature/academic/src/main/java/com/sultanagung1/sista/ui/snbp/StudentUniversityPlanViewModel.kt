package com.sultanagung1.sista.ui.snbp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.StudentUniversityPlanDto
import com.sultanagung1.sista.data.model.UpsertUniversityPlanRequest
import com.sultanagung1.sista.data.repository.SnbpAndUniversityPlanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class StudentUniversityPlanFeedback {
    Saved,
}

data class StudentUniversityPlanUiState(
    val isLoading: Boolean = true,
    val plan: StudentUniversityPlanDto? = null,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val saveErrorMessage: String? = null,
    val feedback: StudentUniversityPlanFeedback? = null,
)

@HiltViewModel
class StudentUniversityPlanViewModel @Inject constructor(
    private val repository: SnbpAndUniversityPlanRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudentUniversityPlanUiState())
    val uiState: StateFlow<StudentUniversityPlanUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            repository.getStudentUniversityPlan().collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                plan = result.data,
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

    fun savePlan(
        pathway: String,
        firstChoiceUniversity: String,
        firstChoiceMajor: String,
        secondChoiceUniversity: String?,
        secondChoiceMajor: String?,
        latestTryoutScore: Double?,
        admissionStatus: String,
        acceptedUniversity: String?,
        acceptedMajor: String?,
    ) {
        val existingSchoolYearId = _uiState.value.plan?.schoolYearId?.takeIf { it > 0L }
        viewModelScope.launch {
            val request = UpsertUniversityPlanRequest(
                schoolYearId = existingSchoolYearId,
                pathway = pathway,
                firstChoiceUniversity = firstChoiceUniversity.trim(),
                firstChoiceMajor = firstChoiceMajor.trim(),
                secondChoiceUniversity = secondChoiceUniversity?.trim()?.takeIf { it.isNotBlank() },
                secondChoiceMajor = secondChoiceMajor?.trim()?.takeIf { it.isNotBlank() },
                latestTryoutScore = latestTryoutScore,
                admissionStatus = admissionStatus,
                acceptedUniversity = acceptedUniversity?.trim()?.takeIf { it.isNotBlank() },
                acceptedMajor = acceptedMajor?.trim()?.takeIf { it.isNotBlank() },
            )
            repository.saveStudentUniversityPlan(request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isSaving = true, saveErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                plan = result.data,
                                feedback = StudentUniversityPlanFeedback.Saved,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(isSaving = false, saveErrorMessage = result.message)
                        }
                    }
                }
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(saveErrorMessage = null, feedback = null) }
    }

    companion object {
        fun isAcceptedUniversityValid(admissionStatus: String, acceptedUniversity: String): Boolean =
            admissionStatus != "accepted" || acceptedUniversity.isNotBlank()
    }
}

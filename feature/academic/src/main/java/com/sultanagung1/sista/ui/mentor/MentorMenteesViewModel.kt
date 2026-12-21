package com.sultanagung1.sista.ui.mentor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.AssignMentorTeacherRequest
import com.sultanagung1.sista.data.model.CarryOverAssignmentsResultDto
import com.sultanagung1.sista.data.model.MentorAssignmentDto
import com.sultanagung1.sista.data.model.MentorMenteesBoardDto
import com.sultanagung1.sista.data.repository.BusiAndMentorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class MentorMenteesFeedback {
    AssignmentSaved,
    AssignmentEnded,
    CarryOverCompleted,
}

data class MentorMenteesUiState(
    val isLoading: Boolean = true,
    val board: MentorMenteesBoardDto? = null,
    val allAssignments: List<MentorAssignmentDto> = emptyList(),
    val errorMessage: String? = null,
    val isMutating: Boolean = false,
    val actionErrorMessage: String? = null,
    val feedback: MentorMenteesFeedback? = null,
    val carryOverResult: CarryOverAssignmentsResultDto? = null,
)

@HiltViewModel
class MentorMenteesViewModel @Inject constructor(
    private val repository: BusiAndMentorRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MentorMenteesUiState())
    val uiState: StateFlow<MentorMenteesUiState> = _uiState.asStateFlow()

    init {
        loadBoard()
    }

    fun loadBoard() {
        viewModelScope.launch {
            repository.getMentorMentees().collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                board = result.data,
                                errorMessage = null,
                            )
                        }
                        if (result.data.permissions.canManageAssignments) {
                            loadAllAssignments()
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

    private fun loadAllAssignments() {
        viewModelScope.launch {
            repository.getMentorAssignments().collect { result ->
                if (result is NetworkResult.Success) {
                    _uiState.update { it.copy(allAssignments = result.data) }
                }
            }
        }
    }

    fun assignMentor(
        teacherId: Long,
        studentId: Long,
        schoolYearId: Long?,
        notes: String?,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val request = AssignMentorTeacherRequest(
                teacherId = teacherId,
                studentId = studentId,
                schoolYearId = schoolYearId?.takeIf { it > 0L },
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
            )
            repository.assignMentorTeacher(request).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { it.copy(isMutating = false, feedback = MentorMenteesFeedback.AssignmentSaved) }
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

    fun carryOverAssignments(
        fromSchoolYearId: Long,
        toSchoolYearId: Long,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.carryOverMentorAssignments(
                fromSchoolYearId = fromSchoolYearId,
                toSchoolYearId = toSchoolYearId,
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isMutating = false,
                                feedback = MentorMenteesFeedback.CarryOverCompleted,
                                carryOverResult = result.data,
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

    fun endAssignment(assignmentId: Long) {
        viewModelScope.launch {
            repository.endMentorAssignment(assignmentId).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isMutating = true, actionErrorMessage = null, feedback = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { it.copy(isMutating = false, feedback = MentorMenteesFeedback.AssignmentEnded) }
                        loadBoard()
                    }
                    is NetworkResult.Error -> {
                        _uiState.update { it.copy(isMutating = false, actionErrorMessage = result.message) }
                    }
                }
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(actionErrorMessage = null, feedback = null, carryOverResult = null) }
    }
}

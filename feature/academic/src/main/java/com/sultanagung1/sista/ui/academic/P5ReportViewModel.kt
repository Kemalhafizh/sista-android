package com.sultanagung1.sista.ui.academic

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.data.model.P5StudentReportData
import com.sultanagung1.sista.data.model.ParentChildItem
import com.sultanagung1.sista.data.repository.P5ReportRepository
import com.sultanagung1.sista.data.repository.ParentRepository
import com.sultanagung1.sista.ui.navigation.RoleGroup
import com.sultanagung1.sista.ui.navigation.UserRoles
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class P5ReportUiState(
    val isLoading: Boolean = true,
    val children: List<ParentChildItem> = emptyList(),
    val selectedChildUuid: String? = null,
    val report: P5StudentReportData? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class P5ReportViewModel @Inject constructor(
    private val p5ReportRepository: P5ReportRepository,
    private val parentRepository: ParentRepository,
    private val sessionManager: SessionManager,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val initialStudentUuid: String? =
        savedStateHandle.get<String>("studentUuid")?.takeIf { it.isNotBlank() }

    private val _uiState = MutableStateFlow(P5ReportUiState(selectedChildUuid = initialStudentUuid))
    val uiState: StateFlow<P5ReportUiState> = _uiState.asStateFlow()

    init {
        loadInitial()
    }

    fun refresh() {
        loadReport(_uiState.value.selectedChildUuid)
    }

    fun selectChild(childUuid: String) {
        if (_uiState.value.selectedChildUuid == childUuid && _uiState.value.report != null) return
        _uiState.update { it.copy(selectedChildUuid = childUuid) }
        loadReport(childUuid)
    }

    private fun loadInitial() {
        viewModelScope.launch {
            val role = runCatching { sessionManager.userRoleFlow.first() }.getOrNull()
            if (UserRoles.groupOf(role) == RoleGroup.PARENT) {
                var targetUuid = initialStudentUuid
                parentRepository.getChildren().collect { result ->
                    if (result is NetworkResult.Success) {
                        val children = result.data
                        val resolved = targetUuid
                            ?.takeIf { uuid -> children.any { it.uuid == uuid } }
                            ?: children.firstOrNull()?.uuid
                        targetUuid = resolved
                        _uiState.update { it.copy(children = children, selectedChildUuid = resolved) }
                    }
                }
                loadReport(targetUuid)
            } else {
                loadReport(initialStudentUuid)
            }
        }
    }

    private fun loadReport(studentUuid: String?) {
        viewModelScope.launch {
            p5ReportRepository.getStudentP5Report(studentUuid = studentUuid).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                report = result.data,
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
}

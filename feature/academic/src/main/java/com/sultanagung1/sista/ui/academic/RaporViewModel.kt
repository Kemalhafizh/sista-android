package com.sultanagung1.sista.ui.academic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.DownloadedDocument
import com.sultanagung1.sista.data.model.RaporDetailData
import com.sultanagung1.sista.data.model.RaporVerificationData
import com.sultanagung1.sista.data.repository.RaporRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RaporUiState(
    val isLoading: Boolean = false,
    val raporData: RaporDetailData? = null,
    val isExportingPdf: Boolean = false,
    val isDownloadingPdf: Boolean = false,
    val isVerifyingHash: Boolean = false,
    val verification: RaporVerificationData? = null,
    val previewDocument: DownloadedDocument? = null,
    val errorMessage: String? = null,
    val exportSuccessMessage: String? = null,
)

@HiltViewModel
class RaporViewModel @Inject constructor(
    private val repository: RaporRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RaporUiState())
    val uiState: StateFlow<RaporUiState> = _uiState.asStateFlow()

    fun fetchRapor(childId: Long? = null) {
        viewModelScope.launch {
            repository.getStudentRapor(childId).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update { it.copy(isLoading = true) }
                    is NetworkResult.Success -> _uiState.update {
                        it.copy(
                            isLoading = false,
                            raporData = result.data,
                            errorMessage = null,
                        )
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message,
                        )
                    }
                }
            }
        }
    }

    fun exportPdf(reportCardId: Long, studentId: Long) {
        viewModelScope.launch {
            repository.generatePdf(reportCardId, studentId).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update { it.copy(isExportingPdf = true) }
                    is NetworkResult.Success -> _uiState.update {
                        it.copy(
                            isExportingPdf = false,
                            exportSuccessMessage = result.data,
                        )
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(
                            isExportingPdf = false,
                            errorMessage = result.message,
                        )
                    }
                }
            }
        }
    }

    fun downloadOfficialPdf(signedUrl: String) {
        if (_uiState.value.isDownloadingPdf) return
        viewModelScope.launch {
            repository.downloadOfficialPdf(signedUrl).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update { it.copy(isDownloadingPdf = true) }
                    is NetworkResult.Success -> _uiState.update {
                        it.copy(
                            isDownloadingPdf = false,
                            previewDocument = result.data,
                            errorMessage = null,
                        )
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(
                            isDownloadingPdf = false,
                            errorMessage = result.message,
                        )
                    }
                }
            }
        }
    }

    fun verifyCertificate(sha256Hash: String) {
        if (_uiState.value.isVerifyingHash) return
        viewModelScope.launch {
            repository.verifyPdfHash(sha256Hash).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> _uiState.update { it.copy(isVerifyingHash = true) }
                    is NetworkResult.Success -> _uiState.update {
                        it.copy(
                            isVerifyingHash = false,
                            verification = result.data,
                            errorMessage = null,
                        )
                    }
                    is NetworkResult.Error -> _uiState.update {
                        it.copy(
                            isVerifyingHash = false,
                            errorMessage = result.message,
                        )
                    }
                }
            }
        }
    }

    fun dismissPreview() {
        _uiState.update { it.copy(previewDocument = null) }
    }

    fun dismissVerification() {
        _uiState.update { it.copy(verification = null) }
    }
}

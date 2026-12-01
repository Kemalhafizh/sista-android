package com.sultanagung1.sista.ui.sarpras

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sultanagung1.sista.core.network.NetworkResult
import com.sultanagung1.sista.data.model.AssetDamageTicketItem
import com.sultanagung1.sista.data.model.DownloadedDocument
import com.sultanagung1.sista.data.model.ScannedAssetInfo
import com.sultanagung1.sista.data.model.UploadFilePayload
import com.sultanagung1.sista.data.repository.AssetDamageReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AssetDamageReportUiState(
    val isLoadingHistory: Boolean = true,
    val myReports: List<AssetDamageTicketItem> = emptyList(),
    val historyErrorMessage: String? = null,
    val isScanningAsset: Boolean = false,
    val scannedAsset: ScannedAssetInfo? = null,
    val scanErrorMessage: String? = null,
    val isSubmitting: Boolean = false,
    val submitErrorMessage: String? = null,
    val submitSucceeded: Boolean = false,
    val loadingPhotoTicketUuid: String? = null,
    val previewDocument: DownloadedDocument? = null,
)

@HiltViewModel
class AssetDamageReportViewModel @Inject constructor(
    private val repository: AssetDamageReportRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val initialAssetUuid: String? =
        savedStateHandle.get<String>("assetUuid")?.takeIf { it.isNotBlank() }

    private val _uiState = MutableStateFlow(AssetDamageReportUiState())
    val uiState: StateFlow<AssetDamageReportUiState> = _uiState.asStateFlow()

    init {
        loadMyReports()
        if (initialAssetUuid != null) {
            lookupAsset(initialAssetUuid)
        }
    }

    fun loadMyReports() {
        viewModelScope.launch {
            repository.getMyDamageReports().collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(isLoadingHistory = true, historyErrorMessage = null) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isLoadingHistory = false,
                                myReports = result.data,
                                historyErrorMessage = null,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isLoadingHistory = false,
                                historyErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun lookupAsset(rawQrPayloadOrUuid: String) {
        if (_uiState.value.isScanningAsset) return
        viewModelScope.launch {
            repository.scanAsset(rawQrPayloadOrUuid).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update {
                            it.copy(
                                isScanningAsset = true,
                                scanErrorMessage = null,
                                submitSucceeded = false,
                            )
                        }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isScanningAsset = false,
                                scannedAsset = result.data,
                                scanErrorMessage = null,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isScanningAsset = false,
                                scanErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun submitDamageReport(
        assetUuidOrQr: String,
        issueDescription: String,
        priority: String,
        photo: UploadFilePayload?,
    ) {
        if (_uiState.value.isSubmitting) return
        viewModelScope.launch {
            repository.submitDamageReport(
                assetUuidOrQrPayload = assetUuidOrQr,
                issueDescription = issueDescription,
                priority = priority,
                photo = photo,
            ).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update {
                            it.copy(
                                isSubmitting = true,
                                submitErrorMessage = null,
                                submitSucceeded = false,
                            )
                        }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update { state ->
                            state.copy(
                                isSubmitting = false,
                                submitErrorMessage = null,
                                submitSucceeded = true,
                                scannedAsset = state.scannedAsset?.copy(status = "repairing"),
                                myReports = listOf(result.data) + state.myReports.filterNot {
                                    it.uuid == result.data.uuid
                                },
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                submitErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun openTicketPhoto(ticketUuid: String) {
        if (_uiState.value.loadingPhotoTicketUuid != null) return
        viewModelScope.launch {
            repository.downloadDamagePhoto(ticketUuid).collect { result ->
                when (result) {
                    is NetworkResult.Loading -> {
                        _uiState.update { it.copy(loadingPhotoTicketUuid = ticketUuid) }
                    }
                    is NetworkResult.Success -> {
                        _uiState.update {
                            it.copy(
                                loadingPhotoTicketUuid = null,
                                previewDocument = result.data,
                            )
                        }
                    }
                    is NetworkResult.Error -> {
                        _uiState.update {
                            it.copy(
                                loadingPhotoTicketUuid = null,
                                historyErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }
    }

    fun dismissPreview() {
        _uiState.update { it.copy(previewDocument = null) }
    }

    fun dismissSubmitBanner() {
        _uiState.update { it.copy(submitSucceeded = false, submitErrorMessage = null) }
    }
}

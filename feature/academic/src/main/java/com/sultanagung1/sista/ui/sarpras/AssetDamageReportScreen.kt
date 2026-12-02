package com.sultanagung1.sista.ui.sarpras

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.sultanagung1.sista.core.designsystem.SulaonePullToRefreshBox
import com.sultanagung1.sista.core.ui.R as CoreUiR
import com.sultanagung1.sista.core.ui.component.ButtonVariant
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.FilterChipFlowRow
import com.sultanagung1.sista.core.ui.component.InlineBanner
import com.sultanagung1.sista.core.ui.component.PrivateDocumentPreviewDialog
import com.sultanagung1.sista.core.ui.component.SectionHeader
import com.sultanagung1.sista.core.ui.component.SistaButton
import com.sultanagung1.sista.core.ui.component.SistaCard
import com.sultanagung1.sista.core.ui.component.SistaTextField
import com.sultanagung1.sista.core.ui.component.SistaTopBar
import com.sultanagung1.sista.core.ui.component.SkeletonList
import com.sultanagung1.sista.core.ui.component.StatusPill
import com.sultanagung1.sista.core.ui.theme.ShellTheme
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.core.util.AttachmentPickerReader
import com.sultanagung1.sista.core.util.PickedAttachmentResult
import com.sultanagung1.sista.data.model.AssetDamageTicketItem
import com.sultanagung1.sista.data.model.ScannedAssetInfo
import com.sultanagung1.sista.data.model.UploadFilePayload
import com.sultanagung1.sista.feature.academic.R
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

private enum class SarprasTab(@param:StringRes val labelRes: Int) {
    REPORT(R.string.sarpras_tab_report),
    HISTORY(R.string.sarpras_tab_history),
}

private enum class DamagePriority(
    val apiValue: String,
    @param:StringRes val labelRes: Int,
    val tone: StatusTone,
) {
    LOW("low", R.string.sarpras_prio_low, StatusTone.Info),
    MEDIUM("medium", R.string.sarpras_prio_medium, StatusTone.Warning),
    HIGH("high", R.string.sarpras_prio_high, StatusTone.Danger),
    CRITICAL("critical", R.string.sarpras_prio_critical, StatusTone.Danger),
}

@Composable
fun AssetDamageReportScreen(
    viewModel: AssetDamageReportViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoadingHistory) {
        if (!state.isLoadingHistory) refreshRequested = false
    }

    AssetDamageReportContent(
        state = state,
        refreshing = refreshRequested && state.isLoadingHistory,
        onRefresh = {
            refreshRequested = true
            viewModel.loadMyReports()
        },
        onLookupAsset = viewModel::lookupAsset,
        onSubmitReport = viewModel::submitDamageReport,
        onOpenPhoto = viewModel::openTicketPhoto,
        onDismissPreview = viewModel::dismissPreview,
        onDismissSubmitBanner = viewModel::dismissSubmitBanner,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun AssetDamageReportContent(
    state: AssetDamageReportUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onLookupAsset: (String) -> Unit,
    onSubmitReport: (String, String, String, UploadFilePayload?) -> Unit,
    onOpenPhoto: (String) -> Unit,
    onDismissPreview: () -> Unit,
    onDismissSubmitBanner: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableStateOf(SarprasTab.REPORT) }
    var cameraActive by rememberSaveable { mutableStateOf(false) }
    var cameraPermissionDenied by rememberSaveable { mutableStateOf(false) }
    var manualCode by rememberSaveable { mutableStateOf("") }
    var issueDescription by rememberSaveable { mutableStateOf("") }
    var selectedPriority by rememberSaveable { mutableStateOf(DamagePriority.MEDIUM) }
    var pickedPhoto by remember { mutableStateOf<UploadFilePayload?>(null) }
    var localPickerErrorRes by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(state.scannedAsset?.uuid) {
        val scannedUuid = state.scannedAsset?.uuid
        if (!scannedUuid.isNullOrBlank() && manualCode.isBlank()) {
            manualCode = scannedUuid
        }
    }

    LaunchedEffect(state.submitSucceeded) {
        if (state.submitSucceeded) {
            issueDescription = ""
            pickedPhoto = null
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        cameraPermissionDenied = !granted
        cameraActive = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                when (val picked = AttachmentPickerReader.read(context, uri)) {
                    is PickedAttachmentResult.Ready -> {
                        if (picked.payload.mimeType.startsWith("image/")) {
                            pickedPhoto = picked.payload
                            localPickerErrorRes = null
                        } else {
                            localPickerErrorRes = R.string.sarpras_file_unsupported
                        }
                    }
                    PickedAttachmentResult.TooLarge -> {
                        localPickerErrorRes = R.string.sarpras_file_too_large
                    }
                    PickedAttachmentResult.UnsupportedFormat -> {
                        localPickerErrorRes = R.string.sarpras_file_unsupported
                    }
                    PickedAttachmentResult.Unreadable -> {
                        localPickerErrorRes = R.string.sarpras_file_unreadable
                    }
                }
            }
        }
    }

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .testTag("asset_damage_report_root"),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.sarpras_title),
                    subtitle = stringResource(R.string.sarpras_subtitle),
                    onBack = onNavigateBack,
                    scrollBehavior = scrollBehavior,
                )
            },
            containerColor = SistaTheme.colors.background,
        ) { padding ->
            SulaonePullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.sm,
                        bottom = Spacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    item(key = "tabs") {
                        val tabLabels = SarprasTab.entries.associateWith { stringResource(it.labelRes) }
                        FilterChipFlowRow(
                            options = SarprasTab.entries,
                            selected = selectedTab,
                            onSelect = { selectedTab = it },
                            label = { tabLabels[it].orEmpty() },
                            contentPadding = PaddingValues(),
                        )
                    }

                    if (state.submitSucceeded) {
                        item(key = "submit_success") {
                            InlineBanner(
                                message = stringResource(R.string.sarpras_submitted_banner),
                                tone = StatusTone.Success,
                                actionLabel = stringResource(CoreUiR.string.core_close),
                                onAction = onDismissSubmitBanner,
                            )
                        }
                    }

                    if (selectedTab == SarprasTab.REPORT) {
                        item(key = "scanner_card") {
                            SistaCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                    SistaButton(
                                        text = stringResource(
                                            if (cameraActive) R.string.sarpras_close_camera_btn
                                            else R.string.sarpras_open_camera_btn
                                        ),
                                        onClick = {
                                            if (cameraActive) {
                                                cameraActive = false
                                            } else {
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.CAMERA,
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (granted) {
                                                    cameraPermissionDenied = false
                                                    cameraActive = true
                                                } else {
                                                    cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                                }
                                            }
                                        },
                                        variant = ButtonVariant.Secondary,
                                        leadingIcon = if (cameraActive) Icons.Outlined.Close else Icons.Outlined.QrCodeScanner,
                                        fullWidth = true,
                                    )

                                    if (cameraPermissionDenied) {
                                        InlineBanner(
                                            message = stringResource(R.string.sarpras_camera_perm_denied),
                                            tone = StatusTone.Warning,
                                        )
                                    }

                                    if (cameraActive) {
                                        AssetQrCameraPreview(
                                            onCodeScanned = { rawQr ->
                                                cameraActive = false
                                                manualCode = rawQr
                                                onLookupAsset(rawQr)
                                            },
                                        )
                                    }

                                    SistaTextField(
                                        value = manualCode,
                                        onValueChange = { manualCode = it },
                                        label = stringResource(R.string.sarpras_manual_code_label),
                                        leadingIcon = Icons.Outlined.Search,
                                    )
                                    SistaButton(
                                        text = stringResource(R.string.sarpras_lookup_btn),
                                        onClick = { onLookupAsset(manualCode) },
                                        enabled = manualCode.isNotBlank() && !state.isScanningAsset,
                                        loading = state.isScanningAsset,
                                        variant = ButtonVariant.Outlined,
                                        fullWidth = true,
                                    )
                                }
                            }
                        }

                        state.scanErrorMessage?.let { scanError ->
                            item(key = "scan_error") {
                                InlineBanner(message = scanError, tone = StatusTone.Danger)
                            }
                        }

                        state.scannedAsset?.let { asset ->
                            item(key = "scanned_asset_card") {
                                ScannedAssetCard(asset = asset)
                            }

                            item(key = "damage_form") {
                                SistaCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                                        SistaTextField(
                                            value = issueDescription,
                                            onValueChange = { issueDescription = it },
                                            label = stringResource(R.string.sarpras_issue_label),
                                            singleLine = false,
                                            minLines = 3,
                                            keyboardOptions = KeyboardOptions(
                                                capitalization = KeyboardCapitalization.Sentences,
                                            ),
                                        )

                                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                            Text(
                                                text = stringResource(R.string.sarpras_priority_label),
                                                style = SistaTheme.typography.labelLarge,
                                                color = SistaTheme.colors.onSurface,
                                            )
                                            val priorityLabels = DamagePriority.entries.associateWith {
                                                stringResource(it.labelRes)
                                            }
                                            FilterChipFlowRow(
                                                options = DamagePriority.entries,
                                                selected = selectedPriority,
                                                onSelect = { selectedPriority = it },
                                                label = { priorityLabels[it].orEmpty() },
                                                contentPadding = PaddingValues(),
                                            )
                                        }

                                        val currentPhoto = pickedPhoto
                                        if (currentPhoto == null) {
                                            SistaButton(
                                                text = stringResource(R.string.sarpras_pick_photo_btn),
                                                onClick = {
                                                    photoPickerLauncher.launch(arrayOf("image/jpeg", "image/png"))
                                                },
                                                variant = ButtonVariant.Outlined,
                                                leadingIcon = Icons.Outlined.AttachFile,
                                                fullWidth = true,
                                            )
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = currentPhoto.fileName,
                                                    style = SistaTheme.typography.bodySmall,
                                                    color = SistaTheme.colors.onSurface,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                SistaButton(
                                                    text = stringResource(R.string.sarpras_remove_photo_btn),
                                                    onClick = { pickedPhoto = null },
                                                    variant = ButtonVariant.Text,
                                                )
                                            }
                                        }

                                        localPickerErrorRes?.let { errRes ->
                                            InlineBanner(
                                                message = stringResource(errRes),
                                                tone = StatusTone.Warning,
                                            )
                                        }

                                        state.submitErrorMessage?.let { submitErr ->
                                            InlineBanner(
                                                message = submitErr,
                                                tone = StatusTone.Danger,
                                            )
                                        }

                                        SistaButton(
                                            text = stringResource(R.string.sarpras_submit_btn),
                                            onClick = {
                                                onSubmitReport(
                                                    asset.uuid.ifBlank { manualCode },
                                                    issueDescription,
                                                    selectedPriority.apiValue,
                                                    pickedPhoto,
                                                )
                                            },
                                            enabled = issueDescription.trim().length >= 5 && !state.isSubmitting,
                                            loading = state.isSubmitting,
                                            fullWidth = true,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        when {
                            state.isLoadingHistory && state.myReports.isEmpty() -> {
                                item(key = "history_skeleton") {
                                    SkeletonList(rows = 3)
                                }
                            }
                            state.historyErrorMessage != null && state.myReports.isEmpty() -> {
                                item(key = "history_error") {
                                    ErrorState(
                                        title = stringResource(R.string.sarpras_history_error_title),
                                        body = state.historyErrorMessage,
                                        onRetry = onRefresh,
                                    )
                                }
                            }
                            state.myReports.isEmpty() -> {
                                item(key = "history_empty") {
                                    EmptyState(
                                        title = stringResource(R.string.sarpras_history_empty_title),
                                        body = stringResource(R.string.sarpras_history_empty_body),
                                        icon = Icons.Outlined.Build,
                                    )
                                }
                            }
                            else -> {
                                items(state.myReports, key = { it.uuid }) { ticket ->
                                    DamageTicketCard(
                                        ticket = ticket,
                                        loadingPhoto = state.loadingPhotoTicketUuid == ticket.uuid,
                                        onOpenPhoto = { onOpenPhoto(ticket.uuid) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            state.previewDocument?.let { doc ->
                PrivateDocumentPreviewDialog(
                    title = stringResource(R.string.sarpras_photo_preview_title),
                    fileName = doc.fileName,
                    isPdf = doc.isPdf,
                    bytes = doc.bytes,
                    onDismiss = onDismissPreview,
                )
            }
        }
    }
}

@Composable
private fun ScannedAssetCard(asset: ScannedAssetInfo) {
    val roomText = asset.room?.takeIf { it.isNotBlank() }
        ?: asset.location?.takeIf { it.isNotBlank() }
        ?: "-"
    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            SectionHeader(title = stringResource(R.string.sarpras_asset_found_section))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = asset.name,
                    style = SistaTheme.typography.titleMedium,
                    color = SistaTheme.colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(
                    text = stringResource(
                        if (asset.isAvailable) R.string.sarpras_asset_available
                        else R.string.sarpras_asset_unavailable
                    ),
                    tone = if (asset.isAvailable) StatusTone.Success else StatusTone.Warning,
                )
            }
            Text(
                text = stringResource(R.string.sarpras_asset_code_room, asset.assetCode.ifBlank { "-" }, roomText),
                style = SistaTheme.typography.bodySmall,
                color = SistaTheme.colors.onSurfaceVariant,
            )
            asset.category?.takeIf { it.isNotBlank() }?.let { category ->
                Text(
                    text = category,
                    style = SistaTheme.typography.labelSmall,
                    color = SistaTheme.colors.primary,
                )
            }
        }
    }
}

@Composable
private fun DamageTicketCard(
    ticket: AssetDamageTicketItem,
    loadingPhoto: Boolean,
    onOpenPhoto: () -> Unit,
) {
    val (statusRes, statusTone) = when (ticket.status.lowercase()) {
        "investigating" -> R.string.sarpras_status_investigating to StatusTone.Info
        "repairing" -> R.string.sarpras_status_repairing to StatusTone.Warning
        "resolved" -> R.string.sarpras_status_resolved to StatusTone.Success
        "scrapped" -> R.string.sarpras_status_scrapped to StatusTone.Danger
        else -> R.string.sarpras_status_pending to StatusTone.Neutral
    }
    val priorityEnum = DamagePriority.entries.firstOrNull {
        it.apiValue == ticket.priority.lowercase()
    } ?: DamagePriority.MEDIUM

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ticket.assetName?.takeIf { it.isNotBlank() }
                            ?: ticket.assetCode?.takeIf { it.isNotBlank() }
                            ?: "-",
                        style = SistaTheme.typography.titleMedium,
                        color = SistaTheme.colors.onSurface,
                    )
                    Text(
                        text = stringResource(
                            R.string.sarpras_asset_code_room,
                            ticket.assetCode?.takeIf { it.isNotBlank() } ?: "-",
                            ticket.room?.takeIf { it.isNotBlank() } ?: "-",
                        ),
                        style = SistaTheme.typography.bodySmall,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }
                StatusPill(text = stringResource(statusRes), tone = statusTone)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                StatusPill(
                    text = stringResource(priorityEnum.labelRes),
                    tone = priorityEnum.tone,
                )
                ticket.createdAt?.takeIf { it.isNotBlank() }?.let { created ->
                    Text(
                        text = created.take(16),
                        style = SistaTheme.typography.labelSmall,
                        color = SistaTheme.colors.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
            }

            Text(
                text = ticket.issueDescription,
                style = SistaTheme.typography.bodyMedium,
                color = SistaTheme.colors.onSurface,
            )

            ticket.resolutionNotes?.takeIf { it.isNotBlank() }?.let { resolution ->
                HorizontalDivider(color = SistaTheme.colors.outlineVariant)
                Text(
                    text = stringResource(R.string.sarpras_resolution_format, resolution),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            if (ticket.hasPhoto) {
                SistaButton(
                    text = stringResource(R.string.sarpras_view_photo_btn),
                    onClick = onOpenPhoto,
                    variant = ButtonVariant.Outlined,
                    leadingIcon = Icons.Outlined.Image,
                    loading = loadingPhoto,
                )
            }
        }
    }
}

@androidx.annotation.OptIn(markerClass = [ExperimentalGetImage::class])
@Composable
private fun AssetQrCameraPreview(
    onCodeScanned: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestCallback by rememberUpdatedState(onCodeScanned)
    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        )
    }
    var delivered by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { scanner.close() }
            runCatching { executor.shutdown() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.25f)
            .clip(SistaTheme.shapes.medium)
            .background(Color.Black),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener(
                    {
                        val provider = runCatching { providerFuture.get() }.getOrNull() ?: return@addListener
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        analysis.setAnalyzer(executor) { imageProxy ->
                            val mediaImage = imageProxy.image
                            if (mediaImage != null && !delivered) {
                                val input = InputImage.fromMediaImage(
                                    mediaImage,
                                    imageProxy.imageInfo.rotationDegrees,
                                )
                                scanner.process(input)
                                    .addOnSuccessListener { barcodes ->
                                        val value = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                                        if (!value.isNullOrBlank() && !delivered) {
                                            delivered = true
                                            latestCallback(value)
                                        }
                                    }
                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            } else {
                                imageProxy.close()
                            }
                        }
                        runCatching {
                            provider.unbindAll()
                            provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis,
                            )
                        }
                    },
                    ContextCompat.getMainExecutor(context),
                )
                previewView
            },
        )
    }
}

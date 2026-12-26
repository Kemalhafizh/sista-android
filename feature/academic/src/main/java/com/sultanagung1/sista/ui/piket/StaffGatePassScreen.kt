package com.sultanagung1.sista.ui.piket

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.sultanagung1.sista.core.designsystem.SulaonePullToRefreshBox
import com.sultanagung1.sista.core.designsystem.SulaoneQrCode
import com.sultanagung1.sista.core.ui.component.ButtonVariant
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.FilterChipFlowRow
import com.sultanagung1.sista.core.ui.component.InlineBanner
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
import com.sultanagung1.sista.core.ui.theme.tabular
import com.sultanagung1.sista.data.model.StudentGatePassDto
import com.sultanagung1.sista.feature.academic.R
import java.util.concurrent.Executors

private enum class StaffGatePassTab(@param:StringRes val labelRes: Int) {
    LIST(R.string.gp_tab_list),
    SCAN(R.string.gp_tab_scan),
    TARDY(R.string.gp_tab_tardy),
    CREATE(R.string.gp_tab_create),
}

private enum class GatePassTypeOption(
    val apiValue: String?,
    @param:StringRes val labelRes: Int,
) {
    ALL(null, R.string.gp_filter_all),
    IZIN_KELUAR("izin_keluar", R.string.gp_type_izin_keluar),
    DISPENSASI("dispensasi_lomba", R.string.gp_type_dispensasi_lomba),
    PULANG_UKS("pulang_sakit_uks", R.string.gp_type_pulang_sakit_uks),
}

private enum class GatePassStatusFilter(
    val apiValue: String?,
    @param:StringRes val labelRes: Int,
) {
    ALL(null, R.string.gp_filter_all),
    REQUESTED("requested", R.string.gp_status_requested),
    APPROVED("approved", R.string.gp_status_approved),
    CHECKED_OUT("checked_out", R.string.gp_status_checked_out),
    RETURNED("returned", R.string.gp_status_returned),
}

@Composable
fun StaffGatePassScreen(
    viewModel: StaffGatePassViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    StaffGatePassContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.refreshAll()
        },
        onSelectStatusFilter = viewModel::setStatusFilter,
        onSelectTypeFilter = viewModel::setTypeFilter,
        onCreatePass = viewModel::createGatePass,
        onApprovePass = { key -> viewModel.approveGatePass(key) },
        onRejectPass = viewModel::rejectGatePass,
        onVerifyExit = viewModel::verifyGateExit,
        onVerifyReturn = viewModel::verifyGateReturn,
        onRecordTardy = viewModel::recordMorningTardy,
        onDismissFeedback = viewModel::dismissFeedback,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun StaffGatePassContent(
    state: StaffGatePassUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onSelectStatusFilter: (String?) -> Unit,
    onSelectTypeFilter: (String?) -> Unit,
    onCreatePass: (
        studentIdentifier: String,
        passType: String,
        reason: String,
        destination: String?,
        pickupName: String?,
        pickupRelation: String?,
        onSuccess: () -> Unit,
    ) -> Unit,
    onApprovePass: (passKey: String) -> Unit,
    onRejectPass: (passKey: String, reason: String, onSuccess: () -> Unit) -> Unit,
    onVerifyExit: (qrPayload: String, notes: String?) -> Unit,
    onVerifyReturn: (qrPayload: String, notes: String?) -> Unit,
    onRecordTardy: (studentIdentifier: String, lateMinutes: Int, reason: String?, onSuccess: () -> Unit) -> Unit,
    onDismissFeedback: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val availableTabs = remember(state.permissions.canVerifyGate) {
        if (state.permissions.canVerifyGate) {
            StaffGatePassTab.entries
        } else {
            listOf(StaffGatePassTab.LIST, StaffGatePassTab.CREATE)
        }
    }
    var selectedTab by rememberSaveable { mutableStateOf(StaffGatePassTab.LIST) }
    var qrPreviewPass by remember { mutableStateOf<StudentGatePassDto?>(null) }
    var rejectTarget by remember { mutableStateOf<StudentGatePassDto?>(null) }

    val tabLabels = StaffGatePassTab.entries.associateWith { stringResource(it.labelRes) }
    val statusFilterLabels = GatePassStatusFilter.entries.associateWith { stringResource(it.labelRes) }
    val typeFilterLabels = GatePassTypeOption.entries.associateWith { stringResource(it.labelRes) }
    val createTypeOptions = remember {
        listOf(GatePassTypeOption.IZIN_KELUAR, GatePassTypeOption.DISPENSASI, GatePassTypeOption.PULANG_UKS)
    }

    LaunchedEffect(availableTabs) {
        if (selectedTab !in availableTabs) {
            selectedTab = StaffGatePassTab.LIST
        }
    }

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.gp_staff_title),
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
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("staff_gate_pass_list"),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.sm,
                        bottom = Spacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    item(key = "tabs") {
                        FilterChipFlowRow(
                            options = availableTabs,
                            selected = selectedTab,
                            onSelect = { selectedTab = it },
                            label = { tabLabels[it].orEmpty() },
                        )
                    }

                    state.feedback?.let { fb ->
                        item(key = "feedback") {
                            val msg = when (fb) {
                                StaffGatePassFeedback.Created -> stringResource(R.string.gp_fb_created)
                                StaffGatePassFeedback.Approved -> stringResource(R.string.gp_fb_approved)
                                StaffGatePassFeedback.Rejected -> stringResource(R.string.gp_fb_rejected)
                                StaffGatePassFeedback.ExitVerified -> stringResource(R.string.gp_fb_exit_verified)
                                StaffGatePassFeedback.ReturnVerified -> stringResource(R.string.gp_fb_return_verified)
                                StaffGatePassFeedback.TardyRecorded -> stringResource(R.string.gp_fb_tardy_recorded)
                            }
                            InlineBanner(
                                message = msg,
                                tone = StatusTone.Success,
                                onDismiss = onDismissFeedback,
                            )
                        }
                    }

                    state.lastTardyResult?.takeIf { it.thresholdReached }?.let { tardyRes ->
                        item(key = "tardy_threshold_banner") {
                            InlineBanner(
                                title = stringResource(R.string.gp_tardy_threshold_title),
                                message = if (tardyRes.disciplineLogCreated) {
                                    stringResource(
                                        R.string.gp_tardy_threshold_body,
                                        tardyRes.monthlyTardyCount,
                                        tardyRes.monthlyThreshold,
                                    )
                                } else {
                                    stringResource(
                                        R.string.gp_tardy_threshold_no_log,
                                        tardyRes.monthlyTardyCount,
                                        tardyRes.monthlyThreshold,
                                    )
                                },
                                tone = StatusTone.Warning,
                            )
                        }
                    }

                    state.actionErrorMessage?.let { err ->
                        item(key = "action_error") {
                            InlineBanner(
                                message = err,
                                tone = StatusTone.Danger,
                                onDismiss = onDismissFeedback,
                            )
                        }
                    }

                    when (selectedTab) {
                        StaffGatePassTab.LIST -> {
                            item(key = "status_filters") {
                                val currentStatus = GatePassStatusFilter.entries.firstOrNull {
                                    it.apiValue == state.selectedStatusFilter
                                } ?: GatePassStatusFilter.ALL
                                FilterChipFlowRow(
                                    options = GatePassStatusFilter.entries,
                                    selected = currentStatus,
                                    onSelect = { onSelectStatusFilter(it.apiValue) },
                                    label = { statusFilterLabels[it].orEmpty() },
                                )
                            }
                            item(key = "type_filters") {
                                val currentType = GatePassTypeOption.entries.firstOrNull {
                                    it.apiValue == state.selectedTypeFilter
                                } ?: GatePassTypeOption.ALL
                                FilterChipFlowRow(
                                    options = GatePassTypeOption.entries,
                                    selected = currentType,
                                    onSelect = { onSelectTypeFilter(it.apiValue) },
                                    label = { typeFilterLabels[it].orEmpty() },
                                )
                            }
                            when {
                                state.isLoading && state.passes.isEmpty() -> {
                                    item(key = "loading") { SkeletonList(rows = 3) }
                                }
                                state.passes.isEmpty() && state.errorMessage != null -> {
                                    item(key = "error") {
                                        ErrorState(
                                            title = stringResource(R.string.gp_error_title),
                                            body = state.errorMessage,
                                            onRetry = onRefresh,
                                        )
                                    }
                                }
                                state.passes.isEmpty() -> {
                                    item(key = "empty") {
                                        EmptyState(
                                            title = stringResource(R.string.gp_empty_title),
                                            body = stringResource(R.string.gp_empty_body),
                                            icon = Icons.Outlined.Badge,
                                        )
                                    }
                                }
                                else -> {
                                    items(state.passes, key = { "gp_${it.id}" }) { pass ->
                                        StaffGatePassCard(
                                            pass = pass,
                                            canManageDuty = state.permissions.canManageDuty,
                                            currentUserId = state.currentUserId,
                                            isMutating = state.isMutating,
                                            onShowQr = { qrPreviewPass = pass },
                                            onApprove = { onApprovePass(pass.uuid.ifBlank { pass.id.toString() }) },
                                            onRejectClick = { rejectTarget = pass },
                                        )
                                    }
                                }
                            }
                        }

                        StaffGatePassTab.SCAN -> {
                            item(key = "gate_scan_panel") {
                                GateQrScannerPanel(
                                    isMutating = state.isMutating,
                                    onVerifyExit = onVerifyExit,
                                    onVerifyReturn = onVerifyReturn,
                                )
                            }
                        }

                        StaffGatePassTab.TARDY -> {
                            item(key = "tardy_form") {
                                MorningTardyFormCard(
                                    isMutating = state.isMutating,
                                    onSubmit = onRecordTardy,
                                )
                            }
                            items(state.morningTardies, key = { "tardy_${it.id}" }) { tardy ->
                                SistaCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = listOfNotNull(tardy.studentName, tardy.classroomName).joinToString(" · "),
                                                style = SistaTheme.typography.titleSmall,
                                                modifier = Modifier.weight(1f),
                                            )
                                            tardy.lateMinutes?.let { mins ->
                                                StatusPill(
                                                    text = stringResource(R.string.gp_tardy_minutes_chip, mins),
                                                    tone = StatusTone.Warning,
                                                )
                                            }
                                        }
                                        if (tardy.reason.isNotBlank()) {
                                            Text(
                                                text = tardy.reason,
                                                style = SistaTheme.typography.bodySmall,
                                                color = SistaTheme.colors.onSurfaceVariant,
                                            )
                                        }
                                        if (tardy.disciplineLogId != null) {
                                            StatusPill(
                                                text = stringResource(R.string.gp_bk_point_badge),
                                                tone = StatusTone.Danger,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        StaffGatePassTab.CREATE -> {
                            item(key = "create_form") {
                                CreateGatePassCard(
                                    typeOptions = createTypeOptions,
                                    typeLabels = typeFilterLabels,
                                    isMutating = state.isMutating,
                                    onCreatePass = { studentId, type, reason, dest, pickup, relation, onDone ->
                                        onCreatePass(studentId, type, reason, dest, pickup, relation) {
                                            onDone()
                                            selectedTab = StaffGatePassTab.LIST
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        qrPreviewPass?.let { pass ->
            AlertDialog(
                onDismissRequest = { qrPreviewPass = null },
                title = { Text(stringResource(R.string.gp_qr_dialog_title)) },
                text = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SulaoneQrCode(
                            payload = pass.verifyUrl?.takeIf { it.isNotBlank() } ?: pass.qrToken,
                            modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth(),
                            contentDescription = stringResource(R.string.gp_qr_cd),
                        )
                        Text(
                            text = listOfNotNull(pass.studentName, pass.classroomName).joinToString(" · "),
                            style = SistaTheme.typography.titleSmall,
                        )
                        Text(
                            text = pass.qrToken,
                            style = SistaTheme.typography.labelMedium.tabular(),
                            color = SistaTheme.colors.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    SistaButton(
                        text = stringResource(R.string.gp_close_btn),
                        onClick = { qrPreviewPass = null },
                        variant = ButtonVariant.Text,
                    )
                },
            )
        }

        rejectTarget?.let { pass ->
            var reason by rememberSaveable(pass.id) { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { rejectTarget = null },
                title = { Text(stringResource(R.string.gp_reject_dialog_title)) },
                text = {
                    SistaTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = stringResource(R.string.gp_reject_reason_label),
                        singleLine = false,
                        minLines = 2,
                    )
                },
                confirmButton = {
                    SistaButton(
                        text = stringResource(R.string.gp_reject_btn),
                        onClick = {
                            val key = pass.uuid.ifBlank { pass.id.toString() }
                            onRejectPass(key, reason) { rejectTarget = null }
                        },
                        variant = ButtonVariant.Danger,
                        enabled = reason.isNotBlank() && !state.isMutating,
                        loading = state.isMutating,
                    )
                },
                dismissButton = {
                    SistaButton(
                        text = stringResource(R.string.piket_cancel_btn),
                        onClick = { rejectTarget = null },
                        variant = ButtonVariant.Text,
                    )
                },
            )
        }
    }
}

@Composable
private fun StaffGatePassCard(
    pass: StudentGatePassDto,
    canManageDuty: Boolean,
    currentUserId: Long?,
    isMutating: Boolean,
    onShowQr: () -> Unit,
    onApprove: () -> Unit,
    onRejectClick: () -> Unit,
) {
    val (statusLabel, statusTone) = gatePassStatusUi(pass.status)
    val typeLabel = pass.passTypeLabel?.takeIf { it.isNotBlank() } ?: gatePassTypeLabel(pass.passType)
    val canApproveThis = canManageDuty &&
        pass.status == "requested" &&
        (currentUserId == null || pass.requestedBy == null || pass.requestedBy != currentUserId)
    val canRejectThis = canManageDuty && (pass.status == "requested" || pass.status == "approved")

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                StatusPill(text = statusLabel, tone = statusTone)
                StatusPill(text = typeLabel, tone = StatusTone.Neutral)
            }
            Text(
                text = listOfNotNull(pass.studentName, pass.classroomName).joinToString(" · "),
                style = SistaTheme.typography.titleMedium,
            )
            if (pass.reason.isNotBlank()) {
                Text(
                    text = pass.reason,
                    style = SistaTheme.typography.bodyMedium,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
            if (pass.qrToken.isNotBlank()) {
                Text(
                    text = pass.qrToken,
                    style = SistaTheme.typography.labelSmall.tabular(),
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                if (pass.qrToken.isNotBlank()) {
                    SistaButton(
                        text = stringResource(R.string.gp_show_qr_btn),
                        onClick = onShowQr,
                        variant = ButtonVariant.Outlined,
                        leadingIcon = Icons.Outlined.QrCode2,
                    )
                }
                if (canApproveThis) {
                    SistaButton(
                        text = stringResource(R.string.gp_approve_btn),
                        onClick = onApprove,
                        enabled = !isMutating,
                    )
                }
                if (canRejectThis) {
                    SistaButton(
                        text = stringResource(R.string.gp_reject_btn),
                        onClick = onRejectClick,
                        variant = ButtonVariant.Danger,
                        enabled = !isMutating,
                    )
                }
            }
        }
    }
}

@Composable
private fun GateQrScannerPanel(
    isMutating: Boolean,
    onVerifyExit: (qrPayload: String, notes: String?) -> Unit,
    onVerifyReturn: (qrPayload: String, notes: String?) -> Unit,
) {
    val context = LocalContext.current
    var cameraActive by rememberSaveable { mutableStateOf(false) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    var tokenInput by rememberSaveable { mutableStateOf("") }
    var notesInput by rememberSaveable { mutableStateOf("") }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionDenied = !granted
        cameraActive = granted
    }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            SistaButton(
                text = stringResource(
                    if (cameraActive) R.string.gp_scan_stop_camera else R.string.gp_scan_open_camera
                ),
                onClick = {
                    if (cameraActive) {
                        cameraActive = false
                    } else {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            permissionDenied = false
                            cameraActive = true
                        } else {
                            cameraLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                },
                variant = ButtonVariant.Secondary,
                leadingIcon = Icons.Outlined.QrCodeScanner,
                fullWidth = true,
            )

            if (permissionDenied) {
                InlineBanner(
                    message = stringResource(R.string.gp_scan_camera_denied),
                    tone = StatusTone.Warning,
                )
            }

            if (cameraActive) {
                GatePassQrCameraPreview(
                    onCodeScanned = { rawCode ->
                        tokenInput = StaffGatePassViewModel.extractGatePassToken(rawCode)
                        cameraActive = false
                    },
                )
            }

            SistaTextField(
                value = tokenInput,
                onValueChange = { tokenInput = it },
                label = stringResource(R.string.gp_scan_token_label),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            )
            SistaTextField(
                value = notesInput,
                onValueChange = { notesInput = it },
                label = stringResource(R.string.piket_notes_label),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                SistaButton(
                    text = stringResource(R.string.gp_verify_exit_btn),
                    onClick = { onVerifyExit(tokenInput, notesInput) },
                    enabled = tokenInput.isNotBlank() && !isMutating,
                    loading = isMutating,
                    modifier = Modifier.weight(1f),
                )
                SistaButton(
                    text = stringResource(R.string.gp_verify_return_btn),
                    onClick = { onVerifyReturn(tokenInput, notesInput) },
                    variant = ButtonVariant.Secondary,
                    enabled = tokenInput.isNotBlank() && !isMutating,
                    loading = isMutating,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MorningTardyFormCard(
    isMutating: Boolean,
    onSubmit: (studentIdentifier: String, lateMinutes: Int, reason: String?, onSuccess: () -> Unit) -> Unit,
) {
    var studentId by rememberSaveable { mutableStateOf("") }
    var minutesText by rememberSaveable { mutableStateOf("10") }
    var reason by rememberSaveable { mutableStateOf("") }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            SistaTextField(
                value = studentId,
                onValueChange = { studentId = it },
                label = stringResource(R.string.gp_student_id_label),
            )
            SistaTextField(
                value = minutesText,
                onValueChange = { minutesText = it.filter(Char::isDigit) },
                label = stringResource(R.string.gp_tardy_minutes_label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            SistaTextField(
                value = reason,
                onValueChange = { reason = it },
                label = stringResource(R.string.gp_reason_label),
            )
            val mins = minutesText.toIntOrNull()
            SistaButton(
                text = stringResource(R.string.gp_tardy_submit_btn),
                onClick = {
                    if (mins != null && mins > 0) {
                        onSubmit(studentId, mins, reason) {
                            studentId = ""
                            reason = ""
                        }
                    }
                },
                loading = isMutating,
                enabled = studentId.isNotBlank() && mins != null && mins > 0 && !isMutating,
                fullWidth = true,
            )
        }
    }
}

@Composable
private fun CreateGatePassCard(
    typeOptions: List<GatePassTypeOption>,
    typeLabels: Map<GatePassTypeOption, String>,
    isMutating: Boolean,
    onCreatePass: (
        studentIdentifier: String,
        passType: String,
        reason: String,
        destination: String?,
        pickupName: String?,
        pickupRelation: String?,
        onSuccess: () -> Unit,
    ) -> Unit,
) {
    var studentId by rememberSaveable { mutableStateOf("") }
    var selectedType by rememberSaveable { mutableStateOf(GatePassTypeOption.IZIN_KELUAR) }
    var reason by rememberSaveable { mutableStateOf("") }
    var destination by rememberSaveable { mutableStateOf("") }
    var pickupName by rememberSaveable { mutableStateOf("") }
    var pickupRelation by rememberSaveable { mutableStateOf("") }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            SistaTextField(
                value = studentId,
                onValueChange = { studentId = it },
                label = stringResource(R.string.gp_student_id_label),
            )
            FilterChipFlowRow(
                options = typeOptions,
                selected = selectedType,
                onSelect = { selectedType = it },
                label = { typeLabels[it].orEmpty() },
            )
            SistaTextField(
                value = reason,
                onValueChange = { reason = it },
                label = stringResource(R.string.gp_reason_label),
                singleLine = false,
                minLines = 2,
            )
            SistaTextField(
                value = destination,
                onValueChange = { destination = it },
                label = stringResource(R.string.gp_destination_label),
            )
            SistaTextField(
                value = pickupName,
                onValueChange = { pickupName = it },
                label = stringResource(R.string.gp_pickup_label),
            )
            SistaTextField(
                value = pickupRelation,
                onValueChange = { pickupRelation = it },
                label = stringResource(R.string.gp_pickup_relation_label),
            )
            SistaButton(
                text = stringResource(R.string.gp_create_submit_btn),
                onClick = {
                    onCreatePass(
                        studentId,
                        selectedType.apiValue ?: "izin_keluar",
                        reason,
                        destination.takeIf { it.isNotBlank() },
                        pickupName.takeIf { it.isNotBlank() },
                        pickupRelation.takeIf { it.isNotBlank() },
                    ) {
                        studentId = ""
                        reason = ""
                        destination = ""
                        pickupName = ""
                        pickupRelation = ""
                    }
                },
                loading = isMutating,
                enabled = studentId.isNotBlank() && reason.isNotBlank() && !isMutating,
                fullWidth = true,
            )
        }
    }
}

@Composable
internal fun gatePassStatusUi(status: String): Pair<String, StatusTone> = when (status) {
    "approved" -> stringResource(R.string.gp_status_approved) to StatusTone.Brand
    "checked_out" -> stringResource(R.string.gp_status_checked_out) to StatusTone.Warning
    "returned" -> stringResource(R.string.gp_status_returned) to StatusTone.Success
    "closed" -> stringResource(R.string.gp_status_closed) to StatusTone.Neutral
    "rejected" -> stringResource(R.string.gp_status_rejected) to StatusTone.Danger
    else -> stringResource(R.string.gp_status_requested) to StatusTone.Info
}

@Composable
internal fun gatePassTypeLabel(passType: String): String = when (passType) {
    "dispensasi_lomba" -> stringResource(R.string.gp_type_dispensasi_lomba)
    "pulang_sakit_uks" -> stringResource(R.string.gp_type_pulang_sakit_uks)
    "keterlambatan_masuk" -> stringResource(R.string.gp_type_tardy)
    else -> stringResource(R.string.gp_type_izin_keluar)
}

@androidx.annotation.OptIn(markerClass = [ExperimentalGetImage::class])
@Composable
private fun GatePassQrCameraPreview(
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
    var boundProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var boundPreview by remember { mutableStateOf<Preview?>(null) }
    var boundAnalysis by remember { mutableStateOf<ImageAnalysis?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { boundAnalysis?.clearAnalyzer() }
            runCatching {
                val p = boundPreview
                val a = boundAnalysis
                if (p != null && a != null) {
                    boundProvider?.unbind(p, a)
                } else {
                    boundProvider?.unbindAll()
                }
            }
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
                        boundProvider = provider
                        boundPreview = preview
                        boundAnalysis = analysis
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

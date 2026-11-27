package com.sultanagung1.sista.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.sultanagung1.sista.core.designsystem.SulaonePullToRefreshBox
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
import com.sultanagung1.sista.data.model.ProfileChangeRequestItem
import com.sultanagung1.sista.data.model.ProfileChangeTarget
import com.sultanagung1.sista.data.model.UploadFilePayload
import com.sultanagung1.sista.feature.profile.R
import kotlinx.coroutines.launch

@Composable
fun ProfileChangeRequestsScreen(
    viewModel: ProfileChangeRequestsViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    ProfileChangeRequestsContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.load()
        },
        onRetry = viewModel::load,
        onSubmit = viewModel::submit,
        onCancelRequest = viewModel::cancelRequest,
        onOpenEvidence = viewModel::openEvidence,
        onDismissPreview = viewModel::dismissPreview,
        onClearSubmitError = viewModel::clearSubmitError,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun ProfileChangeRequestsContent(
    state: ProfileChangeRequestsUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSubmit: (
        targetType: String,
        targetId: Long?,
        fieldName: String,
        newValue: String,
        reason: String?,
        evidence: UploadFilePayload,
        onSuccess: () -> Unit,
    ) -> Unit,
    onCancelRequest: (ProfileChangeRequestItem) -> Unit,
    onOpenEvidence: (ProfileChangeRequestItem) -> Unit,
    onDismissPreview: () -> Unit,
    onClearSubmitError: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showForm by rememberSaveable { mutableStateOf(false) }
    var selectedTargetIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedFieldKey by rememberSaveable { mutableStateOf("") }
    var newValue by rememberSaveable { mutableStateOf("") }
    var reason by rememberSaveable { mutableStateOf("") }
    var selectedEvidence by remember { mutableStateOf<UploadFilePayload?>(null) }
    var localErrorRes by remember { mutableStateOf<Int?>(null) }

    val targets = state.targets
    val activeTarget = targets.getOrNull(selectedTargetIndex.coerceIn(0, (targets.size - 1).coerceAtLeast(0)))
    val fieldKeys = remember(activeTarget) { activeTarget?.fields?.keys?.toList().orEmpty() }

    LaunchedEffect(activeTarget, fieldKeys) {
        if (fieldKeys.isNotEmpty() && selectedFieldKey !in fieldKeys) {
            selectedFieldKey = fieldKeys.first()
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            when (val picked = AttachmentPickerReader.read(context, uri)) {
                is PickedAttachmentResult.Ready -> {
                    selectedEvidence = picked.payload
                    localErrorRes = null
                    onClearSubmitError()
                }
                PickedAttachmentResult.TooLarge -> localErrorRes = R.string.pcr_err_file_too_large
                PickedAttachmentResult.UnsupportedFormat -> localErrorRes = R.string.pcr_err_file_format
                PickedAttachmentResult.Unreadable -> localErrorRes = R.string.pcr_err_file_unreadable
            }
        }
    }

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.pcr_title),
                    subtitle = stringResource(R.string.pcr_subtitle),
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
                    .padding(padding)
                    .testTag("profile_change_requests_root"),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.md,
                        bottom = Spacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    item(key = "intro") {
                        InlineBanner(
                            message = stringResource(R.string.pcr_intro_banner),
                            tone = StatusTone.Info,
                        )
                    }

                    state.actionSuccessKind?.let { feedback ->
                        item(key = "feedback") {
                            InlineBanner(
                                message = stringResource(
                                    when (feedback) {
                                        ProfileChangeFeedback.Submitted -> R.string.pcr_submitted_feedback
                                        ProfileChangeFeedback.Cancelled -> R.string.pcr_cancelled_feedback
                                    }
                                ),
                                tone = StatusTone.Success,
                            )
                        }
                    }

                    if (state.errorMessage != null && (state.targets.isNotEmpty() || state.requests.isNotEmpty())) {
                        item(key = "error_banner") {
                            InlineBanner(
                                message = state.errorMessage,
                                tone = StatusTone.Danger,
                            )
                        }
                    }

                    if (activeTarget != null) {
                        item(key = "toggle_form") {
                            SistaButton(
                                text = stringResource(if (showForm) R.string.pcr_hide_form_btn else R.string.pcr_new_request_btn),
                                onClick = {
                                    showForm = !showForm
                                    localErrorRes = null
                                    onClearSubmitError()
                                },
                                variant = if (showForm) ButtonVariant.Outlined else ButtonVariant.Primary,
                                leadingIcon = if (showForm) Icons.Outlined.Close else Icons.Outlined.Add,
                                fullWidth = true,
                            )
                        }
                    }

                    if (showForm && activeTarget != null && fieldKeys.isNotEmpty()) {
                        item(key = "form") {
                            IdentityChangeFormCard(
                                targets = targets,
                                activeTarget = activeTarget,
                                fieldKeys = fieldKeys,
                                selectedFieldKey = selectedFieldKey,
                                newValue = newValue,
                                reason = reason,
                                selectedEvidence = selectedEvidence,
                                isSubmitting = state.isSubmitting,
                                localErrorRes = localErrorRes,
                                serverErrorMessage = state.submitErrorMessage,
                                onSelectTarget = { target ->
                                    selectedTargetIndex = targets.indexOf(target).coerceAtLeast(0)
                                    localErrorRes = null
                                    onClearSubmitError()
                                },
                                onSelectField = { key ->
                                    selectedFieldKey = key
                                    localErrorRes = null
                                    onClearSubmitError()
                                },
                                onNewValueChange = {
                                    newValue = it
                                    localErrorRes = null
                                    onClearSubmitError()
                                },
                                onReasonChange = { reason = it },
                                onPickEvidence = { documentPicker.launch(AttachmentPickerReader.pickerMimeTypes) },
                                onSubmitClick = {
                                    val trimmed = newValue.trim()
                                    val currentVal = activeTarget.currentValues[selectedFieldKey]?.trim().orEmpty()
                                    val evidence = selectedEvidence
                                    when {
                                        trimmed.isEmpty() -> localErrorRes = R.string.pcr_err_empty_value
                                        trimmed == currentVal -> localErrorRes = R.string.pcr_err_same_value
                                        evidence == null -> localErrorRes = R.string.pcr_err_missing_evidence
                                        else -> {
                                            localErrorRes = null
                                            onSubmit(
                                                activeTarget.targetType,
                                                activeTarget.targetId,
                                                selectedFieldKey,
                                                trimmed,
                                                reason.trim().takeIf { it.isNotBlank() },
                                                evidence,
                                            ) {
                                                newValue = ""
                                                reason = ""
                                                selectedEvidence = null
                                                showForm = false
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }

                    item(key = "history_header") {
                        SectionHeader(title = stringResource(R.string.pcr_history_section))
                    }

                    when {
                        state.isLoading && state.requests.isEmpty() && state.targets.isEmpty() -> {
                            item(key = "loading") { SkeletonList(rows = 4) }
                        }
                        state.errorMessage != null && state.requests.isEmpty() && state.targets.isEmpty() -> {
                            item(key = "error") {
                                ErrorState(
                                    title = stringResource(R.string.pcr_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRetry,
                                )
                            }
                        }
                        state.requests.isEmpty() -> {
                            item(key = "empty") {
                                EmptyState(
                                    title = stringResource(R.string.pcr_empty_title),
                                    body = stringResource(R.string.pcr_empty_body),
                                    icon = Icons.Outlined.Badge,
                                )
                            }
                        }
                        else -> {
                            items(
                                items = state.requests,
                                key = { it.uuid.ifBlank { it.id.toString() } },
                            ) { item ->
                                val itemKey = item.uuid.ifBlank { item.id.toString() }
                                ProfileChangeRequestCard(
                                    item = item,
                                    isCancelling = state.cancellingKey == itemKey,
                                    isLoadingEvidence = state.loadingEvidenceKey == itemKey,
                                    onOpenEvidence = { onOpenEvidence(item) },
                                    onCancel = { onCancelRequest(item) },
                                )
                            }
                        }
                    }
                }
            }
        }

        state.previewDocument?.let { doc ->
            PrivateDocumentPreviewDialog(
                title = stringResource(R.string.pcr_preview_title),
                fileName = doc.fileName,
                isPdf = doc.isPdf,
                bytes = doc.bytes,
                onDismiss = onDismissPreview,
            )
        }
    }
}

@Composable
private fun IdentityChangeFormCard(
    targets: List<ProfileChangeTarget>,
    activeTarget: ProfileChangeTarget,
    fieldKeys: List<String>,
    selectedFieldKey: String,
    newValue: String,
    reason: String,
    selectedEvidence: UploadFilePayload?,
    isSubmitting: Boolean,
    @StringRes localErrorRes: Int?,
    serverErrorMessage: String?,
    onSelectTarget: (ProfileChangeTarget) -> Unit,
    onSelectField: (String) -> Unit,
    onNewValueChange: (String) -> Unit,
    onReasonChange: (String) -> Unit,
    onPickEvidence: () -> Unit,
    onSubmitClick: () -> Unit,
) {
    val activeFieldMeta = activeTarget.fields[selectedFieldKey]
    val currentVal = activeTarget.currentValues[selectedFieldKey]?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.pcr_current_empty)

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text(
                text = stringResource(R.string.pcr_form_title),
                style = SistaTheme.typography.titleMedium,
                color = SistaTheme.colors.onSurface,
            )

            if (targets.size > 1) {
                Text(
                    text = stringResource(R.string.pcr_target_label),
                    style = SistaTheme.typography.labelLarge,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
                FilterChipFlowRow(
                    options = targets,
                    selected = activeTarget,
                    onSelect = onSelectTarget,
                    label = { it.label },
                    contentPadding = PaddingValues(),
                )
            } else if (activeTarget.label.isNotBlank()) {
                Text(
                    text = activeTarget.label,
                    style = SistaTheme.typography.bodyMedium,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            Text(
                text = stringResource(R.string.pcr_field_label),
                style = SistaTheme.typography.labelLarge,
                color = SistaTheme.colors.onSurfaceVariant,
            )
            FilterChipFlowRow(
                options = fieldKeys,
                selected = selectedFieldKey,
                onSelect = onSelectField,
                label = { key -> activeTarget.fields[key]?.label ?: key },
                contentPadding = PaddingValues(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    text = stringResource(R.string.pcr_current_value_label, currentVal),
                    style = SistaTheme.typography.bodyMedium,
                    color = SistaTheme.colors.onSurface,
                )
                activeFieldMeta?.dapodikColumn?.takeIf { it.isNotBlank() }?.let { dapodik ->
                    Text(
                        text = stringResource(R.string.pcr_dapodik_sync_hint, dapodik),
                        style = SistaTheme.typography.bodySmall,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }
            }

            if (selectedFieldKey == "gender") {
                val genderOptions = listOf("L", "P")
                val maleLabel = stringResource(R.string.pcr_gender_male)
                val femaleLabel = stringResource(R.string.pcr_gender_female)
                FilterChipFlowRow(
                    options = genderOptions,
                    selected = newValue.uppercase(),
                    onSelect = onNewValueChange,
                    label = { code -> if (code == "L") maleLabel else femaleLabel },
                    contentPadding = PaddingValues(),
                )
            } else {
                SistaTextField(
                    value = newValue,
                    onValueChange = onNewValueChange,
                    label = stringResource(R.string.pcr_new_value_label),
                    helperText = if (selectedFieldKey == "birth_date") stringResource(R.string.pcr_date_format_hint) else null,
                    singleLine = selectedFieldKey != "address",
                    minLines = if (selectedFieldKey == "address") 2 else 1,
                )
            }

            SistaTextField(
                value = reason,
                onValueChange = onReasonChange,
                label = stringResource(R.string.pcr_reason_label),
                singleLine = false,
                minLines = 2,
            )

            HorizontalDivider(color = SistaTheme.colors.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    text = stringResource(R.string.pcr_evidence_label),
                    style = SistaTheme.typography.labelLarge,
                    color = SistaTheme.colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.pcr_evidence_hint),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
                if (selectedEvidence != null) {
                    val kb = (selectedEvidence.bytes.size / 1024).coerceAtLeast(1)
                    Text(
                        text = stringResource(R.string.pcr_selected_file_info, selectedEvidence.fileName, kb),
                        style = SistaTheme.typography.bodyMedium,
                        color = SistaTheme.colors.primary,
                    )
                }
                SistaButton(
                    text = stringResource(
                        if (selectedEvidence == null) R.string.pcr_pick_evidence_btn else R.string.pcr_change_evidence_btn
                    ),
                    onClick = onPickEvidence,
                    variant = ButtonVariant.Secondary,
                    leadingIcon = Icons.Outlined.AttachFile,
                )
            }

            val errorText = localErrorRes?.let { stringResource(it) } ?: serverErrorMessage
            if (errorText != null) {
                InlineBanner(
                    message = errorText,
                    tone = StatusTone.Danger,
                )
            }

            SistaButton(
                text = stringResource(R.string.pcr_submit_btn),
                onClick = onSubmitClick,
                loading = isSubmitting,
                fullWidth = true,
            )
        }
    }
}

@Composable
private fun ProfileChangeRequestCard(
    item: ProfileChangeRequestItem,
    isCancelling: Boolean,
    isLoadingEvidence: Boolean,
    onOpenEvidence: () -> Unit,
    onCancel: () -> Unit,
) {
    val (statusLabelRes, statusTone) = when (item.status.lowercase()) {
        "approved" -> R.string.pcr_status_approved to StatusTone.Success
        "rejected" -> R.string.pcr_status_rejected to StatusTone.Danger
        "cancelled" -> R.string.pcr_status_cancelled to StatusTone.Neutral
        else -> R.string.pcr_status_pending to StatusTone.Warning
    }
    val oldVal = item.oldValue?.takeIf { it.isNotBlank() } ?: stringResource(R.string.pcr_current_empty)

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    item.targetName?.takeIf { it.isNotBlank() }?.let { target ->
                        Text(
                            text = target,
                            style = SistaTheme.typography.labelSmall,
                            color = SistaTheme.colors.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = item.fieldLabel?.takeIf { it.isNotBlank() } ?: item.fieldName,
                        style = SistaTheme.typography.titleSmall,
                        color = SistaTheme.colors.onSurface,
                    )
                }
                StatusPill(
                    text = stringResource(statusLabelRes),
                    tone = statusTone,
                )
            }

            Text(
                text = stringResource(R.string.pcr_old_to_new, oldVal, item.newValue),
                style = SistaTheme.typography.bodyMedium,
                color = SistaTheme.colors.onSurface,
            )

            item.reason?.takeIf { it.isNotBlank() }?.let { itemReason ->
                Text(
                    text = stringResource(R.string.pcr_reason_item, itemReason),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            val reviewer = item.reviewedByName?.takeIf { it.isNotBlank() }
            val notes = item.reviewNotes?.takeIf { it.isNotBlank() }
            if (notes != null && reviewer != null) {
                Text(
                    text = stringResource(R.string.pcr_review_notes_item, reviewer, notes),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            } else if (reviewer != null) {
                Text(
                    text = stringResource(R.string.pcr_reviewed_by_item, reviewer),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            if (item.hasEvidence || item.status.equals("pending", ignoreCase = true)) {
                Spacer(Modifier.height(Spacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    if (item.hasEvidence) {
                        SistaButton(
                            text = stringResource(R.string.pcr_view_evidence_btn),
                            onClick = onOpenEvidence,
                            variant = ButtonVariant.Outlined,
                            leadingIcon = Icons.Outlined.Description,
                            loading = isLoadingEvidence,
                        )
                    }
                    if (item.status.equals("pending", ignoreCase = true)) {
                        SistaButton(
                            text = stringResource(R.string.pcr_cancel_btn),
                            onClick = onCancel,
                            variant = ButtonVariant.Danger,
                            loading = isCancelling,
                        )
                    }
                }
            }
        }
    }
}

package com.sultanagung1.sista.ui.parent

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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.sultanagung1.sista.core.util.DateUtils
import com.sultanagung1.sista.core.util.PickedAttachmentResult
import com.sultanagung1.sista.data.model.ParentChildItem
import com.sultanagung1.sista.data.model.StudentLeaveItem
import com.sultanagung1.sista.data.model.UploadFilePayload
import com.sultanagung1.sista.feature.parent.R
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private val ISO_DATE_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")

@Composable
fun ParentLeaveRequestsScreen(
    viewModel: ParentLeaveRequestsViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    ParentLeaveRequestsContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.loadAll()
        },
        onRetry = viewModel::loadAll,
        onSelectChild = viewModel::selectChild,
        onSubmit = viewModel::submit,
        onCancelRequest = viewModel::cancelRequest,
        onOpenAttachment = viewModel::openAttachment,
        onDismissPreview = viewModel::dismissPreview,
        onClearSubmitError = viewModel::clearSubmitError,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun ParentLeaveRequestsContent(
    state: ParentLeaveRequestsUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSelectChild: (String?) -> Unit,
    onSubmit: (
        studentUuid: String,
        type: String,
        startDate: String,
        endDate: String?,
        reason: String,
        attachment: UploadFilePayload?,
        onSuccess: () -> Unit,
    ) -> Unit,
    onCancelRequest: (StudentLeaveItem) -> Unit,
    onOpenAttachment: (StudentLeaveItem) -> Unit,
    onDismissPreview: () -> Unit,
    onClearSubmitError: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val defaultDate = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(DateUtils.nowCalendar().time)
    }

    var showForm by rememberSaveable { mutableStateOf(false) }
    var formChildUuid by rememberSaveable { mutableStateOf(state.selectedChildUuid.orEmpty()) }
    var leaveType by rememberSaveable { mutableStateOf("sakit") }
    var startDate by rememberSaveable { mutableStateOf(defaultDate) }
    var endDate by rememberSaveable { mutableStateOf("") }
    var reason by rememberSaveable { mutableStateOf("") }
    var selectedAttachment by remember { mutableStateOf<UploadFilePayload?>(null) }
    var localErrorRes by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(state.children, state.selectedChildUuid) {
        if (formChildUuid.isBlank()) {
            formChildUuid = state.selectedChildUuid ?: state.children.firstOrNull()?.uuid.orEmpty()
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            when (val picked = AttachmentPickerReader.read(context, uri)) {
                is PickedAttachmentResult.Ready -> {
                    selectedAttachment = picked.payload
                    localErrorRes = null
                    onClearSubmitError()
                }
                PickedAttachmentResult.TooLarge -> localErrorRes = R.string.plr_err_file_too_large
                PickedAttachmentResult.UnsupportedFormat -> localErrorRes = R.string.plr_err_file_format
                PickedAttachmentResult.Unreadable -> localErrorRes = R.string.plr_err_file_unreadable
            }
        }
    }

    val filteredRequests = remember(state.requests, state.selectedChildUuid) {
        val targetUuid = state.selectedChildUuid
        if (targetUuid.isNullOrBlank()) state.requests
        else state.requests.filter { it.studentUuid == null || it.studentUuid == targetUuid }
    }

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.plr_title),
                    subtitle = stringResource(R.string.plr_subtitle),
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
                    .testTag("parent_leave_requests_root"),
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
                            message = stringResource(R.string.plr_intro_banner),
                            tone = StatusTone.Info,
                        )
                    }

                    state.feedback?.let { fb ->
                        item(key = "feedback") {
                            InlineBanner(
                                message = stringResource(
                                    when (fb) {
                                        ParentLeaveFeedback.SubmittedPending -> R.string.plr_submitted_pending
                                        ParentLeaveFeedback.SubmittedAutoApproved -> R.string.plr_submitted_auto
                                        ParentLeaveFeedback.Cancelled -> R.string.plr_cancelled_feedback
                                    }
                                ),
                                tone = StatusTone.Success,
                            )
                        }
                    }

                    if (state.errorMessage != null && state.requests.isNotEmpty()) {
                        item(key = "error_banner") {
                            InlineBanner(
                                message = state.errorMessage,
                                tone = StatusTone.Danger,
                            )
                        }
                    }

                    if (state.children.size > 1) {
                        item(key = "child_filter") {
                            val allLabel = stringResource(R.string.plr_filter_all_children)
                            val filterOptions = listOf<String?>(null) + state.children.map { it.uuid }
                            FilterChipFlowRow(
                                options = filterOptions,
                                selected = state.selectedChildUuid,
                                onSelect = { uuid ->
                                    onSelectChild(uuid)
                                    if (!uuid.isNullOrBlank()) formChildUuid = uuid
                                },
                                label = { uuid ->
                                    if (uuid == null) allLabel
                                    else state.children.firstOrNull { it.uuid == uuid }?.name ?: uuid
                                },
                                contentPadding = PaddingValues(),
                            )
                        }
                    }

                    if (state.children.isNotEmpty()) {
                        item(key = "toggle_form") {
                            SistaButton(
                                text = stringResource(if (showForm) R.string.plr_hide_form_btn else R.string.plr_new_btn),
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

                    if (showForm && state.children.isNotEmpty()) {
                        item(key = "form") {
                            ParentLeaveFormCard(
                                children = state.children,
                                selectedChildUuid = formChildUuid,
                                leaveType = leaveType,
                                startDate = startDate,
                                endDate = endDate,
                                reason = reason,
                                attachment = selectedAttachment,
                                isSubmitting = state.isSubmitting,
                                localErrorRes = localErrorRes,
                                serverErrorMessage = state.submitErrorMessage,
                                onSelectChild = { formChildUuid = it },
                                onSelectType = { leaveType = it },
                                onStartDateChange = {
                                    startDate = it
                                    localErrorRes = null
                                    onClearSubmitError()
                                },
                                onEndDateChange = {
                                    endDate = it
                                    localErrorRes = null
                                    onClearSubmitError()
                                },
                                onReasonChange = {
                                    reason = it
                                    localErrorRes = null
                                    onClearSubmitError()
                                },
                                onPickAttachment = { picker.launch(AttachmentPickerReader.pickerMimeTypes) },
                                onClearAttachment = { selectedAttachment = null },
                                onSubmitClick = {
                                    val startTrimmed = startDate.trim()
                                    val endTrimmed = endDate.trim().takeIf { it.isNotBlank() }
                                    val reasonTrimmed = reason.trim()
                                    when {
                                        formChildUuid.isBlank() -> localErrorRes = R.string.plr_err_no_child
                                        !ISO_DATE_REGEX.matches(startTrimmed) -> localErrorRes = R.string.plr_err_invalid_start_date
                                        endTrimmed != null && (!ISO_DATE_REGEX.matches(endTrimmed) || endTrimmed < startTrimmed) ->
                                            localErrorRes = R.string.plr_err_invalid_end_date
                                        reasonTrimmed.isEmpty() -> localErrorRes = R.string.plr_err_empty_reason
                                        else -> {
                                            localErrorRes = null
                                            onSubmit(
                                                formChildUuid,
                                                leaveType,
                                                startTrimmed,
                                                endTrimmed,
                                                reasonTrimmed,
                                                selectedAttachment,
                                            ) {
                                                endDate = ""
                                                reason = ""
                                                selectedAttachment = null
                                                showForm = false
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }

                    item(key = "history_header") {
                        SectionHeader(title = stringResource(R.string.plr_history_section))
                    }

                    when {
                        state.isLoading && state.requests.isEmpty() -> {
                            item(key = "loading") { SkeletonList(rows = 4) }
                        }
                        state.errorMessage != null && state.requests.isEmpty() -> {
                            item(key = "error") {
                                ErrorState(
                                    title = stringResource(R.string.plr_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRetry,
                                )
                            }
                        }
                        filteredRequests.isEmpty() -> {
                            item(key = "empty") {
                                EmptyState(
                                    title = stringResource(R.string.plr_empty_title),
                                    body = stringResource(R.string.plr_empty_body),
                                    icon = Icons.Outlined.EventAvailable,
                                )
                            }
                        }
                        else -> {
                            items(
                                items = filteredRequests,
                                key = { it.uuid.ifBlank { it.id.toString() } },
                            ) { item ->
                                val key = item.uuid.ifBlank { item.id.toString() }
                                ParentLeaveItemCard(
                                    item = item,
                                    isCancelling = state.cancellingKey == key,
                                    isLoadingAttachment = state.loadingAttachmentKey == key,
                                    onOpenAttachment = { onOpenAttachment(item) },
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
                title = stringResource(R.string.plr_preview_title),
                fileName = doc.fileName,
                isPdf = doc.isPdf,
                bytes = doc.bytes,
                onDismiss = onDismissPreview,
            )
        }
    }
}

@Composable
private fun ParentLeaveFormCard(
    children: List<ParentChildItem>,
    selectedChildUuid: String,
    leaveType: String,
    startDate: String,
    endDate: String,
    reason: String,
    attachment: UploadFilePayload?,
    isSubmitting: Boolean,
    @StringRes localErrorRes: Int?,
    serverErrorMessage: String?,
    onSelectChild: (String) -> Unit,
    onSelectType: (String) -> Unit,
    onStartDateChange: (String) -> Unit,
    onEndDateChange: (String) -> Unit,
    onReasonChange: (String) -> Unit,
    onPickAttachment: () -> Unit,
    onClearAttachment: () -> Unit,
    onSubmitClick: () -> Unit,
) {
    val sakitLabel = stringResource(R.string.plr_type_sakit)
    val izinLabel = stringResource(R.string.plr_type_izin)

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Text(
                text = stringResource(R.string.plr_form_title),
                style = SistaTheme.typography.titleMedium,
                color = SistaTheme.colors.onSurface,
            )

            if (children.size > 1) {
                Text(
                    text = stringResource(R.string.plr_child_label),
                    style = SistaTheme.typography.labelLarge,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
                FilterChipFlowRow(
                    options = children.map { it.uuid },
                    selected = selectedChildUuid,
                    onSelect = onSelectChild,
                    label = { uuid ->
                        val child = children.firstOrNull { it.uuid == uuid }
                        if (child != null) {
                            child.classroom?.takeIf { it.isNotBlank() }?.let { "${child.name} · $it" } ?: child.name
                        } else uuid
                    },
                    contentPadding = PaddingValues(),
                )
            } else {
                children.firstOrNull()?.let { single ->
                    Text(
                        text = single.classroom?.takeIf { it.isNotBlank() }?.let { "${single.name} · $it" } ?: single.name,
                        style = SistaTheme.typography.bodyMedium,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = stringResource(R.string.plr_type_label),
                style = SistaTheme.typography.labelLarge,
                color = SistaTheme.colors.onSurfaceVariant,
            )
            FilterChipFlowRow(
                options = listOf("sakit", "izin"),
                selected = leaveType,
                onSelect = onSelectType,
                label = { code -> if (code == "sakit") sakitLabel else izinLabel },
                contentPadding = PaddingValues(),
            )

            SistaTextField(
                value = startDate,
                onValueChange = onStartDateChange,
                label = stringResource(R.string.plr_start_date_label),
            )

            SistaTextField(
                value = endDate,
                onValueChange = onEndDateChange,
                label = stringResource(R.string.plr_end_date_label),
                helperText = stringResource(R.string.plr_date_helper),
            )

            SistaTextField(
                value = reason,
                onValueChange = onReasonChange,
                label = stringResource(R.string.plr_reason_label),
                singleLine = false,
                minLines = 3,
            )

            HorizontalDivider(color = SistaTheme.colors.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    text = stringResource(R.string.plr_attachment_label),
                    style = SistaTheme.typography.labelLarge,
                    color = SistaTheme.colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.plr_attachment_hint),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
                if (attachment != null) {
                    val kb = (attachment.bytes.size / 1024).coerceAtLeast(1)
                    Text(
                        text = stringResource(R.string.plr_selected_file_info, attachment.fileName, kb),
                        style = SistaTheme.typography.bodyMedium,
                        color = SistaTheme.colors.primary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SistaButton(
                        text = stringResource(
                            if (attachment == null) R.string.plr_pick_attachment_btn else R.string.plr_change_attachment_btn
                        ),
                        onClick = onPickAttachment,
                        variant = ButtonVariant.Secondary,
                        leadingIcon = Icons.Outlined.AttachFile,
                    )
                    if (attachment != null) {
                        SistaButton(
                            text = stringResource(R.string.plr_clear_attachment_btn),
                            onClick = onClearAttachment,
                            variant = ButtonVariant.Text,
                        )
                    }
                }
            }

            val errorText = localErrorRes?.let { stringResource(it) } ?: serverErrorMessage
            if (errorText != null) {
                InlineBanner(
                    message = errorText,
                    tone = StatusTone.Danger,
                )
            }

            SistaButton(
                text = stringResource(R.string.plr_submit_btn),
                onClick = onSubmitClick,
                loading = isSubmitting,
                fullWidth = true,
            )
        }
    }
}

@Composable
private fun ParentLeaveItemCard(
    item: StudentLeaveItem,
    isCancelling: Boolean,
    isLoadingAttachment: Boolean,
    onOpenAttachment: () -> Unit,
    onCancel: () -> Unit,
) {
    val (statusRes, statusTone) = when (item.status.lowercase()) {
        "approved" -> R.string.plr_status_approved to StatusTone.Success
        "auto_approved" -> R.string.plr_status_auto_approved to StatusTone.Success
        "rejected" -> R.string.plr_status_rejected to StatusTone.Danger
        "cancelled" -> R.string.plr_status_cancelled to StatusTone.Neutral
        "revoked" -> R.string.plr_status_revoked to StatusTone.Danger
        else -> R.string.plr_status_pending to StatusTone.Warning
    }
    val typeLabel = stringResource(
        if (item.type.equals("sakit", ignoreCase = true)) R.string.plr_type_sakit else R.string.plr_type_izin
    )
    val days = item.daysCount.coerceAtLeast(1)
    val dateLine = if (!item.endDate.isNullOrBlank() && item.endDate != item.startDate) {
        stringResource(R.string.plr_date_range, item.startDate, item.endDate.orEmpty(), days)
    } else {
        stringResource(R.string.plr_date_single, item.startDate, days)
    }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val studentInfo = listOfNotNull(
                        item.studentName?.takeIf { it.isNotBlank() },
                        item.classroomName?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (studentInfo.isNotBlank()) {
                        Text(
                            text = studentInfo,
                            style = SistaTheme.typography.labelSmall,
                            color = SistaTheme.colors.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "$typeLabel · $dateLine",
                        style = SistaTheme.typography.titleSmall,
                        color = SistaTheme.colors.onSurface,
                    )
                }
                StatusPill(
                    text = stringResource(statusRes),
                    tone = statusTone,
                )
            }

            item.reason?.takeIf { it.isNotBlank() }?.let { reasonText ->
                Text(
                    text = reasonText,
                    style = SistaTheme.typography.bodyMedium,
                    color = SistaTheme.colors.onSurface,
                )
            }

            val decider = item.decidedByName?.takeIf { it.isNotBlank() }
            val notes = item.decisionNotes?.takeIf { it.isNotBlank() }
            if (notes != null && decider != null) {
                Text(
                    text = stringResource(R.string.plr_decided_notes, decider, notes),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            } else if (decider != null) {
                Text(
                    text = stringResource(R.string.plr_decided_by, decider),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            if (item.hasAttachment || item.status.equals("pending", ignoreCase = true)) {
                Spacer(Modifier.height(Spacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    if (item.hasAttachment) {
                        SistaButton(
                            text = stringResource(R.string.plr_view_attachment_btn),
                            onClick = onOpenAttachment,
                            variant = ButtonVariant.Outlined,
                            leadingIcon = Icons.Outlined.Description,
                            loading = isLoadingAttachment,
                        )
                    }
                    if (item.status.equals("pending", ignoreCase = true)) {
                        SistaButton(
                            text = stringResource(R.string.plr_cancel_btn),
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

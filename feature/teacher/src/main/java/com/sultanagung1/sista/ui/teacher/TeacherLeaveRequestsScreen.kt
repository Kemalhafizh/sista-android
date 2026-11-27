package com.sultanagung1.sista.ui.teacher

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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.sultanagung1.sista.core.designsystem.SulaonePullToRefreshBox
import com.sultanagung1.sista.core.ui.component.ButtonVariant
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.FilterChipRow
import com.sultanagung1.sista.core.ui.component.InlineBanner
import com.sultanagung1.sista.core.ui.component.PrivateDocumentPreviewDialog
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
import com.sultanagung1.sista.data.model.StudentLeaveItem
import com.sultanagung1.sista.feature.teacher.R

private data class ActiveDecisionTarget(
    val item: StudentLeaveItem,
    val mode: LeaveDecisionMode,
)

@Composable
fun TeacherLeaveRequestsScreen(
    viewModel: TeacherLeaveRequestsViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    TeacherLeaveRequestsContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.load()
        },
        onRetry = { viewModel.load() },
        onSelectStatusFilter = viewModel::selectStatusFilter,
        onSubmitDecision = viewModel::submitDecision,
        onOpenAttachment = viewModel::openAttachment,
        onDismissPreview = viewModel::dismissPreview,
        onClearDecisionError = viewModel::clearDecisionError,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun TeacherLeaveRequestsContent(
    state: TeacherLeaveRequestsUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSelectStatusFilter: (String) -> Unit,
    onSubmitDecision: (StudentLeaveItem, LeaveDecisionMode, String, () -> Unit) -> Unit,
    onOpenAttachment: (StudentLeaveItem) -> Unit,
    onDismissPreview: () -> Unit,
    onClearDecisionError: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    var decisionTarget by remember { mutableStateOf<ActiveDecisionTarget?>(null) }
    var decisionNotes by rememberSaveable { mutableStateOf("") }
    var notesMissingError by remember { mutableStateOf(false) }

    val statusOptions = listOf("", "pending", "approved", "auto_approved", "rejected")
    val filterLabels = mapOf(
        "" to stringResource(R.string.tlr_filter_all),
        "pending" to stringResource(R.string.tlr_filter_pending),
        "approved" to stringResource(R.string.tlr_filter_approved),
        "auto_approved" to stringResource(R.string.tlr_filter_auto_approved),
        "rejected" to stringResource(R.string.tlr_filter_rejected),
    )

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.tlr_title),
                    subtitle = stringResource(R.string.tlr_subtitle),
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
                    .testTag("teacher_leave_requests_root"),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = Spacing.sm, bottom = Spacing.xxl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    item(key = "filters") {
                        FilterChipRow(
                            options = statusOptions,
                            selected = state.statusFilter,
                            onSelect = onSelectStatusFilter,
                            label = { filterLabels[it].orEmpty() },
                        )
                    }

                    state.feedback?.let { fb ->
                        item(key = "feedback") {
                            InlineBanner(
                                message = stringResource(
                                    when (fb) {
                                        TeacherLeaveFeedback.Approved -> R.string.tlr_feedback_approved
                                        TeacherLeaveFeedback.Rejected -> R.string.tlr_feedback_rejected
                                        TeacherLeaveFeedback.Revoked -> R.string.tlr_feedback_revoked
                                    }
                                ),
                                tone = StatusTone.Success,
                                modifier = Modifier.padding(horizontal = Spacing.screen),
                            )
                        }
                    }

                    if (state.errorMessage != null && state.requests.isNotEmpty()) {
                        item(key = "error_banner") {
                            InlineBanner(
                                message = state.errorMessage,
                                tone = StatusTone.Danger,
                                modifier = Modifier.padding(horizontal = Spacing.screen),
                            )
                        }
                    }

                    when {
                        state.isLoading && state.requests.isEmpty() -> {
                            item(key = "loading") { SkeletonList(rows = 4) }
                        }
                        state.errorMessage != null && state.requests.isEmpty() -> {
                            item(key = "error") {
                                ErrorState(
                                    title = stringResource(R.string.tlr_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRetry,
                                    modifier = Modifier.padding(horizontal = Spacing.screen),
                                )
                            }
                        }
                        state.requests.isEmpty() -> {
                            item(key = "empty") {
                                EmptyState(
                                    title = stringResource(R.string.tlr_empty_title),
                                    body = stringResource(R.string.tlr_empty_body),
                                    icon = Icons.Outlined.EventAvailable,
                                    modifier = Modifier.padding(horizontal = Spacing.screen),
                                )
                            }
                        }
                        else -> {
                            items(
                                items = state.requests,
                                key = { it.uuid.ifBlank { it.id.toString() } },
                            ) { item ->
                                val key = item.uuid.ifBlank { item.id.toString() }
                                TeacherLeaveItemCard(
                                    item = item,
                                    isLoadingAttachment = state.loadingAttachmentKey == key,
                                    onOpenAttachment = { onOpenAttachment(item) },
                                    onOpenDecision = { mode ->
                                        decisionNotes = ""
                                        notesMissingError = false
                                        onClearDecisionError()
                                        decisionTarget = ActiveDecisionTarget(item = item, mode = mode)
                                    },
                                    modifier = Modifier.padding(horizontal = Spacing.screen),
                                )
                            }
                        }
                    }
                }
            }
        }

        decisionTarget?.let { target ->
            val notesRequired = target.mode != LeaveDecisionMode.Approve
            val dialogTitleRes = when (target.mode) {
                LeaveDecisionMode.Approve -> R.string.tlr_dialog_approve_title
                LeaveDecisionMode.Reject -> R.string.tlr_dialog_reject_title
                LeaveDecisionMode.Revoke -> R.string.tlr_dialog_revoke_title
            }
            val confirmLabelRes = when (target.mode) {
                LeaveDecisionMode.Approve -> R.string.tlr_dialog_confirm_approve
                LeaveDecisionMode.Reject -> R.string.tlr_dialog_confirm_reject
                LeaveDecisionMode.Revoke -> R.string.tlr_dialog_confirm_revoke
            }

            AlertDialog(
                onDismissRequest = {
                    if (!state.isSubmittingDecision) {
                        decisionTarget = null
                        onClearDecisionError()
                    }
                },
                title = {
                    Text(
                        text = stringResource(dialogTitleRes),
                        style = SistaTheme.typography.titleMedium,
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        target.item.studentName?.takeIf { it.isNotBlank() }?.let { student ->
                            Text(
                                text = listOfNotNull(student, target.item.classroomName?.takeIf { it.isNotBlank() }).joinToString(" · "),
                                style = SistaTheme.typography.bodyMedium,
                                color = SistaTheme.colors.onSurfaceVariant,
                            )
                        }
                        SistaTextField(
                            value = decisionNotes,
                            onValueChange = {
                                decisionNotes = it
                                notesMissingError = false
                                onClearDecisionError()
                            },
                            label = stringResource(
                                if (notesRequired) R.string.tlr_dialog_notes_required else R.string.tlr_dialog_notes_optional
                            ),
                            errorText = if (notesMissingError) stringResource(R.string.tlr_dialog_err_notes_required) else null,
                            singleLine = false,
                            minLines = 3,
                        )
                        state.decisionErrorMessage?.let { serverErr ->
                            InlineBanner(
                                message = serverErr,
                                tone = StatusTone.Danger,
                            )
                        }
                    }
                },
                confirmButton = {
                    SistaButton(
                        text = stringResource(confirmLabelRes),
                        onClick = {
                            val trimmed = decisionNotes.trim()
                            if (notesRequired && trimmed.isEmpty()) {
                                notesMissingError = true
                            } else {
                                onSubmitDecision(target.item, target.mode, trimmed) {
                                    decisionTarget = null
                                    decisionNotes = ""
                                }
                            }
                        },
                        variant = if (target.mode == LeaveDecisionMode.Approve) ButtonVariant.Primary else ButtonVariant.Danger,
                        loading = state.isSubmittingDecision,
                    )
                },
                dismissButton = {
                    SistaButton(
                        text = stringResource(R.string.tlr_dialog_cancel),
                        onClick = {
                            if (!state.isSubmittingDecision) {
                                decisionTarget = null
                                onClearDecisionError()
                            }
                        },
                        variant = ButtonVariant.Text,
                        enabled = !state.isSubmittingDecision,
                    )
                },
            )
        }

        state.previewDocument?.let { doc ->
            PrivateDocumentPreviewDialog(
                title = stringResource(R.string.tlr_preview_title),
                fileName = doc.fileName,
                isPdf = doc.isPdf,
                bytes = doc.bytes,
                onDismiss = onDismissPreview,
            )
        }
    }
}

@Composable
private fun TeacherLeaveItemCard(
    item: StudentLeaveItem,
    isLoadingAttachment: Boolean,
    onOpenAttachment: () -> Unit,
    onOpenDecision: (LeaveDecisionMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusLower = item.status.lowercase()
    val (statusRes, statusTone) = when (statusLower) {
        "approved" -> R.string.tlr_status_approved to StatusTone.Success
        "auto_approved" -> R.string.tlr_status_auto_approved to StatusTone.Success
        "rejected" -> R.string.tlr_status_rejected to StatusTone.Danger
        "cancelled" -> R.string.tlr_status_cancelled to StatusTone.Neutral
        "revoked" -> R.string.tlr_status_revoked to StatusTone.Danger
        else -> R.string.tlr_status_pending to StatusTone.Warning
    }
    val typeLabel = stringResource(
        if (item.type.equals("sakit", ignoreCase = true)) R.string.tlr_type_sakit else R.string.tlr_type_izin
    )
    val days = item.daysCount.coerceAtLeast(1)
    val dateLine = if (!item.endDate.isNullOrBlank() && item.endDate != item.startDate) {
        stringResource(R.string.tlr_date_range, item.startDate, item.endDate.orEmpty(), days)
    } else {
        stringResource(R.string.tlr_date_single, item.startDate, days)
    }

    SistaCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val overline = listOfNotNull(
                        item.classroomName?.takeIf { it.isNotBlank() },
                        item.studentNis?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (overline.isNotBlank()) {
                        Text(
                            text = overline,
                            style = SistaTheme.typography.labelSmall,
                            color = SistaTheme.colors.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = item.studentName?.takeIf { it.isNotBlank() } ?: "-",
                        style = SistaTheme.typography.titleSmall,
                        color = SistaTheme.colors.onSurface,
                    )
                }
                StatusPill(
                    text = stringResource(statusRes),
                    tone = statusTone,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$typeLabel · $dateLine",
                    style = SistaTheme.typography.bodyMedium,
                    color = SistaTheme.colors.onSurface,
                )
                if (!item.escalatedAt.isNullOrBlank() && statusLower == "pending") {
                    StatusPill(
                        text = stringResource(R.string.tlr_escalated_badge),
                        tone = StatusTone.Warning,
                    )
                }
            }

            item.reason?.takeIf { it.isNotBlank() }?.let { reasonText ->
                Text(
                    text = reasonText,
                    style = SistaTheme.typography.bodyMedium,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            val decider = item.decidedByName?.takeIf { it.isNotBlank() }
            val notes = item.decisionNotes?.takeIf { it.isNotBlank() }
            if (notes != null && decider != null) {
                Text(
                    text = stringResource(R.string.tlr_decided_notes, decider, notes),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            } else if (decider != null) {
                Text(
                    text = stringResource(R.string.tlr_decided_by, decider),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            val canApproveReject = statusLower == "pending"
            val canRevoke = statusLower == "approved" || statusLower == "auto_approved"

            if (item.hasAttachment || canApproveReject || canRevoke) {
                Spacer(Modifier.height(Spacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    if (item.hasAttachment) {
                        SistaButton(
                            text = stringResource(R.string.tlr_view_attachment_btn),
                            onClick = onOpenAttachment,
                            variant = ButtonVariant.Outlined,
                            leadingIcon = Icons.Outlined.Description,
                            loading = isLoadingAttachment,
                        )
                    }
                    if (canApproveReject) {
                        SistaButton(
                            text = stringResource(R.string.tlr_approve_btn),
                            onClick = { onOpenDecision(LeaveDecisionMode.Approve) },
                            variant = ButtonVariant.Primary,
                            leadingIcon = Icons.Outlined.CheckCircle,
                        )
                        SistaButton(
                            text = stringResource(R.string.tlr_reject_btn),
                            onClick = { onOpenDecision(LeaveDecisionMode.Reject) },
                            variant = ButtonVariant.Danger,
                        )
                    } else if (canRevoke) {
                        SistaButton(
                            text = stringResource(R.string.tlr_revoke_btn),
                            onClick = { onOpenDecision(LeaveDecisionMode.Revoke) },
                            variant = ButtonVariant.Danger,
                        )
                    }
                }
            }
        }
    }
}

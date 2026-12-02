package com.sultanagung1.sista.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import com.sultanagung1.sista.core.designsystem.SulaonePullToRefreshBox
import com.sultanagung1.sista.core.ui.R as CoreUiR
import com.sultanagung1.sista.core.ui.component.ButtonVariant
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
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
import com.sultanagung1.sista.data.model.PendingApprovalItem
import com.sultanagung1.sista.feature.admin.R

private enum class InboxAction(val apiValue: String, val requiresNotes: Boolean) {
    APPROVE("approve", false),
    REVISE("revise", true),
    REJECT("reject", true),
}

private data class PendingInboxDecision(
    val item: PendingApprovalItem,
    val action: InboxAction,
)

@Composable
fun ApprovalInboxScreen(
    viewModel: ApprovalInboxViewModel,
    onNavigateBack: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    ApprovalInboxContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.loadInbox()
        },
        onRetry = viewModel::loadInbox,
        onDecide = viewModel::decide,
        onDismissOutcome = viewModel::dismissOutcome,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun ApprovalInboxContent(
    state: ApprovalInboxUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onDecide: (id: Long, action: String, notes: String?) -> Unit,
    onDismissOutcome: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
) {
    var pendingDecision by remember { mutableStateOf<PendingInboxDecision?>(null) }

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .testTag("approval_inbox_root"),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.inbox_title),
                    subtitle = stringResource(R.string.inbox_subtitle),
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
                when {
                    state.isLoading && state.items.isEmpty() -> {
                        SkeletonList(
                            rows = 4,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(Spacing.screen),
                        )
                    }
                    state.errorMessage != null && state.items.isEmpty() -> {
                        ErrorState(
                            title = stringResource(R.string.inbox_error_title),
                            body = state.errorMessage,
                            onRetry = onRetry,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    else -> {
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
                            state.outcome?.let { outcome ->
                                item(key = "outcome_banner") {
                                    InlineBanner(
                                        message = outcome.message,
                                        tone = if (outcome.succeeded) StatusTone.Success else StatusTone.Danger,
                                        actionLabel = stringResource(CoreUiR.string.core_close),
                                        onAction = onDismissOutcome,
                                    )
                                }
                            }

                            state.errorMessage?.let { error ->
                                item(key = "inline_error") {
                                    InlineBanner(
                                        message = error,
                                        tone = StatusTone.Warning,
                                        actionLabel = stringResource(CoreUiR.string.core_reload),
                                        onAction = onRetry,
                                    )
                                }
                            }

                            if (state.items.isEmpty()) {
                                item(key = "empty_inbox") {
                                    EmptyState(
                                        title = stringResource(R.string.inbox_empty_title),
                                        body = stringResource(R.string.inbox_empty_body),
                                        icon = Icons.Outlined.TaskAlt,
                                    )
                                }
                            } else {
                                items(state.items, key = { "${it.modelType}_${it.id}" }) { item ->
                                    ApprovalInboxItemCard(
                                        item = item,
                                        processing = state.processingId == item.id,
                                        enabled = state.processingId == null,
                                        onAction = { action ->
                                            pendingDecision = PendingInboxDecision(item, action)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            pendingDecision?.let { pending ->
                InboxDecisionDialog(
                    decision = pending,
                    onConfirm = { notes ->
                        onDecide(pending.item.id, pending.action.apiValue, notes)
                        pendingDecision = null
                    },
                    onDismiss = { pendingDecision = null },
                )
            }
        }
    }
}

@Composable
private fun ApprovalInboxItemCard(
    item: PendingApprovalItem,
    processing: Boolean,
    enabled: Boolean,
    onAction: (InboxAction) -> Unit,
) {
    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.typeName,
                        style = SistaTheme.typography.titleMedium,
                        color = SistaTheme.colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(
                            item.requesterName.takeIf { it.isNotBlank() },
                            item.requesterRole?.takeIf { it.isNotBlank() },
                        ).joinToString(" · "),
                        style = SistaTheme.typography.bodySmall,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }
                item.totalSteps?.let { total ->
                    StatusPill(
                        text = stringResource(R.string.inbox_step_badge, item.currentStep, total),
                        tone = StatusTone.Neutral,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                if (item.urgency == "high") {
                    StatusPill(
                        text = stringResource(R.string.admin_approval_urgent),
                        tone = StatusTone.Danger,
                    )
                }
                if (item.isOverdue) {
                    StatusPill(
                        text = stringResource(R.string.inbox_overdue_badge),
                        tone = StatusTone.Danger,
                        icon = Icons.Outlined.Warning,
                    )
                }
            }

            item.notes?.takeIf { it.isNotBlank() }?.let { summary ->
                Text(
                    text = summary,
                    style = SistaTheme.typography.bodyMedium,
                    color = SistaTheme.colors.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (item.canDecideInline) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    SistaButton(
                        text = stringResource(R.string.inbox_reject_btn),
                        onClick = { onAction(InboxAction.REJECT) },
                        variant = ButtonVariant.Outlined,
                        leadingIcon = Icons.Outlined.Close,
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                    )
                    SistaButton(
                        text = stringResource(R.string.inbox_revise_btn),
                        onClick = { onAction(InboxAction.REVISE) },
                        variant = ButtonVariant.Secondary,
                        leadingIcon = Icons.Outlined.EditNote,
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                    )
                    SistaButton(
                        text = stringResource(R.string.inbox_approve_btn),
                        onClick = { onAction(InboxAction.APPROVE) },
                        leadingIcon = Icons.Outlined.Check,
                        enabled = enabled,
                        loading = processing,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.admin_approval_web_only),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun InboxDecisionDialog(
    decision: PendingInboxDecision,
    onConfirm: (notes: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var notes by rememberSaveable(decision.item.id, decision.action) { mutableStateOf("") }
    val titleRes = when (decision.action) {
        InboxAction.APPROVE -> R.string.inbox_dialog_approve_title
        InboxAction.REVISE -> R.string.inbox_dialog_revise_title
        InboxAction.REJECT -> R.string.inbox_dialog_reject_title
    }
    val labelRes = if (decision.action.requiresNotes) {
        R.string.inbox_notes_required_label
    } else {
        R.string.inbox_notes_optional_label
    }
    val canSubmit = !decision.action.requiresNotes || notes.trim().isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(titleRes)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = decision.item.typeName,
                    style = SistaTheme.typography.bodyMedium,
                )
                SistaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = stringResource(labelRes),
                    singleLine = false,
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(notes.trim().ifBlank { null }) },
                enabled = canSubmit,
            ) {
                Text(text = stringResource(R.string.inbox_confirm_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.inbox_cancel_btn))
            }
        },
    )
}

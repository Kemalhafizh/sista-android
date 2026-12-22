package com.sultanagung1.sista.ui.busi

import androidx.annotation.StringRes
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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.sultanagung1.sista.core.designsystem.SulaonePullToRefreshBox
import com.sultanagung1.sista.core.ui.component.ButtonVariant
import com.sultanagung1.sista.core.ui.component.CardVariant
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.FilterChipFlowRow
import com.sultanagung1.sista.core.ui.component.InlineBanner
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
import com.sultanagung1.sista.core.ui.theme.tabular
import com.sultanagung1.sista.data.model.MorningCharityCollectionDto
import com.sultanagung1.sista.feature.academic.R
import java.text.NumberFormat
import java.util.Locale

private enum class MorningCharityTab(@param:StringRes val labelRes: Int) {
    COLLECTIONS(R.string.charity_tab_collections),
    RECAP(R.string.charity_tab_recap),
}

@Composable
fun MorningCharityScreen(
    viewModel: MorningCharityViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    MorningCharityContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.loadAll()
        },
        onSelectStatusFilter = viewModel::selectStatusFilter,
        onSubmitCollection = viewModel::submitMorningCharity,
        onVerifyCollection = viewModel::verifyMorningCharity,
        onRejectCollection = viewModel::rejectMorningCharity,
        onDismissBanner = viewModel::dismissBanner,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun MorningCharityContent(
    state: MorningCharityUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onSelectStatusFilter: (String?) -> Unit,
    onSubmitCollection: (
        classroomId: Long,
        amount: Double,
        charityCampaignId: Long?,
        notes: String?,
        onSuccess: () -> Unit,
    ) -> Unit,
    onVerifyCollection: (collectionKey: String, notes: String?) -> Unit,
    onRejectCollection: (collectionKey: String, reason: String, onSuccess: () -> Unit) -> Unit,
    onDismissBanner: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableStateOf(MorningCharityTab.COLLECTIONS) }
    var showSubmitDialog by rememberSaveable { mutableStateOf(false) }
    var rejectTarget by remember { mutableStateOf<MorningCharityCollectionDto?>(null) }

    val tabLabels = MorningCharityTab.entries.associateWith { stringResource(it.labelRes) }
    val statusOptions = remember { listOf<String?>(null, "submitted", "verified", "deposited", "rejected") }
    val statusLabels = mapOf(
        null to stringResource(R.string.busi_filter_all),
        "submitted" to stringResource(R.string.charity_status_submitted),
        "verified" to stringResource(R.string.charity_status_verified),
        "deposited" to stringResource(R.string.charity_status_deposited),
        "rejected" to stringResource(R.string.charity_status_rejected),
    )

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.charity_title),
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
                        .testTag("morning_charity_list"),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.sm,
                        bottom = Spacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    item(key = "voluntary_banner") {
                        InlineBanner(
                            message = stringResource(R.string.charity_voluntary_notice),
                            tone = StatusTone.Info,
                        )
                    }

                    state.feedback?.let { fb ->
                        item(key = "feedback") {
                            val msg = when (fb) {
                                MorningCharityFeedback.Submitted -> stringResource(R.string.charity_fb_submitted)
                                MorningCharityFeedback.Verified -> stringResource(R.string.charity_fb_verified)
                                MorningCharityFeedback.Rejected -> stringResource(R.string.charity_fb_rejected)
                            }
                            InlineBanner(
                                message = msg,
                                tone = StatusTone.Success,
                                onDismiss = onDismissBanner,
                            )
                        }
                    }

                    state.actionErrorMessage?.let { err ->
                        item(key = "action_error") {
                            InlineBanner(
                                message = err,
                                tone = StatusTone.Danger,
                                onDismiss = onDismissBanner,
                            )
                        }
                    }

                    item(key = "tabs") {
                        FilterChipFlowRow(
                            options = MorningCharityTab.entries,
                            selected = selectedTab,
                            onSelect = { selectedTab = it },
                            label = { tabLabels[it].orEmpty() },
                        )
                    }

                    when (selectedTab) {
                        MorningCharityTab.COLLECTIONS -> {
                            item(key = "submit_btn") {
                                SistaButton(
                                    text = stringResource(R.string.charity_submit_btn),
                                    onClick = { showSubmitDialog = true },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            item(key = "status_filter") {
                                FilterChipFlowRow(
                                    options = statusOptions,
                                    selected = state.selectedStatus,
                                    onSelect = onSelectStatusFilter,
                                    label = { statusLabels[it].orEmpty() },
                                )
                            }

                            when {
                                state.isLoadingCollections && state.collections.isEmpty() -> {
                                    item(key = "loading_col") { SkeletonList(rows = 3) }
                                }
                                state.collections.isEmpty() && state.errorMessage != null -> {
                                    item(key = "error_col") {
                                        ErrorState(
                                            title = stringResource(R.string.charity_error_title),
                                            body = state.errorMessage,
                                            onRetry = onRefresh,
                                        )
                                    }
                                }
                                state.collections.isEmpty() -> {
                                    item(key = "empty_col") {
                                        EmptyState(
                                            title = stringResource(R.string.charity_empty_title),
                                            body = stringResource(R.string.charity_empty_body),
                                            icon = Icons.Outlined.AccountBalanceWallet,
                                        )
                                    }
                                }
                                else -> {
                                    items(state.collections, key = { "charity_${it.id}" }) { item ->
                                        MorningCharityItemCard(
                                            item = item,
                                            canVerifyMorningCharity = state.canVerifyMorningCharity,
                                            currentUserId = state.currentUserId,
                                            isMutating = state.isMutating,
                                            onVerify = {
                                                val key = item.uuid.ifBlank { item.id.toString() }
                                                onVerifyCollection(key, null)
                                            },
                                            onRejectClick = { rejectTarget = item },
                                        )
                                    }
                                }
                            }
                        }

                        MorningCharityTab.RECAP -> {
                            when {
                                state.isLoadingRecap && state.recap == null -> {
                                    item(key = "loading_recap") { SkeletonList(rows = 3) }
                                }
                                state.recap == null && state.recapErrorMessage != null -> {
                                    item(key = "error_recap") {
                                        ErrorState(
                                            title = stringResource(R.string.charity_error_title),
                                            body = state.recapErrorMessage,
                                            onRetry = onRefresh,
                                        )
                                    }
                                }
                                state.recap != null -> {
                                    val recap = state.recap
                                    item(key = "recap_summary") {
                                        SistaCard(modifier = Modifier.fillMaxWidth(), variant = CardVariant.Highlighted) {
                                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                                Text(
                                                    text = stringResource(R.string.charity_recap_period, recap.period),
                                                    style = SistaTheme.typography.titleSmall.tabular(),
                                                )
                                                Text(
                                                    text = formatIdr(recap.grandTotalAmount),
                                                    style = SistaTheme.typography.headlineSmall.tabular(),
                                                    color = SistaTheme.colors.primary,
                                                )
                                                Text(
                                                    text = stringResource(R.string.charity_recap_count, recap.totalCollections),
                                                    style = SistaTheme.typography.bodySmall,
                                                    color = SistaTheme.colors.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }

                                    item(key = "recap_header") {
                                        SectionHeader(title = stringResource(R.string.charity_recap_by_classroom))
                                    }

                                    if (recap.classrooms.isEmpty()) {
                                        item(key = "recap_empty") {
                                            EmptyState(
                                                title = stringResource(R.string.charity_recap_empty_title),
                                                body = stringResource(R.string.charity_recap_empty_body),
                                                icon = Icons.Outlined.AccountBalanceWallet,
                                            )
                                        }
                                    } else {
                                        item(key = "recap_rows") {
                                            SistaCard(modifier = Modifier.fillMaxWidth()) {
                                                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                                    recap.classrooms.forEachIndexed { idx, row ->
                                                        if (idx > 0) HorizontalDivider(color = SistaTheme.colors.outlineVariant)
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(text = row.classroomName, style = SistaTheme.typography.titleSmall)
                                                                Text(
                                                                    text = stringResource(
                                                                        R.string.charity_recap_row_detail,
                                                                        row.collectionsCount,
                                                                        formatIdr(row.depositedAmount),
                                                                    ),
                                                                    style = SistaTheme.typography.bodySmall.tabular(),
                                                                    color = SistaTheme.colors.onSurfaceVariant,
                                                                )
                                                            }
                                                            Text(
                                                                text = formatIdr(row.totalAmount),
                                                                style = SistaTheme.typography.titleSmall.tabular(),
                                                                color = SistaTheme.colors.primary,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showSubmitDialog) {
            SubmitMorningCharityDialog(
                isMutating = state.isMutating,
                errorMessage = state.actionErrorMessage,
                onDismiss = { showSubmitDialog = false },
                onConfirm = { classroomId, amount, campaignId, notes ->
                    onSubmitCollection(classroomId, amount, campaignId, notes) {
                        showSubmitDialog = false
                    }
                },
            )
        }

        rejectTarget?.let { target ->
            RejectMorningCharityDialog(
                item = target,
                isMutating = state.isMutating,
                errorMessage = state.actionErrorMessage,
                onDismiss = { rejectTarget = null },
                onConfirm = { reason ->
                    val key = target.uuid.ifBlank { target.id.toString() }
                    onRejectCollection(key, reason) {
                        rejectTarget = null
                    }
                },
            )
        }
    }
}

@Composable
private fun MorningCharityItemCard(
    item: MorningCharityCollectionDto,
    canVerifyMorningCharity: Boolean,
    currentUserId: Long?,
    isMutating: Boolean,
    onVerify: () -> Unit,
    onRejectClick: () -> Unit,
) {
    val (statusLabel, statusTone) = when (item.status) {
        "deposited" -> stringResource(R.string.charity_status_deposited) to StatusTone.Success
        "verified" -> stringResource(R.string.charity_status_verified) to StatusTone.Info
        "rejected" -> stringResource(R.string.charity_status_rejected) to StatusTone.Danger
        else -> stringResource(R.string.charity_status_submitted) to StatusTone.Warning
    }
    val canAct = MorningCharityViewModel.canVerifyOrReject(item, canVerifyMorningCharity, currentUserId)
    val isSelfSubmitted = item.status == "submitted" && item.collectedBy != null && currentUserId != null && item.collectedBy == currentUserId

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = item.classroomName ?: stringResource(R.string.busi_classroom_fallback, item.classroomId),
                    style = SistaTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = statusLabel, tone = statusTone)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatIdr(item.amount),
                    style = SistaTheme.typography.titleMedium.tabular(),
                    color = SistaTheme.colors.primary,
                    modifier = Modifier.weight(1f),
                )
                if (item.receiptNumber.isNotBlank()) {
                    Text(
                        text = item.receiptNumber,
                        style = SistaTheme.typography.labelSmall.tabular(),
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }
            }

            item.charityCampaignTitle?.takeIf { it.isNotBlank() }?.let { title ->
                Text(
                    text = stringResource(R.string.charity_campaign_line, title),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            item.collectedByName?.takeIf { it.isNotBlank() }?.let { collector ->
                Text(
                    text = stringResource(R.string.charity_collector_line, collector),
                    style = SistaTheme.typography.labelSmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            item.verifiedByName?.takeIf { it.isNotBlank() }?.let { verifier ->
                Text(
                    text = stringResource(R.string.charity_verifier_line, verifier),
                    style = SistaTheme.typography.labelSmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            item.notes?.takeIf { it.isNotBlank() }?.let { note ->
                Text(
                    text = note,
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            if (canAct) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    SistaButton(
                        text = stringResource(R.string.charity_verify_btn),
                        onClick = onVerify,
                        loading = isMutating,
                        enabled = !isMutating,
                        modifier = Modifier.weight(1f),
                    )
                    SistaButton(
                        text = stringResource(R.string.charity_reject_btn),
                        onClick = onRejectClick,
                        enabled = !isMutating,
                        variant = ButtonVariant.Secondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else if (isSelfSubmitted) {
                StatusPill(
                    text = stringResource(R.string.charity_maker_checker_wait),
                    tone = StatusTone.Warning,
                )
            }
        }
    }
}

@Composable
private fun SubmitMorningCharityDialog(
    isMutating: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (classroomId: Long, amount: Double, charityCampaignId: Long?, notes: String?) -> Unit,
) {
    var classroomIdText by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    var campaignIdText by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.charity_submit_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SistaTextField(
                    value = classroomIdText,
                    onValueChange = { classroomIdText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.busi_classroom_id_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                SistaTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.charity_amount_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                SistaTextField(
                    value = campaignIdText,
                    onValueChange = { campaignIdText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.charity_campaign_id_optional_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                SistaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = stringResource(R.string.busi_notes_label),
                    singleLine = false,
                    minLines = 2,
                )
                if (!errorMessage.isNullOrBlank()) {
                    InlineBanner(message = errorMessage, tone = StatusTone.Danger)
                }
            }
        },
        confirmButton = {
            val classroomId = classroomIdText.toLongOrNull()
            val amount = amountText.toDoubleOrNull()
            val canSave = !isMutating && classroomId != null && amount != null && amount > 0.0
            SistaButton(
                text = stringResource(R.string.busi_save_btn),
                onClick = {
                    if (classroomId != null && amount != null && amount > 0.0) {
                        onConfirm(
                            classroomId,
                            amount,
                            campaignIdText.toLongOrNull(),
                            notes.takeIf { it.isNotBlank() },
                        )
                    }
                },
                loading = isMutating,
                enabled = canSave,
            )
        },
        dismissButton = {
            SistaButton(
                text = stringResource(R.string.busi_cancel_btn),
                onClick = onDismiss,
                variant = ButtonVariant.Text,
            )
        },
    )
}

@Composable
private fun RejectMorningCharityDialog(
    item: MorningCharityCollectionDto,
    isMutating: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit,
) {
    var reason by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.charity_reject_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = listOfNotNull(item.classroomName, item.receiptNumber.takeIf { it.isNotBlank() }).joinToString(" · "),
                    style = SistaTheme.typography.titleSmall,
                )
                SistaTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = stringResource(R.string.charity_reject_reason_label),
                    singleLine = false,
                    minLines = 2,
                )
                if (!errorMessage.isNullOrBlank()) {
                    InlineBanner(message = errorMessage, tone = StatusTone.Danger)
                }
            }
        },
        confirmButton = {
            SistaButton(
                text = stringResource(R.string.charity_reject_confirm_btn),
                onClick = { onConfirm(reason) },
                loading = isMutating,
                enabled = !isMutating && reason.isNotBlank(),
            )
        },
        dismissButton = {
            SistaButton(
                text = stringResource(R.string.busi_cancel_btn),
                onClick = onDismiss,
                variant = ButtonVariant.Text,
            )
        },
    )
}

private fun formatIdr(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
    formatter.maximumFractionDigits = 0
    return "Rp ${formatter.format(amount)}"
}

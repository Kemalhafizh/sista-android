package com.sultanagung1.sista.ui.graduation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.WorkspacePremium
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
import androidx.compose.ui.platform.LocalContext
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
import com.sultanagung1.sista.data.model.DocumentLegalizationDto
import com.sultanagung1.sista.data.model.GraduationBatchOptionDto
import com.sultanagung1.sista.data.model.GraduationDocumentDto
import com.sultanagung1.sista.data.model.GraduationDocumentsSummaryDto
import com.sultanagung1.sista.feature.academic.R
import java.util.Locale

@Composable
fun GraduationDocumentsBoardScreen(
    viewModel: GraduationDocumentsBoardViewModel,
    onOpenPdf: (url: String, title: String) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    val isLoadingAny = state.isLoadingBoard || state.isLoadingLegalizations
    LaunchedEffect(isLoadingAny) {
        if (!isLoadingAny) refreshRequested = false
    }

    GraduationDocumentsBoardContent(
        state = state,
        refreshing = refreshRequested && isLoadingAny,
        onRefresh = {
            refreshRequested = true
            viewModel.loadAll()
        },
        onSelectTab = viewModel::selectTab,
        onSelectHandoverFilter = viewModel::selectHandoverFilter,
        onSelectLegalizationStatusFilter = viewModel::selectLegalizationStatusFilter,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onApplySearch = viewModel::applySearch,
        onSyncBatch = viewModel::syncFromApprovedBatch,
        onIssueSkl = viewModel::issueSkl,
        onRefreshClearance = viewModel::refreshClearance,
        onRecordIjazah = viewModel::recordIjazah,
        onRecordThumbprint = viewModel::recordThumbprint,
        onRecordHandover = viewModel::recordHandover,
        onUpdateLegalizationStatus = viewModel::updateLegalizationStatus,
        onOpenPdf = onOpenPdf,
        onLinkCopied = viewModel::notifyLinkCopied,
        onDismissBanner = viewModel::dismissBanner,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun GraduationDocumentsBoardContent(
    state: GraduationDocumentsBoardUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onSelectTab: (GraduationBoardTab) -> Unit,
    onSelectHandoverFilter: (String?) -> Unit,
    onSelectLegalizationStatusFilter: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onApplySearch: () -> Unit,
    onSyncBatch: (Long?, () -> Unit) -> Unit,
    onIssueSkl: (String, String?, Double?, () -> Unit) -> Unit,
    onRefreshClearance: (String) -> Unit,
    onRecordIjazah: (String, String, String?, String?, () -> Unit) -> Unit,
    onRecordThumbprint: (String, String?) -> Unit,
    onRecordHandover: (String, String, String, String?, String?, () -> Unit) -> Unit,
    onUpdateLegalizationStatus: (String, String, String?, String?, () -> Unit) -> Unit,
    onOpenPdf: (url: String, title: String) -> Unit,
    onLinkCopied: () -> Unit,
    onDismissBanner: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipLabel = stringResource(R.string.gdoc_copy_qr_clip_label)

    var showSyncDialog by rememberSaveable { mutableStateOf(false) }
    var issueSklTarget by remember { mutableStateOf<GraduationDocumentDto?>(null) }
    var ijazahTarget by remember { mutableStateOf<GraduationDocumentDto?>(null) }
    var handoverTarget by remember { mutableStateOf<GraduationDocumentDto?>(null) }
    var rejectTarget by remember { mutableStateOf<DocumentLegalizationDto?>(null) }

    val tabRegisterLabel = stringResource(R.string.gdoc_tab_register)
    val tabLegalizationsLabel = stringResource(R.string.gdoc_tab_legalizations)
    val tabLabels = remember(tabRegisterLabel, tabLegalizationsLabel) {
        mapOf(
            GraduationBoardTab.Register to tabRegisterLabel,
            GraduationBoardTab.Legalizations to tabLegalizationsLabel,
        )
    }

    val filterAllLabel = stringResource(R.string.gdoc_filter_all)
    val handoverLabels = rememberHandoverStatusLabelMap()
    val handoverOptions = remember {
        listOf<String?>(null) + GraduationDocumentsBoardViewModel.VALID_HANDOVER_STATUSES
    }
    val handoverFilterLabels = remember(filterAllLabel, handoverLabels) {
        buildMap<String?, String> {
            put(null, filterAllLabel)
            handoverLabels.forEach { (k, v) -> put(k, v) }
        }
    }

    val legStatusLabels = rememberLegalizationStatusLabelMap()
    val legStatusOptions = remember {
        listOf<String?>(null) + GraduationDocumentsBoardViewModel.VALID_LEGALIZATION_STATUSES
    }
    val legFilterLabels = remember(filterAllLabel, legStatusLabels) {
        buildMap<String?, String> {
            put(null, filterAllLabel)
            legStatusLabels.forEach { (k, v) -> put(k, v) }
        }
    }

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.gdoc_board_title),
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
                        .testTag("graduation_documents_board_list"),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.sm,
                        bottom = Spacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    item(key = "tab_switcher") {
                        FilterChipFlowRow(
                            options = GraduationBoardTab.entries,
                            selected = state.activeTab,
                            onSelect = onSelectTab,
                            label = { tabLabels[it].orEmpty() },
                        )
                    }

                    state.feedback?.let { fb ->
                        item(key = "feedback_banner") {
                            val msg = when (fb) {
                                GraduationBoardFeedback.Synced -> stringResource(R.string.gdoc_fb_synced, state.syncedCount)
                                GraduationBoardFeedback.SklIssued -> stringResource(R.string.gdoc_fb_skl_issued)
                                GraduationBoardFeedback.ClearanceRefreshed -> stringResource(R.string.gdoc_fb_clearance_refreshed)
                                GraduationBoardFeedback.IjazahRecorded -> stringResource(R.string.gdoc_fb_ijazah_recorded)
                                GraduationBoardFeedback.ThumbprintRecorded -> stringResource(R.string.gdoc_fb_thumbprint_recorded)
                                GraduationBoardFeedback.HandoverRecorded -> stringResource(R.string.gdoc_fb_handover_recorded)
                                GraduationBoardFeedback.LegalizationUpdated -> stringResource(R.string.gdoc_fb_legalization_updated)
                                GraduationBoardFeedback.LinkCopied -> stringResource(R.string.gdoc_fb_link_copied)
                            }
                            InlineBanner(
                                message = msg,
                                tone = StatusTone.Success,
                                onDismiss = onDismissBanner,
                            )
                        }
                    }

                    state.actionErrorMessage?.let { err ->
                        item(key = "action_error_banner") {
                            InlineBanner(
                                message = err,
                                tone = StatusTone.Danger,
                                onDismiss = onDismissBanner,
                            )
                        }
                    }

                    if (state.activeTab == GraduationBoardTab.Register) {
                        val board = state.board
                        when {
                            state.isLoadingBoard && board == null -> {
                                item(key = "board_loading") { SkeletonList(rows = 4) }
                            }
                            board == null && state.errorMessage != null -> {
                                item(key = "board_error") {
                                    ErrorState(
                                        title = stringResource(R.string.gdoc_board_error_title),
                                        body = state.errorMessage,
                                        onRetry = onRefresh,
                                    )
                                }
                            }
                            board != null -> {
                                val permissions = board.permissions
                                val missingFields = board.missingOfficialFields

                                if (missingFields.isNotEmpty()) {
                                    item(key = "missing_official_warning") {
                                        InlineBanner(
                                            title = stringResource(R.string.gdoc_missing_official_title),
                                            message = stringResource(
                                                R.string.gdoc_missing_official_body,
                                                missingFields.joinToString(", "),
                                            ),
                                            tone = StatusTone.Warning,
                                        )
                                    }
                                }

                                item(key = "summary_card") {
                                    GraduationSummaryCard(
                                        summary = board.summary,
                                        schoolYearName = board.schoolYear?.name,
                                    )
                                }

                                if (permissions.canManageDocuments) {
                                    item(key = "sync_actions") {
                                        SistaCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            variant = CardVariant.Highlighted,
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                                Text(
                                                    text = stringResource(R.string.gdoc_sync_card_title),
                                                    style = SistaTheme.typography.titleSmall,
                                                )
                                                Text(
                                                    text = stringResource(R.string.gdoc_sync_card_body),
                                                    style = SistaTheme.typography.bodySmall,
                                                    color = SistaTheme.colors.onSurfaceVariant,
                                                )
                                                SistaButton(
                                                    text = stringResource(R.string.gdoc_sync_btn),
                                                    onClick = {
                                                        if (board.availableBatches.size > 1) {
                                                            showSyncDialog = true
                                                        } else {
                                                            val singleBatchId = board.availableBatches.firstOrNull()?.id
                                                            onSyncBatch(singleBatchId) {}
                                                        }
                                                    },
                                                    loading = state.isMutating,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }
                                    }
                                }

                                item(key = "search_bar") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                    ) {
                                        SistaTextField(
                                            value = state.searchQuery,
                                            onValueChange = onSearchQueryChange,
                                            label = stringResource(R.string.gdoc_search_label),
                                            modifier = Modifier.weight(1f),
                                        )
                                        SistaButton(
                                            text = stringResource(R.string.gdoc_search_btn),
                                            onClick = onApplySearch,
                                            variant = ButtonVariant.Secondary,
                                        )
                                    }
                                }

                                item(key = "handover_filter") {
                                    FilterChipFlowRow(
                                        options = handoverOptions,
                                        selected = state.selectedHandoverFilter,
                                        onSelect = onSelectHandoverFilter,
                                        label = { handoverFilterLabels[it].orEmpty() },
                                    )
                                }

                                item(key = "documents_header") {
                                    SectionHeader(title = stringResource(R.string.gdoc_documents_section))
                                }

                                if (board.documents.isEmpty()) {
                                    item(key = "documents_empty") {
                                        EmptyState(
                                            title = stringResource(R.string.gdoc_empty_docs_title),
                                            body = stringResource(R.string.gdoc_empty_docs_body),
                                            icon = Icons.Outlined.WorkspacePremium,
                                        )
                                    }
                                } else {
                                    items(
                                        board.documents,
                                        key = { "doc_${it.id}_${it.uuid}" },
                                    ) { doc ->
                                        val docKey = doc.uuid.takeIf { it.isNotBlank() } ?: doc.id.toString()
                                        val sklTitlePrefix = stringResource(R.string.gdoc_pdf_title_prefix)
                                        GraduationDocumentStaffCard(
                                            doc = doc,
                                            canManageDocuments = permissions.canManageDocuments,
                                            isMutating = state.isMutating,
                                            onIssueSkl = { issueSklTarget = doc },
                                            onOpenPdf = { url ->
                                                val studentLabel = doc.studentName?.takeIf { it.isNotBlank() } ?: docKey
                                                onOpenPdf(url, "$sklTitlePrefix - $studentLabel")
                                            },
                                            onCopyQrLink = { url ->
                                                copyTextToClipboard(context, clipLabel, url)
                                                onLinkCopied()
                                            },
                                            onRecordIjazah = { ijazahTarget = doc },
                                            onRecordThumbprint = { onRecordThumbprint(docKey, null) },
                                            onRefreshClearance = { onRefreshClearance(docKey) },
                                            onOpenHandover = { handoverTarget = doc },
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val legBoard = state.legalizationsBoard
                        when {
                            state.isLoadingLegalizations && legBoard == null -> {
                                item(key = "leg_loading") { SkeletonList(rows = 4) }
                            }
                            legBoard == null && state.legalizationsErrorMessage != null -> {
                                item(key = "leg_error") {
                                    ErrorState(
                                        title = stringResource(R.string.gdoc_leg_error_title),
                                        body = state.legalizationsErrorMessage,
                                        onRetry = onRefresh,
                                    )
                                }
                            }
                            legBoard != null -> {
                                item(key = "leg_status_filter") {
                                    FilterChipFlowRow(
                                        options = legStatusOptions,
                                        selected = state.selectedLegalizationStatusFilter,
                                        onSelect = onSelectLegalizationStatusFilter,
                                        label = { legFilterLabels[it].orEmpty() },
                                    )
                                }

                                item(key = "leg_header") {
                                    SectionHeader(title = stringResource(R.string.gdoc_leg_section))
                                }

                                if (legBoard.legalizations.isEmpty()) {
                                    item(key = "leg_empty") {
                                        EmptyState(
                                            title = stringResource(R.string.gdoc_leg_empty_title),
                                            body = stringResource(R.string.gdoc_leg_empty_body),
                                            icon = Icons.Outlined.Description,
                                        )
                                    }
                                } else {
                                    items(
                                        legBoard.legalizations,
                                        key = { "leg_${it.id}_${it.uuid}" },
                                    ) { req ->
                                        val legKey = req.uuid.takeIf { it.isNotBlank() } ?: req.id.toString()
                                        LegalizationStaffCard(
                                            item = req,
                                            canManageDocuments = legBoard.canManageDocuments,
                                            isMutating = state.isMutating,
                                            onAdvanceStatus = { nextStatus ->
                                                onUpdateLegalizationStatus(legKey, nextStatus, null, null) {}
                                            },
                                            onOpenReject = { rejectTarget = req },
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

    val availableBatches = state.board?.availableBatches.orEmpty()
    if (showSyncDialog && availableBatches.isNotEmpty()) {
        SyncBatchPickerDialog(
            batches = availableBatches,
            isMutating = state.isMutating,
            onDismiss = { showSyncDialog = false },
            onConfirm = { batchId ->
                onSyncBatch(batchId) { showSyncDialog = false }
            },
        )
    }

    issueSklTarget?.let { doc ->
        val docKey = doc.uuid.takeIf { it.isNotBlank() } ?: doc.id.toString()
        IssueSklDialog(
            doc = doc,
            isMutating = state.isMutating,
            onDismiss = { issueSklTarget = null },
            onConfirm = { sklNo, avg ->
                onIssueSkl(docKey, sklNo, avg) { issueSklTarget = null }
            },
        )
    }

    ijazahTarget?.let { doc ->
        val docKey = doc.uuid.takeIf { it.isNotBlank() } ?: doc.id.toString()
        RecordIjazahDialog(
            doc = doc,
            isMutating = state.isMutating,
            onDismiss = { ijazahTarget = null },
            onConfirm = { serial, status, notes ->
                onRecordIjazah(docKey, serial, status, notes) { ijazahTarget = null }
            },
        )
    }

    handoverTarget?.let { doc ->
        val docKey = doc.uuid.takeIf { it.isNotBlank() } ?: doc.id.toString()
        val canOverride = state.board?.permissions?.canOverrideClearance == true
        RecordHandoverDialog(
            doc = doc,
            canOverrideClearance = canOverride,
            isMutating = state.isMutating,
            onDismiss = { handoverTarget = null },
            onConfirm = { recipient, relation, overrideReason, notes ->
                onRecordHandover(docKey, recipient, relation, overrideReason, notes) {
                    handoverTarget = null
                }
            },
        )
    }

    rejectTarget?.let { req ->
        val legKey = req.uuid.takeIf { it.isNotBlank() } ?: req.id.toString()
        RejectLegalizationDialog(
            item = req,
            isMutating = state.isMutating,
            onDismiss = { rejectTarget = null },
            onConfirm = { reason ->
                onUpdateLegalizationStatus(legKey, "rejected", null, reason) {
                    rejectTarget = null
                }
            },
        )
    }
}

@Composable
private fun GraduationSummaryCard(
    summary: GraduationDocumentsSummaryDto,
    schoolYearName: String?,
) {
    val yearLabel = schoolYearName?.takeIf { it.isNotBlank() }
    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = stringResource(R.string.gdoc_summary_heading),
                style = SistaTheme.typography.titleSmall,
            )
            if (yearLabel != null) {
                Text(
                    text = stringResource(R.string.gdoc_school_year_line, yearLabel),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(
                    R.string.gdoc_summary_line_1,
                    summary.totalDocuments,
                    summary.sklIssuedCount,
                    summary.ijazahRegisteredCount,
                ),
                style = SistaTheme.typography.bodyMedium.tabular(),
            )
            Text(
                text = stringResource(
                    R.string.gdoc_summary_line_2,
                    summary.thumbprintCompletedCount,
                    summary.handoverReadyCount,
                    summary.handoverCompletedCount,
                ),
                style = SistaTheme.typography.bodySmall.tabular(),
                color = SistaTheme.colors.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    R.string.gdoc_summary_line_3,
                    summary.outstandingClearanceCount,
                    summary.openLegalizationsCount,
                ),
                style = SistaTheme.typography.bodySmall.tabular(),
                color = SistaTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GraduationDocumentStaffCard(
    doc: GraduationDocumentDto,
    canManageDocuments: Boolean,
    isMutating: Boolean,
    onIssueSkl: () -> Unit,
    onOpenPdf: (String) -> Unit,
    onCopyQrLink: (String) -> Unit,
    onRecordIjazah: () -> Unit,
    onRecordThumbprint: () -> Unit,
    onRefreshClearance: () -> Unit,
    onOpenHandover: () -> Unit,
) {
    val dash = stringResource(R.string.gdoc_value_dash)
    val notAvailable = stringResource(R.string.gdoc_not_available)
    val studentName = doc.studentName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.gdoc_student_fallback, doc.studentId)
    val classroomName = doc.classroomName?.takeIf { it.isNotBlank() } ?: dash
    val nisText = doc.nis?.takeIf { it.isNotBlank() } ?: dash
    val sklNo = doc.sklNumber?.takeIf { it.isNotBlank() }
    val ijazahNo = doc.ijazahSerialNumber?.takeIf { it.isNotBlank() }
    val sklPdfUrl = doc.sklPdfUrl?.takeIf { it.isNotBlank() }
    val sklVerifyUrl = doc.sklVerifyUrl?.takeIf { it.isNotBlank() }
    val examAvg = doc.finalExamAverage
    val avgText = if (examAvg != null) String.format(Locale.US, "%.2f", examAvg) else notAvailable
    val (handoverText, handoverTone) = handoverStatusPresentation(doc.handoverStatus)
    val (thumbText, thumbTone) = thumbprintStatusPresentation(doc.thumbprintStatus)
    val clearance = doc.clearance
    val handedTo = doc.handedOverTo?.takeIf { it.isNotBlank() }
    val overrideReason = doc.handoverOverrideReason?.takeIf { it.isNotBlank() }
    val overrideBy = doc.handoverOverrideByName?.takeIf { it.isNotBlank() }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = studentName,
                        style = SistaTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(R.string.gdoc_student_meta_line, nisText, classroomName),
                        style = SistaTheme.typography.bodySmall,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }
                StatusPill(text = handoverText, tone = handoverTone)
            }

            Text(
                text = stringResource(
                    R.string.gdoc_skl_line,
                    sklNo ?: notAvailable,
                    avgText,
                ),
                style = SistaTheme.typography.bodySmall.tabular(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.gdoc_ijazah_line, ijazahNo ?: notAvailable),
                    style = SistaTheme.typography.bodySmall.tabular(),
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = thumbText, tone = thumbTone)
            }

            Text(
                text = stringResource(
                    R.string.gdoc_clearance_line,
                    clearance.activeLibraryLoans,
                    clearance.activeAssetLoans,
                ),
                style = SistaTheme.typography.bodySmall.tabular(),
                color = if (clearance.requiresLeadershipOverride) {
                    SistaTheme.colors.error
                } else {
                    SistaTheme.colors.onSurfaceVariant
                },
            )

            if (clearance.unpaidBillingsCount > 0) {
                InlineBanner(
                    message = stringResource(
                        R.string.gdoc_billing_non_blocking_info,
                        clearance.unpaidBillingsCount,
                    ),
                    tone = StatusTone.Info,
                )
            }

            if (doc.handoverStatus == "handed_over" && handedTo != null) {
                Text(
                    text = stringResource(
                        R.string.gdoc_handed_over_audit_line,
                        handedTo,
                        doc.handedOverAt?.takeIf { it.isNotBlank() } ?: dash,
                    ),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
                if (overrideReason != null) {
                    InlineBanner(
                        message = stringResource(
                            R.string.gdoc_override_audit_line,
                            overrideBy ?: dash,
                            overrideReason,
                        ),
                        tone = StatusTone.Warning,
                    )
                }
            }

            if (sklPdfUrl != null || sklVerifyUrl != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    if (sklPdfUrl != null) {
                        SistaButton(
                            text = stringResource(R.string.gdoc_open_skl_pdf_btn),
                            onClick = { onOpenPdf(sklPdfUrl) },
                            variant = ButtonVariant.Secondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (sklVerifyUrl != null) {
                        SistaButton(
                            text = stringResource(R.string.gdoc_copy_qr_btn),
                            onClick = { onCopyQrLink(sklVerifyUrl) },
                            variant = ButtonVariant.Outlined,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (canManageDocuments) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    SistaButton(
                        text = stringResource(
                            if (doc.sklIssued) R.string.gdoc_reissue_skl_btn else R.string.gdoc_issue_skl_btn,
                        ),
                        onClick = onIssueSkl,
                        variant = ButtonVariant.Secondary,
                        enabled = !isMutating,
                        modifier = Modifier.weight(1f),
                    )
                    SistaButton(
                        text = stringResource(R.string.gdoc_refresh_clearance_btn),
                        onClick = onRefreshClearance,
                        variant = ButtonVariant.Outlined,
                        enabled = !isMutating,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (doc.handoverStatus != "handed_over") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        SistaButton(
                            text = stringResource(R.string.gdoc_record_ijazah_btn),
                            onClick = onRecordIjazah,
                            variant = ButtonVariant.Secondary,
                            enabled = !isMutating,
                            modifier = Modifier.weight(1f),
                        )
                        if (doc.thumbprintStatus != "completed") {
                            SistaButton(
                                text = stringResource(R.string.gdoc_record_thumbprint_btn),
                                onClick = onRecordThumbprint,
                                variant = ButtonVariant.Outlined,
                                enabled = !isMutating,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (ijazahNo != null) {
                        SistaButton(
                            text = stringResource(R.string.gdoc_handover_btn),
                            onClick = onOpenHandover,
                            enabled = !isMutating,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegalizationStaffCard(
    item: DocumentLegalizationDto,
    canManageDocuments: Boolean,
    isMutating: Boolean,
    onAdvanceStatus: (String) -> Unit,
    onOpenReject: () -> Unit,
) {
    val dash = stringResource(R.string.gdoc_value_dash)
    val studentName = item.studentName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.gdoc_student_fallback, item.studentId)
    val docTypeLabels = rememberLegalizationTypeLabelMap()
    val docTypeLabel = docTypeLabels[item.documentType]
        ?: item.documentTypeLabel.takeIf { it.isNotBlank() }
        ?: item.documentType
    val (statusText, statusTone) = legalizationStatusPresentation(item.status)
    val nextStatuses = remember(item.status) {
        GraduationDocumentsBoardViewModel.nextLegalizationStatuses(item.status)
    }
    val rejectedReason = item.rejectedReason?.takeIf { it.isNotBlank() }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = studentName, style = SistaTheme.typography.titleSmall)
                    Text(
                        text = stringResource(
                            R.string.gdoc_leg_type_copies_line,
                            docTypeLabel,
                            item.copiesCount,
                        ),
                        style = SistaTheme.typography.bodySmall,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }
                StatusPill(text = statusText, tone = statusTone)
            }

            Text(
                text = stringResource(R.string.gdoc_leg_purpose_line, item.purpose.ifBlank { dash }),
                style = SistaTheme.typography.bodySmall,
            )

            if (rejectedReason != null) {
                InlineBanner(
                    message = stringResource(R.string.gdoc_leg_rejected_reason_line, rejectedReason),
                    tone = StatusTone.Danger,
                )
            }

            if (canManageDocuments && nextStatuses.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    if ("verified" in nextStatuses) {
                        SistaButton(
                            text = stringResource(R.string.gdoc_leg_action_verify),
                            onClick = { onAdvanceStatus("verified") },
                            variant = ButtonVariant.Secondary,
                            enabled = !isMutating,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if ("ready_for_pickup" in nextStatuses) {
                        SistaButton(
                            text = stringResource(R.string.gdoc_leg_action_ready),
                            onClick = { onAdvanceStatus("ready_for_pickup") },
                            variant = ButtonVariant.Secondary,
                            enabled = !isMutating,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if ("completed" in nextStatuses) {
                        SistaButton(
                            text = stringResource(R.string.gdoc_leg_action_complete),
                            onClick = { onAdvanceStatus("completed") },
                            enabled = !isMutating,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if ("rejected" in nextStatuses) {
                    SistaButton(
                        text = stringResource(R.string.gdoc_leg_action_reject),
                        onClick = onOpenReject,
                        variant = ButtonVariant.Danger,
                        enabled = !isMutating,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncBatchPickerDialog(
    batches: List<GraduationBatchOptionDto>,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    var selectedBatchId by rememberSaveable { mutableStateOf(batches.first().id) }
    val batchIds = remember(batches) { batches.map { it.id } }
    val dash = stringResource(R.string.gdoc_value_dash)
    val batchLabels = remember(batches, dash) {
        batches.associate { batch ->
            val sk = batch.skNumber?.takeIf { it.isNotBlank() } ?: dash
            val year = batch.graduationYear.takeIf { it > 0 }?.toString() ?: dash
            batch.id to "$year ($sk)"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gdoc_sync_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = stringResource(R.string.gdoc_sync_dialog_body),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
                FilterChipFlowRow(
                    options = batchIds,
                    selected = selectedBatchId,
                    onSelect = { selectedBatchId = it },
                    label = { batchLabels[it].orEmpty() },
                )
            }
        },
        confirmButton = {
            SistaButton(
                text = stringResource(R.string.gdoc_confirm_sync_btn),
                onClick = { onConfirm(selectedBatchId) },
                loading = isMutating,
            )
        },
        dismissButton = {
            SistaButton(
                text = stringResource(R.string.gdoc_cancel_btn),
                onClick = onDismiss,
                variant = ButtonVariant.Text,
            )
        },
    )
}

@Composable
private fun IssueSklDialog(
    doc: GraduationDocumentDto,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (sklNumber: String?, finalExamAverage: Double?) -> Unit,
) {
    var sklNumber by rememberSaveable { mutableStateOf(doc.sklNumber.orEmpty()) }
    var avgText by rememberSaveable {
        val currentAvg = doc.finalExamAverage
        mutableStateOf(if (currentAvg != null) String.format(Locale.US, "%.2f", currentAvg) else "")
    }
    val studentName = doc.studentName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.gdoc_student_fallback, doc.studentId)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gdoc_issue_skl_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = stringResource(R.string.gdoc_issue_skl_dialog_body, studentName),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
                SistaTextField(
                    value = sklNumber,
                    onValueChange = { sklNumber = it },
                    label = stringResource(R.string.gdoc_skl_number_input_label),
                    helperText = stringResource(R.string.gdoc_skl_number_helper),
                )
                SistaTextField(
                    value = avgText,
                    onValueChange = { avgText = it },
                    label = stringResource(R.string.gdoc_exam_avg_input_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        },
        confirmButton = {
            val parsedAvg = avgText.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in 0.0..100.0 }
            SistaButton(
                text = stringResource(R.string.gdoc_confirm_issue_skl_btn),
                onClick = { onConfirm(sklNumber.takeIf { it.isNotBlank() }, parsedAvg) },
                loading = isMutating,
            )
        },
        dismissButton = {
            SistaButton(
                text = stringResource(R.string.gdoc_cancel_btn),
                onClick = onDismiss,
                variant = ButtonVariant.Text,
            )
        },
    )
}

@Composable
private fun RecordIjazahDialog(
    doc: GraduationDocumentDto,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (serialNumber: String, handoverStatus: String?, notes: String?) -> Unit,
) {
    var serial by rememberSaveable { mutableStateOf(doc.ijazahSerialNumber.orEmpty()) }
    var status by rememberSaveable {
        mutableStateOf(if (doc.handoverStatus == "ready") "ready" else "stored")
    }
    var notes by rememberSaveable { mutableStateOf(doc.handoverNotes.orEmpty()) }
    val statusLabels = rememberHandoverStatusLabelMap()
    val editableStatuses = remember { listOf("stored", "ready") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gdoc_ijazah_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SistaTextField(
                    value = serial,
                    onValueChange = { serial = it },
                    label = stringResource(R.string.gdoc_ijazah_serial_input_label),
                )
                Text(
                    text = stringResource(R.string.gdoc_ijazah_status_label),
                    style = SistaTheme.typography.labelMedium,
                )
                FilterChipFlowRow(
                    options = editableStatuses,
                    selected = status,
                    onSelect = { status = it },
                    label = { statusLabels[it].orEmpty() },
                )
                SistaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = stringResource(R.string.gdoc_notes_input_label),
                )
            }
        },
        confirmButton = {
            SistaButton(
                text = stringResource(R.string.gdoc_save_btn),
                onClick = { onConfirm(serial, status, notes) },
                enabled = serial.isNotBlank() && !isMutating,
                loading = isMutating,
            )
        },
        dismissButton = {
            SistaButton(
                text = stringResource(R.string.gdoc_cancel_btn),
                onClick = onDismiss,
                variant = ButtonVariant.Text,
            )
        },
    )
}

@Composable
private fun RecordHandoverDialog(
    doc: GraduationDocumentDto,
    canOverrideClearance: Boolean,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (recipient: String, relation: String, overrideReason: String?, notes: String?) -> Unit,
) {
    var recipient by rememberSaveable { mutableStateOf(doc.studentName.orEmpty()) }
    var relation by rememberSaveable { mutableStateOf("siswa_sendiri") }
    var overrideReason by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    val relationLabels = rememberHandoverRelationLabelMap()
    val clearance = doc.clearance
    val canSubmit = GraduationDocumentsBoardViewModel.canSubmitHandover(
        doc = doc,
        canOverrideClearance = canOverrideClearance,
        handedOverTo = recipient,
        overrideReason = overrideReason,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gdoc_handover_dialog_title)) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                if (clearance.unpaidBillingsCount > 0) {
                    item(key = "billing_non_blocking") {
                        InlineBanner(
                            message = stringResource(
                                R.string.gdoc_billing_non_blocking_info,
                                clearance.unpaidBillingsCount,
                            ),
                            tone = StatusTone.Info,
                        )
                    }
                }
                if (clearance.requiresLeadershipOverride) {
                    item(key = "override_notice") {
                        InlineBanner(
                            title = stringResource(R.string.gdoc_clearance_blocked_title),
                            message = if (canOverrideClearance) {
                                stringResource(
                                    R.string.gdoc_clearance_override_leader_body,
                                    clearance.activeLibraryLoans,
                                    clearance.activeAssetLoans,
                                )
                            } else {
                                stringResource(
                                    R.string.gdoc_clearance_escalate_staff_body,
                                    clearance.activeLibraryLoans,
                                    clearance.activeAssetLoans,
                                )
                            },
                            tone = if (canOverrideClearance) StatusTone.Warning else StatusTone.Danger,
                        )
                    }
                }
                item(key = "recipient_input") {
                    SistaTextField(
                        value = recipient,
                        onValueChange = { recipient = it },
                        label = stringResource(R.string.gdoc_recipient_input_label),
                    )
                }
                item(key = "relation_picker") {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(
                            text = stringResource(R.string.gdoc_relation_label),
                            style = SistaTheme.typography.labelMedium,
                        )
                        FilterChipFlowRow(
                            options = GraduationDocumentsBoardViewModel.VALID_HANDOVER_RELATIONS,
                            selected = relation,
                            onSelect = { relation = it },
                            label = { relationLabels[it].orEmpty() },
                        )
                    }
                }
                if (clearance.requiresLeadershipOverride && canOverrideClearance) {
                    item(key = "override_reason_input") {
                        val trimmedLen = overrideReason.trim().length
                        val tooShort = trimmedLen in 1 until GraduationDocumentsBoardViewModel.MIN_OVERRIDE_REASON_LENGTH
                        SistaTextField(
                            value = overrideReason,
                            onValueChange = { overrideReason = it },
                            label = stringResource(R.string.gdoc_override_reason_input_label),
                            helperText = stringResource(R.string.gdoc_override_reason_helper),
                            errorText = if (tooShort) stringResource(R.string.gdoc_override_reason_error) else null,
                            singleLine = false,
                            minLines = 2,
                        )
                    }
                }
                item(key = "notes_input") {
                    SistaTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = stringResource(R.string.gdoc_notes_input_label),
                    )
                }
            }
        },
        confirmButton = {
            SistaButton(
                text = stringResource(R.string.gdoc_confirm_handover_btn),
                onClick = {
                    onConfirm(
                        recipient,
                        relation,
                        overrideReason.takeIf { clearance.requiresLeadershipOverride },
                        notes,
                    )
                },
                enabled = canSubmit && !isMutating,
                loading = isMutating,
            )
        },
        dismissButton = {
            SistaButton(
                text = stringResource(R.string.gdoc_cancel_btn),
                onClick = onDismiss,
                variant = ButtonVariant.Text,
            )
        },
    )
}

@Composable
private fun RejectLegalizationDialog(
    item: DocumentLegalizationDto,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var reason by rememberSaveable { mutableStateOf("") }
    val studentName = item.studentName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.gdoc_student_fallback, item.studentId)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gdoc_reject_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = stringResource(R.string.gdoc_reject_dialog_body, studentName),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
                SistaTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = stringResource(R.string.gdoc_reject_reason_label),
                    singleLine = false,
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            SistaButton(
                text = stringResource(R.string.gdoc_confirm_reject_btn),
                onClick = { onConfirm(reason) },
                variant = ButtonVariant.Danger,
                enabled = reason.isNotBlank() && !isMutating,
                loading = isMutating,
            )
        },
        dismissButton = {
            SistaButton(
                text = stringResource(R.string.gdoc_cancel_btn),
                onClick = onDismiss,
                variant = ButtonVariant.Text,
            )
        },
    )
}

internal fun copyTextToClipboard(context: Context, clipLabel: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(clipLabel, text))
}

@Composable
internal fun rememberHandoverStatusLabelMap(): Map<String, String> {
    val stored = stringResource(R.string.gdoc_handover_stored)
    val ready = stringResource(R.string.gdoc_handover_ready)
    val handedOver = stringResource(R.string.gdoc_handover_handed_over)
    return remember(stored, ready, handedOver) {
        mapOf(
            "stored" to stored,
            "ready" to ready,
            "handed_over" to handedOver,
        )
    }
}

@Composable
internal fun rememberHandoverRelationLabelMap(): Map<String, String> {
    val self = stringResource(R.string.gdoc_relation_self)
    val parent = stringResource(R.string.gdoc_relation_parent)
    val guardian = stringResource(R.string.gdoc_relation_guardian)
    return remember(self, parent, guardian) {
        mapOf(
            "siswa_sendiri" to self,
            "orang_tua" to parent,
            "wali_kuasa" to guardian,
        )
    }
}

@Composable
internal fun rememberLegalizationTypeLabelMap(): Map<String, String> {
    val ijazah = stringResource(R.string.gdoc_type_ijazah)
    val skl = stringResource(R.string.gdoc_type_skl)
    val transkrip = stringResource(R.string.gdoc_type_transkrip)
    return remember(ijazah, skl, transkrip) {
        mapOf(
            "ijazah" to ijazah,
            "skl" to skl,
            "transkrip" to transkrip,
        )
    }
}

@Composable
internal fun rememberLegalizationStatusLabelMap(): Map<String, String> {
    val submitted = stringResource(R.string.gdoc_leg_status_submitted)
    val verified = stringResource(R.string.gdoc_leg_status_verified)
    val ready = stringResource(R.string.gdoc_leg_status_ready)
    val completed = stringResource(R.string.gdoc_leg_status_completed)
    val rejected = stringResource(R.string.gdoc_leg_status_rejected)
    return remember(submitted, verified, ready, completed, rejected) {
        mapOf(
            "submitted" to submitted,
            "verified" to verified,
            "ready_for_pickup" to ready,
            "completed" to completed,
            "rejected" to rejected,
        )
    }
}

@Composable
internal fun handoverStatusPresentation(status: String): Pair<String, StatusTone> = when (status) {
    "handed_over" -> stringResource(R.string.gdoc_handover_handed_over) to StatusTone.Success
    "ready" -> stringResource(R.string.gdoc_handover_ready) to StatusTone.Info
    else -> stringResource(R.string.gdoc_handover_stored) to StatusTone.Neutral
}

@Composable
internal fun thumbprintStatusPresentation(status: String): Pair<String, StatusTone> = when (status) {
    "completed" -> stringResource(R.string.gdoc_thumbprint_completed) to StatusTone.Success
    else -> stringResource(R.string.gdoc_thumbprint_pending) to StatusTone.Warning
}

@Composable
internal fun legalizationStatusPresentation(status: String): Pair<String, StatusTone> = when (status) {
    "completed" -> stringResource(R.string.gdoc_leg_status_completed) to StatusTone.Success
    "ready_for_pickup" -> stringResource(R.string.gdoc_leg_status_ready) to StatusTone.Brand
    "verified" -> stringResource(R.string.gdoc_leg_status_verified) to StatusTone.Info
    "rejected" -> stringResource(R.string.gdoc_leg_status_rejected) to StatusTone.Danger
    else -> stringResource(R.string.gdoc_leg_status_submitted) to StatusTone.Warning
}

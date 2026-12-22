package com.sultanagung1.sista.ui.snbp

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
import androidx.compose.material.icons.outlined.School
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
import com.sultanagung1.sista.data.model.SnbpBatchDto
import com.sultanagung1.sista.data.model.SnbpBatchSummaryDto
import com.sultanagung1.sista.data.model.SnbpRankingDto
import com.sultanagung1.sista.data.model.StudentUniversityPlanDto
import com.sultanagung1.sista.data.model.UniversityPlanAnalyticsDto
import com.sultanagung1.sista.feature.academic.R
import java.util.Locale

@Composable
fun SnbpBoardScreen(
    viewModel: SnbpBoardViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    val isLoadingAny = state.isLoadingBoard || state.isLoadingPlans
    LaunchedEffect(isLoadingAny) {
        if (!isLoadingAny) refreshRequested = false
    }

    SnbpBoardContent(
        state = state,
        refreshing = refreshRequested && isLoadingAny,
        onRefresh = {
            refreshRequested = true
            viewModel.loadAll()
        },
        onSelectTab = viewModel::selectTab,
        onSelectStatusFilter = viewModel::selectStatusFilter,
        onSelectPathwayFilter = viewModel::selectPathwayFilter,
        onGenerateBatch = viewModel::generateBatch,
        onSubmitBatch = viewModel::submitBatch,
        onApproveBatch = viewModel::approveBatch,
        onPublishBatch = viewModel::publishBatch,
        onRecordOptOut = viewModel::recordOptOut,
        onMarkPdssSynced = viewModel::markPdssSynced,
        onSaveUniversityPlan = viewModel::saveStaffUniversityPlan,
        onDismissBanner = viewModel::dismissBanner,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun SnbpBoardContent(
    state: SnbpBoardUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onSelectTab: (SnbpBoardTab) -> Unit,
    onSelectStatusFilter: (String?) -> Unit,
    onSelectPathwayFilter: (String?) -> Unit,
    onGenerateBatch: (String, Int?, String?, () -> Unit) -> Unit,
    onSubmitBatch: (String, String?) -> Unit,
    onApproveBatch: (String, String?) -> Unit,
    onPublishBatch: (String) -> Unit,
    onRecordOptOut: (String, String, () -> Unit) -> Unit,
    onMarkPdssSynced: (String) -> Unit,
    onSaveUniversityPlan: (
        studentId: Long,
        pathway: String,
        firstChoiceUniversity: String,
        firstChoiceMajor: String,
        secondChoiceUniversity: String?,
        secondChoiceMajor: String?,
        latestTryoutScore: Double?,
        admissionStatus: String,
        acceptedUniversity: String?,
        acceptedMajor: String?,
        counselorNotes: String?,
        onSuccess: () -> Unit,
    ) -> Unit,
    onDismissBanner: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    var showGenerateDialog by rememberSaveable { mutableStateOf(false) }
    var optOutTarget by remember { mutableStateOf<SnbpRankingDto?>(null) }
    var showStaffPlanDialog by rememberSaveable { mutableStateOf(false) }

    val tabRankingLabel = stringResource(R.string.snbp_tab_ranking)
    val tabPlansLabel = stringResource(R.string.snbp_tab_plans)
    val tabLabelMap = remember(tabRankingLabel, tabPlansLabel) {
        mapOf(
            SnbpBoardTab.Ranking to tabRankingLabel,
            SnbpBoardTab.UniversityPlans to tabPlansLabel,
        )
    }

    val statusAllLabel = stringResource(R.string.snbp_filter_all)
    val statusEligibleLabel = stringResource(R.string.snbp_status_eligible)
    val statusReserveLabel = stringResource(R.string.snbp_status_reserve)
    val statusOptedOutLabel = stringResource(R.string.snbp_status_opted_out)
    val statusNotEligibleLabel = stringResource(R.string.snbp_status_not_eligible)
    val statusFilterOptions = remember {
        listOf<String?>(null) + SnbpBoardViewModel.VALID_RANKING_STATUSES
    }
    val statusFilterLabels = remember(
        statusAllLabel,
        statusEligibleLabel,
        statusReserveLabel,
        statusOptedOutLabel,
        statusNotEligibleLabel,
    ) {
        mapOf(
            null to statusAllLabel,
            "eligible" to statusEligibleLabel,
            "reserve" to statusReserveLabel,
            "opted_out" to statusOptedOutLabel,
            "not_eligible" to statusNotEligibleLabel,
        )
    }

    val pathwayLabels = rememberPathwayLabelMap()
    val pathwayFilterOptions = remember {
        listOf<String?>(null) + SnbpBoardViewModel.VALID_PATHWAYS
    }
    val pathwayFilterLabels = remember(statusAllLabel, pathwayLabels) {
        buildMap<String?, String> {
            put(null, statusAllLabel)
            pathwayLabels.forEach { (k, v) -> put(k, v) }
        }
    }

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.snbp_board_title),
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
                        .testTag("snbp_board_list"),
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
                            options = SnbpBoardTab.entries,
                            selected = state.activeTab,
                            onSelect = onSelectTab,
                            label = { tabLabelMap[it].orEmpty() },
                        )
                    }

                    state.feedback?.let { fb ->
                        item(key = "feedback_banner") {
                            val promotedName = state.promotedStudentName
                            val msg = when (fb) {
                                SnbpBoardFeedback.BatchGenerated -> stringResource(R.string.snbp_fb_generated)
                                SnbpBoardFeedback.BatchSubmitted -> stringResource(R.string.snbp_fb_submitted)
                                SnbpBoardFeedback.BatchApproved -> stringResource(R.string.snbp_fb_approved)
                                SnbpBoardFeedback.BatchPublished -> stringResource(R.string.snbp_fb_published)
                                SnbpBoardFeedback.OptOutRecorded -> stringResource(R.string.snbp_fb_opt_out)
                                SnbpBoardFeedback.OptOutRecordedWithPromotion -> {
                                    if (!promotedName.isNullOrBlank()) {
                                        stringResource(R.string.snbp_fb_opt_out_promoted, promotedName)
                                    } else {
                                        stringResource(R.string.snbp_fb_opt_out)
                                    }
                                }
                                SnbpBoardFeedback.PdssSynced -> stringResource(R.string.snbp_fb_pdss_synced)
                                SnbpBoardFeedback.UniversityPlanSaved -> stringResource(R.string.snbp_fb_plan_saved)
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

                    if (state.activeTab == SnbpBoardTab.Ranking) {
                        val board = state.board
                        when {
                            state.isLoadingBoard && board == null -> {
                                item(key = "ranking_loading") { SkeletonList(rows = 4) }
                            }
                            board == null && state.errorMessage != null -> {
                                item(key = "ranking_error") {
                                    ErrorState(
                                        title = stringResource(R.string.snbp_board_error_title),
                                        body = state.errorMessage,
                                        onRetry = onRefresh,
                                    )
                                }
                            }
                            board != null -> {
                                val batch = board.batch
                                val summary = board.summary
                                val permissions = board.permissions

                                if (batch != null) {
                                    item(key = "quota_card") {
                                        SnbpQuotaSummaryCard(
                                            batch = batch,
                                            summary = summary,
                                            schoolYearName = board.schoolYear?.name,
                                        )
                                    }
                                }

                                if (summary != null && summary.incompleteSemestersCount > 0) {
                                    item(key = "incomplete_warning") {
                                        InlineBanner(
                                            title = stringResource(R.string.snbp_incomplete_warning_title),
                                            message = stringResource(
                                                R.string.snbp_incomplete_warning_body,
                                                summary.incompleteSemestersCount,
                                            ),
                                            tone = StatusTone.Warning,
                                        )
                                    }
                                }

                                val canRecalc = permissions.canManageSnbp && SnbpBoardViewModel.canRecalculate(batch)
                                val canSubmit = permissions.canManageSnbp &&
                                    batch != null &&
                                    SnbpBoardViewModel.canRecalculate(batch) &&
                                    (summary?.totalStudents ?: 0) > 0
                                val canApprove = SnbpBoardViewModel.canApproveBatch(
                                    batch = batch,
                                    canApproveSnbp = permissions.canApproveSnbp,
                                    currentUserId = state.currentUserId,
                                )
                                val isMakerCheckerBlocked = permissions.canApproveSnbp &&
                                    batch != null &&
                                    batch.status == "pending" &&
                                    !canApprove
                                val canPublish = SnbpBoardViewModel.canPublishBatch(batch, permissions)

                                if (canRecalc || canSubmit || canApprove || canPublish || isMakerCheckerBlocked) {
                                    item(key = "workflow_actions") {
                                        val batchKey = batch?.uuid?.takeIf { it.isNotBlank() }
                                            ?: batch?.id?.toString().orEmpty()
                                        SistaCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            variant = CardVariant.Highlighted,
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                                Text(
                                                    text = stringResource(R.string.snbp_workflow_heading),
                                                    style = SistaTheme.typography.titleSmall,
                                                )
                                                if (canRecalc) {
                                                    SistaButton(
                                                        text = stringResource(
                                                            if (batch == null) {
                                                                R.string.snbp_generate_btn
                                                            } else {
                                                                R.string.snbp_recalculate_btn
                                                            },
                                                        ),
                                                        onClick = { showGenerateDialog = true },
                                                        loading = state.isMutating,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                }
                                                if (canSubmit && batchKey.isNotBlank()) {
                                                    SistaButton(
                                                        text = stringResource(R.string.snbp_submit_btn),
                                                        onClick = { onSubmitBatch(batchKey, null) },
                                                        variant = ButtonVariant.Secondary,
                                                        loading = state.isMutating,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                }
                                                if (canApprove && batchKey.isNotBlank()) {
                                                    SistaButton(
                                                        text = stringResource(R.string.snbp_approve_btn),
                                                        onClick = { onApproveBatch(batchKey, null) },
                                                        loading = state.isMutating,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                }
                                                if (isMakerCheckerBlocked) {
                                                    InlineBanner(
                                                        message = stringResource(R.string.snbp_maker_checker_notice),
                                                        tone = StatusTone.Info,
                                                    )
                                                }
                                                if (canPublish && batchKey.isNotBlank()) {
                                                    SistaButton(
                                                        text = stringResource(R.string.snbp_publish_btn),
                                                        onClick = { onPublishBatch(batchKey) },
                                                        loading = state.isMutating,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item(key = "status_filter") {
                                    FilterChipFlowRow(
                                        options = statusFilterOptions,
                                        selected = state.selectedStatusFilter,
                                        onSelect = onSelectStatusFilter,
                                        label = { statusFilterLabels[it].orEmpty() },
                                    )
                                }

                                item(key = "rankings_header") {
                                    SectionHeader(title = stringResource(R.string.snbp_rankings_section))
                                }

                                if (board.rankings.isEmpty()) {
                                    item(key = "rankings_empty") {
                                        EmptyState(
                                            title = stringResource(R.string.snbp_empty_rankings_title),
                                            body = stringResource(R.string.snbp_empty_rankings_body),
                                            icon = Icons.Outlined.WorkspacePremium,
                                        )
                                    }
                                } else {
                                    items(board.rankings, key = { "rank_${it.id}" }) { ranking ->
                                        SnbpRankingCard(
                                            ranking = ranking,
                                            canManageSnbp = permissions.canManageSnbp,
                                            canRecordOptOut = permissions.canRecordOptOut,
                                            isMutating = state.isMutating,
                                            onOpenOptOut = { optOutTarget = ranking },
                                            onMarkPdssSynced = {
                                                val key = ranking.uuid.takeIf { it.isNotBlank() }
                                                    ?: ranking.id.toString()
                                                onMarkPdssSynced(key)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val plansBoard = state.plansBoard
                        when {
                            state.isLoadingPlans && plansBoard == null -> {
                                item(key = "plans_loading") { SkeletonList(rows = 4) }
                            }
                            plansBoard == null && state.plansErrorMessage != null -> {
                                item(key = "plans_error") {
                                    ErrorState(
                                        title = stringResource(R.string.snbp_plans_error_title),
                                        body = state.plansErrorMessage,
                                        onRetry = onRefresh,
                                    )
                                }
                            }
                            plansBoard != null -> {
                                val analytics = plansBoard.analytics
                                if (analytics != null) {
                                    item(key = "plans_analytics") {
                                        UniversityAnalyticsCard(analytics = analytics)
                                    }
                                }

                                val canCounsel = state.board?.permissions?.canCounselUniversityPlan == true
                                if (canCounsel) {
                                    item(key = "staff_plan_action") {
                                        SistaButton(
                                            text = stringResource(R.string.snbp_add_plan_btn),
                                            onClick = { showStaffPlanDialog = true },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }

                                item(key = "pathway_filter") {
                                    FilterChipFlowRow(
                                        options = pathwayFilterOptions,
                                        selected = state.selectedPathwayFilter,
                                        onSelect = onSelectPathwayFilter,
                                        label = { pathwayFilterLabels[it].orEmpty() },
                                    )
                                }

                                item(key = "plans_header") {
                                    SectionHeader(title = stringResource(R.string.snbp_plans_section))
                                }

                                if (plansBoard.plans.isEmpty()) {
                                    item(key = "plans_empty") {
                                        EmptyState(
                                            title = stringResource(R.string.snbp_empty_plans_title),
                                            body = stringResource(R.string.snbp_empty_plans_body),
                                            icon = Icons.Outlined.School,
                                        )
                                    }
                                } else {
                                    items(plansBoard.plans, key = { "plan_${it.id}" }) { plan ->
                                        StaffUniversityPlanCard(plan = plan)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showGenerateDialog) {
            GenerateSnbpDialog(
                initialGrade = state.board?.batch?.accreditationGrade ?: "A",
                initialQuota = state.board?.batch?.quotaPercent,
                isMutating = state.isMutating,
                onDismiss = { showGenerateDialog = false },
                onConfirm = { grade, quota, notes ->
                    onGenerateBatch(grade, quota, notes) {
                        showGenerateDialog = false
                    }
                },
            )
        }

        val currentOptOut = optOutTarget
        if (currentOptOut != null) {
            RecordOptOutDialog(
                ranking = currentOptOut,
                isMutating = state.isMutating,
                onDismiss = { optOutTarget = null },
                onConfirm = { reason ->
                    val key = currentOptOut.uuid.takeIf { it.isNotBlank() }
                        ?: currentOptOut.id.toString()
                    onRecordOptOut(key, reason) {
                        optOutTarget = null
                    }
                },
            )
        }

        if (showStaffPlanDialog) {
            StaffUpsertUniversityPlanDialog(
                isMutating = state.isMutating,
                onDismiss = { showStaffPlanDialog = false },
                onConfirm = { studentId, pathway, uni1, major1, uni2, major2, tryout, admStatus, accUni, accMajor, notes ->
                    onSaveUniversityPlan(
                        studentId,
                        pathway,
                        uni1,
                        major1,
                        uni2,
                        major2,
                        tryout,
                        admStatus,
                        accUni,
                        accMajor,
                        notes,
                    ) {
                        showStaffPlanDialog = false
                    }
                },
            )
        }
    }
}

@Composable
private fun SnbpQuotaSummaryCard(
    batch: SnbpBatchDto,
    summary: SnbpBatchSummaryDto?,
    schoolYearName: String?,
) {
    val batchStatusTone = when (batch.status) {
        "published" -> StatusTone.Success
        "approved" -> StatusTone.Info
        "pending" -> StatusTone.Warning
        "revision", "rejected" -> StatusTone.Danger
        else -> StatusTone.Neutral
    }
    val batchStatusText = when (batch.status) {
        "published" -> stringResource(R.string.snbp_batch_published)
        "approved" -> stringResource(R.string.snbp_batch_approved)
        "pending" -> stringResource(R.string.snbp_batch_pending)
        "revision" -> stringResource(R.string.snbp_batch_revision)
        "rejected" -> stringResource(R.string.snbp_batch_rejected)
        else -> stringResource(R.string.snbp_batch_draft)
    }
    val yearLabel = schoolYearName?.takeIf { it.isNotBlank() }
        ?: batch.schoolYearName?.takeIf { it.isNotBlank() }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(
                        R.string.snbp_quota_headline,
                        batch.accreditationGrade,
                        batch.quotaPercent,
                    ),
                    style = SistaTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = batchStatusText, tone = batchStatusTone)
            }
            if (yearLabel != null) {
                Text(
                    text = stringResource(R.string.snbp_school_year_line, yearLabel),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(
                    R.string.snbp_quota_metrics_line,
                    batch.totalGrade12Students,
                    summary?.eligibleCount ?: 0,
                    batch.eligibleQuotaCount,
                ),
                style = SistaTheme.typography.bodySmall.tabular(),
                color = SistaTheme.colors.onSurface,
            )
            if (summary != null) {
                Text(
                    text = stringResource(
                        R.string.snbp_pdss_progress_line,
                        summary.pdssSyncedCount,
                        summary.eligibleCount,
                        summary.reserveCount,
                        summary.optedOutCount,
                    ),
                    style = SistaTheme.typography.labelSmall.tabular(),
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SnbpRankingCard(
    ranking: SnbpRankingDto,
    canManageSnbp: Boolean,
    canRecordOptOut: Boolean,
    isMutating: Boolean,
    onOpenOptOut: () -> Unit,
    onMarkPdssSynced: () -> Unit,
) {
    val studentName = ranking.studentName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.snbp_student_fallback, ranking.studentId)
    val classroomName = ranking.classroomName?.takeIf { it.isNotBlank() }
    val dash = stringResource(R.string.snbp_value_dash)
    val overallVal = ranking.overallAverage
    val supportingVal = ranking.supportingAverage
    val overallText = if (overallVal != null) String.format(Locale.US, "%.2f", overallVal) else dash
    val supportingText = if (supportingVal != null) String.format(Locale.US, "%.2f", supportingVal) else dash
    val promotedAt = ranking.promotedFromReserveAt?.takeIf { it.isNotBlank() }
    val pdssSyncedAt = ranking.pdssSyncedAt?.takeIf { it.isNotBlank() }
    val optOutReason = ranking.optOutReason?.takeIf { it.isNotBlank() }

    val (statusText, statusTone) = rankingStatusPresentation(ranking.eligibilityStatus)

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.snbp_rank_title, ranking.rankPosition, studentName),
                    style = SistaTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = statusText, tone = statusTone)
            }

            if (classroomName != null) {
                Text(
                    text = stringResource(
                        R.string.snbp_student_meta_line,
                        classroomName,
                        ranking.nis?.takeIf { it.isNotBlank() } ?: dash,
                        ranking.nisn?.takeIf { it.isNotBlank() } ?: dash,
                    ),
                    style = SistaTheme.typography.labelSmall.tabular(),
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusPill(
                    text = if (ranking.isCompleteSemesters) {
                        stringResource(R.string.snbp_semesters_complete_badge, ranking.semestersCount)
                    } else {
                        stringResource(R.string.snbp_semesters_incomplete_badge, ranking.semestersCount)
                    },
                    tone = if (ranking.isCompleteSemesters) StatusTone.Success else StatusTone.Warning,
                )
                if (promotedAt != null) {
                    StatusPill(
                        text = stringResource(R.string.snbp_promoted_badge),
                        tone = StatusTone.Info,
                    )
                }
                if (pdssSyncedAt != null) {
                    StatusPill(
                        text = stringResource(R.string.snbp_pdss_synced_badge),
                        tone = StatusTone.Brand,
                    )
                }
            }

            Text(
                text = stringResource(
                    R.string.snbp_scores_line,
                    overallText,
                    supportingText,
                    ranking.verifiedAchievementCount,
                ),
                style = SistaTheme.typography.bodySmall.tabular(),
                color = SistaTheme.colors.onSurface,
            )

            if (optOutReason != null) {
                Text(
                    text = stringResource(R.string.snbp_opt_out_reason_line, optOutReason),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            val showPdssBtn = canManageSnbp && ranking.eligibilityStatus == "eligible" && pdssSyncedAt == null
            val showOptOutBtn = canRecordOptOut && ranking.eligibilityStatus in setOf("eligible", "reserve")
            if (showPdssBtn || showOptOutBtn) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    if (showPdssBtn) {
                        SistaButton(
                            text = stringResource(R.string.snbp_mark_pdss_btn),
                            onClick = onMarkPdssSynced,
                            loading = isMutating,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (showOptOutBtn) {
                        SistaButton(
                            text = stringResource(R.string.snbp_opt_out_btn),
                            onClick = onOpenOptOut,
                            variant = ButtonVariant.Secondary,
                            enabled = !isMutating,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UniversityAnalyticsCard(analytics: UniversityPlanAnalyticsDto) {
    val dash = stringResource(R.string.snbp_value_dash)
    val avgTryout = analytics.averageTryoutScore
    val tryoutText = if (avgTryout != null) String.format(Locale.US, "%.2f", avgTryout) else dash

    SistaCard(
        modifier = Modifier.fillMaxWidth(),
        variant = CardVariant.Highlighted,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = stringResource(R.string.snbp_analytics_heading),
                style = SistaTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(
                    R.string.snbp_analytics_totals_line,
                    analytics.totalPlans,
                    analytics.acceptedCount,
                    tryoutText,
                ),
                style = SistaTheme.typography.bodySmall.tabular(),
                color = SistaTheme.colors.onSurface,
            )
            InlineBanner(
                title = stringResource(R.string.snbp_ybwsa_highlight_title),
                message = stringResource(
                    R.string.snbp_ybwsa_highlight_body,
                    analytics.ybwsaUnissulaCount,
                    analytics.ybwsaUnissulaAcceptedCount,
                ),
                tone = StatusTone.Success,
            )
            if (analytics.topUniversities.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.snbp_top_universities_heading),
                    style = SistaTheme.typography.labelMedium,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
                analytics.topUniversities.take(5).forEach { target ->
                    Text(
                        text = stringResource(
                            R.string.snbp_top_university_row,
                            target.university,
                            target.applicantsCount,
                            target.acceptedCount,
                        ),
                        style = SistaTheme.typography.bodySmall.tabular(),
                        color = SistaTheme.colors.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun StaffUniversityPlanCard(plan: StudentUniversityPlanDto) {
    val studentName = plan.studentName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.snbp_student_fallback, plan.studentId)
    val pathwayText = pathwayLabelText(plan.pathway)
    val (admText, admTone) = admissionStatusPresentation(plan.admissionStatus)
    val isYbwsa = plan.pathway == "ybwsa_unissula"
    val secondUni = plan.secondChoiceUniversity?.takeIf { it.isNotBlank() }
    val secondMajor = plan.secondChoiceMajor?.takeIf { it.isNotBlank() }
    val tryout = plan.latestTryoutScore
    val acceptedUni = plan.acceptedUniversity?.takeIf { it.isNotBlank() }
    val acceptedMajor = plan.acceptedMajor?.takeIf { it.isNotBlank() }
    val counselorNotes = plan.counselorNotes?.takeIf { it.isNotBlank() }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = studentName,
                    style = SistaTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = admText, tone = admTone)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                StatusPill(
                    text = pathwayText,
                    tone = if (isYbwsa) StatusTone.Success else StatusTone.Brand,
                )
                plan.classroomName?.takeIf { it.isNotBlank() }?.let { cls ->
                    StatusPill(text = cls, tone = StatusTone.Neutral)
                }
            }

            Text(
                text = stringResource(
                    R.string.snbp_plan_choice_1_line,
                    plan.firstChoiceUniversity,
                    plan.firstChoiceMajor,
                ),
                style = SistaTheme.typography.bodySmall,
                color = SistaTheme.colors.onSurface,
            )

            if (secondUni != null) {
                Text(
                    text = stringResource(
                        R.string.snbp_plan_choice_2_line,
                        secondUni,
                        secondMajor ?: stringResource(R.string.snbp_value_dash),
                    ),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            if (tryout != null) {
                Text(
                    text = stringResource(
                        R.string.snbp_plan_tryout_line,
                        String.format(Locale.US, "%.2f", tryout),
                    ),
                    style = SistaTheme.typography.labelSmall.tabular(),
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            if (acceptedUni != null) {
                Text(
                    text = stringResource(
                        R.string.snbp_plan_accepted_line,
                        acceptedUni,
                        acceptedMajor ?: stringResource(R.string.snbp_value_dash),
                    ),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.primary,
                )
            }

            if (counselorNotes != null) {
                Text(
                    text = stringResource(R.string.snbp_counselor_notes_line, counselorNotes),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GenerateSnbpDialog(
    initialGrade: String,
    initialQuota: Int?,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (grade: String, quotaPercent: Int?, notes: String?) -> Unit,
) {
    var grade by rememberSaveable { mutableStateOf(initialGrade) }
    var quotaText by rememberSaveable {
        mutableStateOf((initialQuota ?: SnbpBoardViewModel.defaultQuotaForGrade(initialGrade)).toString())
    }
    var notes by rememberSaveable { mutableStateOf("") }

    val gradeLabels = mapOf(
        "A" to stringResource(R.string.snbp_grade_a_chip),
        "B" to stringResource(R.string.snbp_grade_b_chip),
        "C" to stringResource(R.string.snbp_grade_c_chip),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.snbp_generate_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = stringResource(R.string.snbp_accreditation_label),
                    style = SistaTheme.typography.labelMedium,
                )
                FilterChipFlowRow(
                    options = SnbpBoardViewModel.VALID_ACCREDITATION_GRADES,
                    selected = grade,
                    onSelect = { selected ->
                        grade = selected
                        quotaText = SnbpBoardViewModel.defaultQuotaForGrade(selected).toString()
                    },
                    label = { gradeLabels[it].orEmpty() },
                )
                SistaTextField(
                    value = quotaText,
                    onValueChange = { quotaText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.snbp_quota_input_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                SistaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = stringResource(R.string.snbp_notes_input_label),
                )
            }
        },
        confirmButton = {
            val parsedQuota = quotaText.toIntOrNull()?.takeIf { it in 1..100 }
            SistaButton(
                text = stringResource(R.string.snbp_confirm_generate_btn),
                onClick = { onConfirm(grade, parsedQuota, notes) },
                loading = isMutating,
            )
        },
        dismissButton = {
            SistaButton(
                text = stringResource(R.string.snbp_cancel_btn),
                onClick = onDismiss,
                variant = ButtonVariant.Text,
            )
        },
    )
}

@Composable
private fun RecordOptOutDialog(
    ranking: SnbpRankingDto,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit,
) {
    var reason by rememberSaveable { mutableStateOf("") }
    val studentName = ranking.studentName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.snbp_student_fallback, ranking.studentId)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.snbp_opt_out_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = stringResource(R.string.snbp_opt_out_dialog_body, studentName),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
                SistaTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = stringResource(R.string.snbp_opt_out_reason_label),
                )
            }
        },
        confirmButton = {
            SistaButton(
                text = stringResource(R.string.snbp_confirm_opt_out_btn),
                onClick = { onConfirm(reason) },
                enabled = reason.isNotBlank() && !isMutating,
                loading = isMutating,
            )
        },
        dismissButton = {
            SistaButton(
                text = stringResource(R.string.snbp_cancel_btn),
                onClick = onDismiss,
                variant = ButtonVariant.Text,
            )
        },
    )
}

@Composable
private fun StaffUpsertUniversityPlanDialog(
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        studentId: Long,
        pathway: String,
        firstChoiceUniversity: String,
        firstChoiceMajor: String,
        secondChoiceUniversity: String?,
        secondChoiceMajor: String?,
        latestTryoutScore: Double?,
        admissionStatus: String,
        acceptedUniversity: String?,
        acceptedMajor: String?,
        counselorNotes: String?,
    ) -> Unit,
) {
    var studentIdText by rememberSaveable { mutableStateOf("") }
    var pathway by rememberSaveable { mutableStateOf("snbp") }
    var firstUni by rememberSaveable { mutableStateOf("") }
    var firstMajor by rememberSaveable { mutableStateOf("") }
    var secondUni by rememberSaveable { mutableStateOf("") }
    var secondMajor by rememberSaveable { mutableStateOf("") }
    var tryoutText by rememberSaveable { mutableStateOf("") }
    var admissionStatus by rememberSaveable { mutableStateOf("planning") }
    var acceptedUni by rememberSaveable { mutableStateOf("") }
    var acceptedMajor by rememberSaveable { mutableStateOf("") }
    var counselorNotes by rememberSaveable { mutableStateOf("") }

    val pathwayLabels = rememberPathwayLabelMap()
    val admissionLabels = rememberAdmissionStatusLabelMap()

    val studentId = studentIdText.toLongOrNull()
    val canSubmit = studentId != null &&
        studentId > 0L &&
        firstUni.isNotBlank() &&
        firstMajor.isNotBlank() &&
        StudentUniversityPlanViewModel.isAcceptedUniversityValid(admissionStatus, acceptedUni)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.snbp_staff_plan_dialog_title)) },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                item {
                    SistaTextField(
                        value = studentIdText,
                        onValueChange = { studentIdText = it.filter(Char::isDigit) },
                        label = stringResource(R.string.snbp_student_id_label),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                item {
                    FilterChipFlowRow(
                        options = SnbpBoardViewModel.VALID_PATHWAYS,
                        selected = pathway,
                        onSelect = { pathway = it },
                        label = { pathwayLabels[it].orEmpty() },
                    )
                }
                item {
                    SistaTextField(
                        value = firstUni,
                        onValueChange = { firstUni = it },
                        label = stringResource(R.string.snbp_first_uni_label),
                    )
                }
                item {
                    SistaTextField(
                        value = firstMajor,
                        onValueChange = { firstMajor = it },
                        label = stringResource(R.string.snbp_first_major_label),
                    )
                }
                item {
                    SistaTextField(
                        value = secondUni,
                        onValueChange = { secondUni = it },
                        label = stringResource(R.string.snbp_second_uni_label),
                    )
                }
                item {
                    SistaTextField(
                        value = secondMajor,
                        onValueChange = { secondMajor = it },
                        label = stringResource(R.string.snbp_second_major_label),
                    )
                }
                item {
                    SistaTextField(
                        value = tryoutText,
                        onValueChange = { tryoutText = it },
                        label = stringResource(R.string.snbp_tryout_score_label),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                }
                item {
                    FilterChipFlowRow(
                        options = SnbpBoardViewModel.VALID_ADMISSION_STATUSES,
                        selected = admissionStatus,
                        onSelect = { admissionStatus = it },
                        label = { admissionLabels[it].orEmpty() },
                    )
                }
                if (admissionStatus == "accepted") {
                    item {
                        SistaTextField(
                            value = acceptedUni,
                            onValueChange = { acceptedUni = it },
                            label = stringResource(R.string.snbp_accepted_uni_label),
                        )
                    }
                    item {
                        SistaTextField(
                            value = acceptedMajor,
                            onValueChange = { acceptedMajor = it },
                            label = stringResource(R.string.snbp_accepted_major_label),
                        )
                    }
                }
                item {
                    SistaTextField(
                        value = counselorNotes,
                        onValueChange = { counselorNotes = it },
                        label = stringResource(R.string.snbp_counselor_notes_label),
                    )
                }
            }
        },
        confirmButton = {
            SistaButton(
                text = stringResource(R.string.snbp_save_plan_btn),
                onClick = {
                    val id = studentId ?: return@SistaButton
                    onConfirm(
                        id,
                        pathway,
                        firstUni,
                        firstMajor,
                        secondUni,
                        secondMajor,
                        tryoutText.replace(',', '.').toDoubleOrNull(),
                        admissionStatus,
                        acceptedUni,
                        acceptedMajor,
                        counselorNotes,
                    )
                },
                enabled = canSubmit && !isMutating,
                loading = isMutating,
            )
        },
        dismissButton = {
            SistaButton(
                text = stringResource(R.string.snbp_cancel_btn),
                onClick = onDismiss,
                variant = ButtonVariant.Text,
            )
        },
    )
}

@Composable
internal fun rankingStatusPresentation(status: String): Pair<String, StatusTone> = when (status) {
    "eligible" -> stringResource(R.string.snbp_status_eligible) to StatusTone.Success
    "reserve" -> stringResource(R.string.snbp_status_reserve) to StatusTone.Info
    "opted_out" -> stringResource(R.string.snbp_status_opted_out) to StatusTone.Warning
    else -> stringResource(R.string.snbp_status_not_eligible) to StatusTone.Neutral
}

@Composable
internal fun admissionStatusPresentation(status: String): Pair<String, StatusTone> = when (status) {
    "accepted" -> stringResource(R.string.snbp_admission_accepted) to StatusTone.Success
    "registered" -> stringResource(R.string.snbp_admission_registered) to StatusTone.Info
    "not_accepted" -> stringResource(R.string.snbp_admission_not_accepted) to StatusTone.Danger
    else -> stringResource(R.string.snbp_admission_planning) to StatusTone.Neutral
}

@Composable
internal fun pathwayLabelText(pathway: String): String = when (pathway) {
    "snbp" -> stringResource(R.string.snbp_pathway_snbp)
    "snbt" -> stringResource(R.string.snbp_pathway_snbt)
    "mandiri" -> stringResource(R.string.snbp_pathway_mandiri)
    "ybwsa_unissula" -> stringResource(R.string.snbp_pathway_ybwsa_unissula)
    "kedinasan" -> stringResource(R.string.snbp_pathway_kedinasan)
    "kerja_wirausaha" -> stringResource(R.string.snbp_pathway_kerja_wirausaha)
    else -> pathway
}

@Composable
internal fun rememberPathwayLabelMap(): Map<String, String> {
    val snbp = stringResource(R.string.snbp_pathway_snbp)
    val snbt = stringResource(R.string.snbp_pathway_snbt)
    val mandiri = stringResource(R.string.snbp_pathway_mandiri)
    val ybwsa = stringResource(R.string.snbp_pathway_ybwsa_unissula)
    val kedinasan = stringResource(R.string.snbp_pathway_kedinasan)
    val kerja = stringResource(R.string.snbp_pathway_kerja_wirausaha)
    return remember(snbp, snbt, mandiri, ybwsa, kedinasan, kerja) {
        mapOf(
            "snbp" to snbp,
            "snbt" to snbt,
            "mandiri" to mandiri,
            "ybwsa_unissula" to ybwsa,
            "kedinasan" to kedinasan,
            "kerja_wirausaha" to kerja,
        )
    }
}

@Composable
internal fun rememberAdmissionStatusLabelMap(): Map<String, String> {
    val planning = stringResource(R.string.snbp_admission_planning)
    val registered = stringResource(R.string.snbp_admission_registered)
    val accepted = stringResource(R.string.snbp_admission_accepted)
    val notAccepted = stringResource(R.string.snbp_admission_not_accepted)
    return remember(planning, registered, accepted, notAccepted) {
        mapOf(
            "planning" to planning,
            "registered" to registered,
            "accepted" to accepted,
            "not_accepted" to notAccepted,
        )
    }
}

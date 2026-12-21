package com.sultanagung1.sista.ui.piket

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.SwapHoriz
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
import com.sultanagung1.sista.data.model.DailyDutyLogDto
import com.sultanagung1.sista.data.model.DutyBoardDataDto
import com.sultanagung1.sista.data.model.TeacherSubstitutionDto
import com.sultanagung1.sista.data.model.UnassignedScheduleSlotDto
import com.sultanagung1.sista.feature.academic.R

private enum class DutyBoardTab(@param:StringRes val labelRes: Int) {
    SLOTS(R.string.piket_tab_slots),
    SUBSTITUTIONS(R.string.piket_tab_inval),
    LOG(R.string.piket_tab_log),
    RECAP(R.string.piket_tab_recap),
}

private enum class SubstitutionModeOption(
    val apiValue: String,
    @param:StringRes val labelRes: Int,
) {
    INVAL("inval_teacher", R.string.piket_mode_inval),
    TASK("independent_task", R.string.piket_mode_task),
    MERGED("merged_class", R.string.piket_mode_merged),
}

@Composable
fun DutyBoardScreen(
    viewModel: DutyBoardViewModel,
    onOpenGatePass: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    DutyBoardContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.loadBoard()
            viewModel.loadMonthlyRecap()
        },
        onAssignSubstitution = { slot, mode, subId, task, notes, onDone ->
            viewModel.assignSubstitution(
                scheduleId = slot.scheduleId,
                mode = mode,
                substituteTeacherId = subId,
                leaveRequestId = slot.leaveRequestId,
                taskInstruction = task,
                notes = notes,
                onSuccess = onDone,
            )
        },
        onCancelSubstitution = viewModel::cancelSubstitution,
        onSaveDailyLog = viewModel::saveDailyLog,
        onSubmitDailyLog = viewModel::submitDailyLog,
        onReviewDailyLog = viewModel::reviewDailyLog,
        onDismissBanner = viewModel::dismissBanner,
        onOpenGatePass = onOpenGatePass,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun DutyBoardContent(
    state: DutyBoardUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onAssignSubstitution: (
        slot: UnassignedScheduleSlotDto,
        mode: String,
        substituteTeacherId: Long?,
        taskInstruction: String?,
        notes: String?,
        onDone: () -> Unit,
    ) -> Unit,
    onCancelSubstitution: (substitutionKey: String, reason: String?) -> Unit,
    onSaveDailyLog: (summary: String, incidents: String, guestCount: Int?, emptyClassCount: Int?) -> Unit,
    onSubmitDailyLog: (logKey: String) -> Unit,
    onReviewDailyLog: (logKey: String, reviewNotes: String?) -> Unit,
    onDismissBanner: () -> Unit,
    onOpenGatePass: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableStateOf(DutyBoardTab.SLOTS) }
    var assignTarget by remember { mutableStateOf<UnassignedScheduleSlotDto?>(null) }

    val tabLabels = DutyBoardTab.entries.associateWith { stringResource(it.labelRes) }
    val modeLabels = SubstitutionModeOption.entries.associateWith { stringResource(it.labelRes) }

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.piket_title),
                    subtitle = state.board?.let { listOfNotNull(it.dayName, it.date.takeIf(String::isNotBlank)).joinToString(", ") },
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
                        .testTag("duty_board_list"),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.sm,
                        bottom = Spacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    state.feedback?.let { fb ->
                        item(key = "feedback") {
                            val message = when (fb) {
                                DutyBoardFeedback.SubstitutionAssigned -> stringResource(R.string.piket_fb_sub_assigned)
                                DutyBoardFeedback.SubstitutionCancelled -> stringResource(R.string.piket_fb_sub_cancelled)
                                DutyBoardFeedback.DailyLogSaved -> stringResource(R.string.piket_fb_log_saved)
                                DutyBoardFeedback.DailyLogSubmitted -> stringResource(R.string.piket_fb_log_submitted)
                                DutyBoardFeedback.DailyLogReviewed -> stringResource(R.string.piket_fb_log_reviewed)
                            }
                            InlineBanner(
                                message = message,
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

                    when {
                        state.isLoading && state.board == null -> {
                            item(key = "loading") { SkeletonList(rows = 4) }
                        }
                        state.board == null && state.errorMessage != null -> {
                            item(key = "error") {
                                ErrorState(
                                    title = stringResource(R.string.piket_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRefresh,
                                )
                            }
                        }
                        state.board != null -> {
                            val board = state.board
                            item(key = "summary") {
                                DutySummaryStrip(
                                    board = board,
                                    onOpenGatePass = onOpenGatePass,
                                )
                            }

                            item(key = "tabs") {
                                FilterChipFlowRow(
                                    options = DutyBoardTab.entries,
                                    selected = selectedTab,
                                    onSelect = { selectedTab = it },
                                    label = { tabLabels[it].orEmpty() },
                                )
                            }

                            when (selectedTab) {
                                DutyBoardTab.SLOTS -> {
                                    item(key = "duty_teachers_header") {
                                        SectionHeader(title = stringResource(R.string.piket_section_duty_teachers))
                                    }
                                    item(key = "duty_teachers_card") {
                                        DutyTeachersCard(board = board)
                                    }

                                    item(key = "unassigned_header") {
                                        SectionHeader(title = stringResource(R.string.piket_section_unassigned))
                                    }
                                    if (board.unassignedSlots.isEmpty()) {
                                        item(key = "no_unassigned") {
                                            EmptyState(
                                                title = stringResource(R.string.piket_no_unassigned_title),
                                                body = stringResource(R.string.piket_no_unassigned_body),
                                                icon = Icons.Outlined.EventAvailable,
                                            )
                                        }
                                    } else {
                                        items(board.unassignedSlots, key = { "slot_${it.scheduleId}" }) { slot ->
                                            UnassignedSlotCard(
                                                slot = slot,
                                                canManageDuty = board.permissions.canManageDuty,
                                                onAssignClick = { assignTarget = slot },
                                            )
                                        }
                                    }

                                    if (board.teachersOnLeave.isNotEmpty()) {
                                        item(key = "leave_header") {
                                            SectionHeader(title = stringResource(R.string.piket_section_on_leave))
                                        }
                                        items(board.teachersOnLeave, key = { "leave_${it.id}" }) { leave ->
                                            SistaCard(modifier = Modifier.fillMaxWidth()) {
                                                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = leave.teacherName.orEmpty(),
                                                            style = SistaTheme.typography.titleSmall,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                        leave.typeLabel?.takeIf { it.isNotBlank() }?.let { typeLabel ->
                                                            StatusPill(text = typeLabel, tone = StatusTone.Warning)
                                                        }
                                                    }
                                                    leave.reason?.takeIf { it.isNotBlank() }?.let { reason ->
                                                        Text(
                                                            text = reason,
                                                            style = SistaTheme.typography.bodySmall,
                                                            color = SistaTheme.colors.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (board.overdueSessions.isNotEmpty()) {
                                        item(key = "overdue_header") {
                                            SectionHeader(title = stringResource(R.string.piket_section_overdue))
                                        }
                                        items(board.overdueSessions, key = { "overdue_${it.id}" }) { overdue ->
                                            SistaCard(modifier = Modifier.fillMaxWidth(), variant = CardVariant.Highlighted) {
                                                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                                    Text(
                                                        text = listOfNotNull(overdue.classroomName, overdue.subjectName).joinToString(" · "),
                                                        style = SistaTheme.typography.titleSmall,
                                                    )
                                                    Text(
                                                        text = overdue.substituteTeacherName ?: overdue.teacherName.orEmpty(),
                                                        style = SistaTheme.typography.bodySmall,
                                                        color = SistaTheme.colors.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                DutyBoardTab.SUBSTITUTIONS -> {
                                    if (board.substitutions.isEmpty()) {
                                        item(key = "no_subs") {
                                            EmptyState(
                                                title = stringResource(R.string.piket_no_subs_title),
                                                body = stringResource(R.string.piket_no_subs_body),
                                                icon = Icons.Outlined.SwapHoriz,
                                            )
                                        }
                                    } else {
                                        items(board.substitutions, key = { "sub_${it.id}" }) { sub ->
                                            SubstitutionCard(
                                                sub = sub,
                                                canManageDuty = board.permissions.canManageDuty,
                                                isMutating = state.isMutating,
                                                onCancel = {
                                                    val key = sub.uuid.ifBlank { sub.id.toString() }
                                                    onCancelSubstitution(key, null)
                                                },
                                            )
                                        }
                                    }
                                }

                                DutyBoardTab.LOG -> {
                                    item(key = "daily_log_panel") {
                                        DailyDutyLogSection(
                                            board = board,
                                            currentUserId = state.currentUserId,
                                            isMutating = state.isMutating,
                                            onSave = onSaveDailyLog,
                                            onSubmit = onSubmitDailyLog,
                                            onReview = onReviewDailyLog,
                                        )
                                    }
                                }

                                DutyBoardTab.RECAP -> {
                                    item(key = "recap_section") {
                                        MonthlyRecapSection(state = state)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        assignTarget?.let { slot ->
            AssignSubstitutionDialog(
                slot = slot,
                modeLabels = modeLabels,
                isMutating = state.isMutating,
                errorMessage = state.actionErrorMessage,
                onDismiss = { assignTarget = null },
                onConfirm = { mode, subTeacherId, taskInstruction, notes ->
                    onAssignSubstitution(slot, mode, subTeacherId, taskInstruction, notes) {
                        assignTarget = null
                    }
                },
            )
        }
    }
}

@Composable
private fun DutySummaryStrip(
    board: DutyBoardDataDto,
    onOpenGatePass: () -> Unit,
) {
    val s = board.summary
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            MetricTile(
                label = stringResource(R.string.piket_metric_duty),
                value = s.dutyTeacherCount.toString(),
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = stringResource(R.string.piket_metric_open_slots),
                value = s.unassignedSlotsCount.toString(),
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = stringResource(R.string.piket_metric_inval),
                value = s.substitutionsCount.toString(),
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            MetricTile(
                label = stringResource(R.string.piket_metric_gate_out),
                value = s.checkedOutCount.toString(),
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = stringResource(R.string.piket_metric_tardy),
                value = s.tardyCount.toString(),
                modifier = Modifier.weight(1f),
            )
        }
        SistaButton(
            text = stringResource(R.string.piket_open_gate_pass),
            onClick = onOpenGatePass,
            variant = ButtonVariant.Secondary,
            leadingIcon = Icons.Outlined.QrCodeScanner,
            fullWidth = true,
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    SistaCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Text(
                text = label,
                style = SistaTheme.typography.labelSmall,
                color = SistaTheme.colors.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                style = SistaTheme.typography.titleLarge.tabular(),
                color = SistaTheme.colors.onSurface,
            )
        }
    }
}

@Composable
private fun DutyTeachersCard(board: DutyBoardDataDto) {
    SistaCard(modifier = Modifier.fillMaxWidth()) {
        if (board.dutyTeachers.isEmpty()) {
            Text(
                text = stringResource(R.string.piket_no_duty_teachers),
                style = SistaTheme.typography.bodyMedium,
                color = SistaTheme.colors.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                board.dutyTeachers.forEachIndexed { idx, teacher ->
                    if (idx > 0) HorizontalDivider(color = SistaTheme.colors.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = teacher.teacherName.orEmpty(),
                            style = SistaTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        val isCoord = teacher.roleType.equals("koordinator", ignoreCase = true)
                        StatusPill(
                            text = stringResource(
                                if (isCoord) R.string.piket_role_koordinator else R.string.piket_role_anggota
                            ),
                            tone = if (isCoord) StatusTone.Brand else StatusTone.Neutral,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnassignedSlotCard(
    slot: UnassignedScheduleSlotDto,
    canManageDuty: Boolean,
    onAssignClick: () -> Unit,
) {
    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(
                    text = stringResource(R.string.piket_period_range, slot.sessionStart, slot.sessionEnd),
                    tone = StatusTone.Danger,
                )
                Spacer(Modifier.width(Spacing.xs))
                slot.classroomName?.let { classroom ->
                    StatusPill(text = classroom, tone = StatusTone.Neutral)
                }
            }
            Text(
                text = slot.subjectName.orEmpty(),
                style = SistaTheme.typography.titleMedium,
            )
            slot.teacherName?.let { teacher ->
                Text(
                    text = stringResource(R.string.piket_original_teacher, teacher),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
            slot.leaveReason?.takeIf { it.isNotBlank() }?.let { reason ->
                Text(
                    text = reason,
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
            if (canManageDuty) {
                SistaButton(
                    text = stringResource(R.string.piket_assign_btn),
                    onClick = onAssignClick,
                    leadingIcon = Icons.Outlined.SwapHoriz,
                    fullWidth = true,
                )
            }
        }
    }
}

@Composable
private fun SubstitutionCard(
    sub: TeacherSubstitutionDto,
    canManageDuty: Boolean,
    isMutating: Boolean,
    onCancel: () -> Unit,
) {
    val modeLabel = when (sub.mode) {
        "inval_teacher" -> stringResource(R.string.piket_mode_inval)
        "independent_task" -> stringResource(R.string.piket_mode_task)
        "merged_class" -> stringResource(R.string.piket_mode_merged)
        else -> sub.mode
    }
    val (statusLabel, statusTone) = when (sub.status) {
        "completed" -> stringResource(R.string.piket_sub_status_completed) to StatusTone.Success
        "cancelled" -> stringResource(R.string.piket_sub_status_cancelled) to StatusTone.Neutral
        "pending" -> stringResource(R.string.piket_sub_status_pending) to StatusTone.Warning
        else -> stringResource(R.string.piket_sub_status_assigned) to StatusTone.Info
    }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                StatusPill(text = modeLabel, tone = StatusTone.Warning)
                StatusPill(text = statusLabel, tone = statusTone)
            }
            Text(
                text = listOfNotNull(sub.classroomName, sub.subjectName).joinToString(" · "),
                style = SistaTheme.typography.titleMedium,
            )
            sub.originalTeacherName?.let { orig ->
                Text(
                    text = stringResource(R.string.piket_original_teacher, orig),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
            sub.substituteTeacherName?.let { substitute ->
                Text(
                    text = stringResource(R.string.piket_substitute_label, substitute),
                    style = SistaTheme.typography.bodyMedium,
                    color = SistaTheme.colors.onSurface,
                )
            }
            sub.taskInstruction?.takeIf { it.isNotBlank() }?.let { task ->
                Text(
                    text = task,
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
            if (canManageDuty && sub.status != "completed" && sub.status != "cancelled") {
                SistaButton(
                    text = stringResource(R.string.piket_cancel_inval_btn),
                    onClick = onCancel,
                    variant = ButtonVariant.Outlined,
                    enabled = !isMutating,
                    fullWidth = true,
                )
            }
        }
    }
}

@Composable
private fun DailyDutyLogSection(
    board: DutyBoardDataDto,
    currentUserId: Long?,
    isMutating: Boolean,
    onSave: (summary: String, incidents: String, guestCount: Int?, emptyClassCount: Int?) -> Unit,
    onSubmit: (logKey: String) -> Unit,
    onReview: (logKey: String, reviewNotes: String?) -> Unit,
) {
    val log: DailyDutyLogDto? = board.dailyLog
    val canManage = board.permissions.canManageDuty
    val canReview = board.permissions.canReviewLog

    var summary by rememberSaveable(log?.id, log?.summaryNotes) { mutableStateOf(log?.summaryNotes.orEmpty()) }
    var incidents by rememberSaveable(log?.id, log?.incidentsNotes) { mutableStateOf(log?.incidentsNotes.orEmpty()) }
    var guestsText by rememberSaveable(log?.id, log?.guestCount) { mutableStateOf((log?.guestCount ?: 0).toString()) }
    var emptyClassText by rememberSaveable(log?.id, log?.emptyClassCount) {
        mutableStateOf((log?.emptyClassCount ?: board.summary.emptyClassCount).toString())
    }
    var reviewNotes by rememberSaveable(log?.id) { mutableStateOf("") }

    val (statusLabel, statusTone) = when (log?.status) {
        "draft" -> stringResource(R.string.piket_log_status_draft) to StatusTone.Neutral
        "submitted" -> stringResource(R.string.piket_log_status_submitted) to StatusTone.Warning
        "reviewed" -> stringResource(R.string.piket_log_status_reviewed) to StatusTone.Success
        else -> stringResource(R.string.piket_log_not_created) to StatusTone.Neutral
    }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.piket_tab_log),
                    style = SistaTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = statusLabel, tone = statusTone)
            }

            log?.coordinatorName?.let { author ->
                Text(
                    text = stringResource(R.string.piket_log_coordinator_meta, author),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
            log?.reviewedByName?.let { reviewer ->
                Text(
                    text = stringResource(R.string.piket_log_reviewer_meta, reviewer),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            val editable = canManage && (log == null || log.status != "reviewed")
            SistaTextField(
                value = summary,
                onValueChange = { summary = it },
                label = stringResource(R.string.piket_log_summary_label),
                enabled = editable,
                singleLine = false,
                minLines = 3,
            )
            SistaTextField(
                value = incidents,
                onValueChange = { incidents = it },
                label = stringResource(R.string.piket_log_incidents_label),
                enabled = editable,
                singleLine = false,
                minLines = 2,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                SistaTextField(
                    value = guestsText,
                    onValueChange = { guestsText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.piket_log_guests_label),
                    enabled = editable,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                SistaTextField(
                    value = emptyClassText,
                    onValueChange = { emptyClassText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.piket_log_empty_classes_label),
                    enabled = editable,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }

            if (editable) {
                SistaButton(
                    text = stringResource(R.string.piket_log_save_btn),
                    onClick = {
                        onSave(summary, incidents, guestsText.toIntOrNull(), emptyClassText.toIntOrNull())
                    },
                    loading = isMutating,
                    enabled = !isMutating,
                    fullWidth = true,
                )
            }

            if (canManage && log != null && log.status == "draft") {
                val logKey = log.uuid.ifBlank { log.id.toString() }
                SistaButton(
                    text = stringResource(R.string.piket_log_submit_btn),
                    onClick = { onSubmit(logKey) },
                    variant = ButtonVariant.Secondary,
                    enabled = !isMutating,
                    fullWidth = true,
                )
            }

            if (canReview && log != null && log.status == "submitted") {
                val isOwnLog = currentUserId != null && log.coordinatorId != null && log.coordinatorId == currentUserId
                if (isOwnLog) {
                    InlineBanner(
                        message = stringResource(R.string.piket_log_maker_checker_note),
                        tone = StatusTone.Warning,
                    )
                } else {
                    HorizontalDivider(color = SistaTheme.colors.outlineVariant)
                    SistaTextField(
                        value = reviewNotes,
                        onValueChange = { reviewNotes = it },
                        label = stringResource(R.string.piket_log_review_notes_label),
                        singleLine = false,
                        minLines = 2,
                    )
                    val logKey = log.uuid.ifBlank { log.id.toString() }
                    SistaButton(
                        text = stringResource(R.string.piket_log_review_btn),
                        onClick = { onReview(logKey, reviewNotes) },
                        leadingIcon = Icons.Outlined.AssignmentTurnedIn,
                        loading = isMutating,
                        enabled = !isMutating,
                        fullWidth = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyRecapSection(state: DutyBoardUiState) {
    val recap = state.monthlyRecap
    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            if (state.isLoadingRecap && recap == null) {
                SkeletonList(rows = 2)
            } else if (recap == null || recap.teachers.isEmpty()) {
                Text(
                    text = state.recapErrorMessage ?: stringResource(R.string.piket_recap_empty),
                    style = SistaTheme.typography.bodyMedium,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            } else {
                Text(
                    text = stringResource(R.string.piket_recap_header, recap.period),
                    style = SistaTheme.typography.titleMedium,
                )
                recap.teachers.forEachIndexed { idx, row ->
                    if (idx > 0) HorizontalDivider(color = SistaTheme.colors.outlineVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                        Text(text = row.teacherName, style = SistaTheme.typography.titleSmall)
                        Text(
                            text = stringResource(
                                R.string.piket_recap_sessions_jp,
                                row.completedSessions,
                                row.assignedSessions,
                                row.totalJp,
                            ),
                            style = SistaTheme.typography.bodySmall.tabular(),
                            color = SistaTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssignSubstitutionDialog(
    slot: UnassignedScheduleSlotDto,
    modeLabels: Map<SubstitutionModeOption, String>,
    isMutating: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (mode: String, substituteTeacherId: Long?, taskInstruction: String?, notes: String?) -> Unit,
) {
    var mode by rememberSaveable { mutableStateOf(SubstitutionModeOption.INVAL) }
    var teacherIdText by rememberSaveable { mutableStateOf("") }
    var taskInstruction by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.piket_assign_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = listOfNotNull(slot.classroomName, slot.subjectName).joinToString(" · "),
                    style = SistaTheme.typography.titleSmall,
                )
                FilterChipFlowRow(
                    options = SubstitutionModeOption.entries,
                    selected = mode,
                    onSelect = { mode = it },
                    label = { modeLabels[it].orEmpty() },
                )
                if (mode == SubstitutionModeOption.INVAL || mode == SubstitutionModeOption.MERGED) {
                    SistaTextField(
                        value = teacherIdText,
                        onValueChange = { teacherIdText = it.filter(Char::isDigit) },
                        label = stringResource(R.string.piket_sub_teacher_id_label),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                if (mode == SubstitutionModeOption.TASK) {
                    SistaTextField(
                        value = taskInstruction,
                        onValueChange = { taskInstruction = it },
                        label = stringResource(R.string.piket_task_instruction_label),
                        singleLine = false,
                        minLines = 2,
                    )
                }
                SistaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = stringResource(R.string.piket_notes_label),
                )
                if (!errorMessage.isNullOrBlank()) {
                    InlineBanner(message = errorMessage, tone = StatusTone.Danger)
                }
            }
        },
        confirmButton = {
            val canSubmit = !isMutating && when (mode) {
                SubstitutionModeOption.INVAL -> teacherIdText.toLongOrNull() != null
                SubstitutionModeOption.TASK -> taskInstruction.isNotBlank()
                SubstitutionModeOption.MERGED -> true
            }
            SistaButton(
                text = stringResource(R.string.piket_save_btn),
                onClick = {
                    onConfirm(
                        mode.apiValue,
                        teacherIdText.toLongOrNull(),
                        taskInstruction.takeIf { it.isNotBlank() },
                        notes.takeIf { it.isNotBlank() },
                    )
                },
                loading = isMutating,
                enabled = canSubmit,
            )
        },
        dismissButton = {
            SistaButton(
                text = stringResource(R.string.piket_cancel_btn),
                onClick = onDismiss,
                variant = ButtonVariant.Text,
            )
        },
    )
}

package com.sultanagung1.sista.ui.mentor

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
import androidx.compose.material.icons.outlined.Groups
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
import com.sultanagung1.sista.data.model.MentorAssignmentDto
import com.sultanagung1.sista.feature.academic.R

@Composable
fun MentorMenteesScreen(
    viewModel: MentorMenteesViewModel,
    onOpenMenteeSummary: (studentKey: String) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    MentorMenteesContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.loadBoard()
        },
        onOpenMenteeSummary = onOpenMenteeSummary,
        onAssignMentor = viewModel::assignMentor,
        onCarryOver = viewModel::carryOverAssignments,
        onEndAssignment = viewModel::endAssignment,
        onDismissBanner = viewModel::dismissBanner,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun MentorMenteesContent(
    state: MentorMenteesUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenMenteeSummary: (studentKey: String) -> Unit,
    onAssignMentor: (
        teacherId: Long,
        studentId: Long,
        schoolYearId: Long?,
        notes: String?,
        onSuccess: () -> Unit,
    ) -> Unit,
    onCarryOver: (fromSchoolYearId: Long, toSchoolYearId: Long, onSuccess: () -> Unit) -> Unit,
    onEndAssignment: (assignmentId: Long) -> Unit,
    onDismissBanner: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    var showAssignDialog by rememberSaveable { mutableStateOf(false) }
    var showCarryOverDialog by rememberSaveable { mutableStateOf(false) }

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.mentor_title),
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
                        .testTag("mentor_mentees_list"),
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
                            val msg = when (fb) {
                                MentorMenteesFeedback.AssignmentSaved -> stringResource(R.string.mentor_fb_assigned)
                                MentorMenteesFeedback.AssignmentEnded -> stringResource(R.string.mentor_fb_ended)
                                MentorMenteesFeedback.CarryOverCompleted -> {
                                    val res = state.carryOverResult
                                    if (res != null) {
                                        stringResource(R.string.mentor_fb_carry_over_detail, res.copiedCount, res.skippedCount)
                                    } else {
                                        stringResource(R.string.mentor_fb_carry_over)
                                    }
                                }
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

                    when {
                        state.isLoading && state.board == null -> {
                            item(key = "loading") { SkeletonList(rows = 4) }
                        }
                        state.board == null && state.errorMessage != null -> {
                            item(key = "error") {
                                ErrorState(
                                    title = stringResource(R.string.mentor_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRefresh,
                                )
                            }
                        }
                        state.board != null -> {
                            val canManage = state.board.permissions.canManageAssignments
                            if (canManage) {
                                item(key = "manager_actions") {
                                    SistaCard(modifier = Modifier.fillMaxWidth(), variant = CardVariant.Highlighted) {
                                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                            Text(
                                                text = stringResource(R.string.mentor_manage_heading),
                                                style = SistaTheme.typography.titleSmall,
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                            ) {
                                                SistaButton(
                                                    text = stringResource(R.string.mentor_assign_btn),
                                                    onClick = { showAssignDialog = true },
                                                    modifier = Modifier.weight(1f),
                                                )
                                                SistaButton(
                                                    text = stringResource(R.string.mentor_carry_over_btn),
                                                    onClick = { showCarryOverDialog = true },
                                                    variant = ButtonVariant.Secondary,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "mentees_header") {
                                SectionHeader(title = stringResource(R.string.mentor_section_mentees))
                            }

                            if (state.board.mentees.isEmpty()) {
                                item(key = "empty_mentees") {
                                    EmptyState(
                                        title = stringResource(R.string.mentor_empty_title),
                                        body = stringResource(R.string.mentor_empty_body),
                                        icon = Icons.Outlined.Groups,
                                    )
                                }
                            } else {
                                items(state.board.mentees, key = { "mentee_${it.id}" }) { item ->
                                    MenteeCard(
                                        assignment = item,
                                        onOpenSummary = {
                                            val key = item.studentUuid?.takeIf { it.isNotBlank() } ?: item.studentId.toString()
                                            onOpenMenteeSummary(key)
                                        },
                                    )
                                }
                            }

                            if (canManage && state.allAssignments.isNotEmpty()) {
                                item(key = "all_assignments_header") {
                                    SectionHeader(title = stringResource(R.string.mentor_section_all_assignments))
                                }
                                items(state.allAssignments, key = { "all_asg_${it.id}" }) { row ->
                                    MentorAssignmentAdminCard(
                                        assignment = row,
                                        isMutating = state.isMutating,
                                        onOpenSummary = {
                                            val key = row.studentUuid?.takeIf { it.isNotBlank() } ?: row.studentId.toString()
                                            onOpenMenteeSummary(key)
                                        },
                                        onEnd = { onEndAssignment(row.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAssignDialog) {
            AssignMentorDialog(
                isMutating = state.isMutating,
                errorMessage = state.actionErrorMessage,
                onDismiss = { showAssignDialog = false },
                onConfirm = { teacherId, studentId, schoolYearId, notes ->
                    onAssignMentor(teacherId, studentId, schoolYearId, notes) {
                        showAssignDialog = false
                    }
                },
            )
        }

        if (showCarryOverDialog) {
            CarryOverAssignmentsDialog(
                isMutating = state.isMutating,
                errorMessage = state.actionErrorMessage,
                onDismiss = { showCarryOverDialog = false },
                onConfirm = { fromId, toId ->
                    onCarryOver(fromId, toId) {
                        showCarryOverDialog = false
                    }
                },
            )
        }
    }
}

@Composable
private fun MenteeCard(
    assignment: MentorAssignmentDto,
    onOpenSummary: () -> Unit,
) {
    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = assignment.studentName ?: stringResource(R.string.busi_student_fallback, assignment.studentId),
                    style = SistaTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                assignment.classroomName?.takeIf { it.isNotBlank() }?.let { cls ->
                    StatusPill(text = cls, tone = StatusTone.Brand)
                }
            }

            assignment.teacherName?.takeIf { it.isNotBlank() }?.let { teacher ->
                Text(
                    text = stringResource(R.string.mentor_teacher_line, teacher),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            Text(
                text = stringResource(R.string.mentor_logs_count_line, assignment.logsCount ?: 0),
                style = SistaTheme.typography.labelSmall.tabular(),
                color = SistaTheme.colors.onSurfaceVariant,
            )

            assignment.notes?.takeIf { it.isNotBlank() }?.let { note ->
                Text(
                    text = note,
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            SistaButton(
                text = stringResource(R.string.mentor_open_summary_btn),
                onClick = onOpenSummary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MentorAssignmentAdminCard(
    assignment: MentorAssignmentDto,
    isMutating: Boolean,
    onOpenSummary: () -> Unit,
    onEnd: () -> Unit,
) {
    val isActive = assignment.status == "active"
    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = listOfNotNull(assignment.studentName, assignment.classroomName).joinToString(" · "),
                    style = SistaTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(
                    text = if (isActive) {
                        stringResource(R.string.mentor_status_active)
                    } else {
                        stringResource(R.string.mentor_status_ended)
                    },
                    tone = if (isActive) StatusTone.Success else StatusTone.Neutral,
                )
            }

            Text(
                text = stringResource(R.string.mentor_teacher_line, assignment.teacherName.orEmpty()),
                style = SistaTheme.typography.bodySmall,
                color = SistaTheme.colors.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                SistaButton(
                    text = stringResource(R.string.mentor_open_360_short_btn),
                    onClick = onOpenSummary,
                    variant = ButtonVariant.Secondary,
                    modifier = Modifier.weight(1f),
                )
                if (isActive) {
                    SistaButton(
                        text = stringResource(R.string.mentor_end_btn),
                        onClick = onEnd,
                        loading = isMutating,
                        enabled = !isMutating,
                        variant = ButtonVariant.Text,
                    )
                }
            }
        }
    }
}

@Composable
private fun AssignMentorDialog(
    isMutating: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (teacherId: Long, studentId: Long, schoolYearId: Long?, notes: String?) -> Unit,
) {
    var teacherIdText by rememberSaveable { mutableStateOf("") }
    var studentIdText by rememberSaveable { mutableStateOf("") }
    var schoolYearIdText by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mentor_assign_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SistaTextField(
                    value = teacherIdText,
                    onValueChange = { teacherIdText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.mentor_teacher_id_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                SistaTextField(
                    value = studentIdText,
                    onValueChange = { studentIdText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.syahadah_student_id_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                SistaTextField(
                    value = schoolYearIdText,
                    onValueChange = { schoolYearIdText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.mentor_school_year_id_optional_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                SistaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = stringResource(R.string.busi_notes_label),
                )
                if (!errorMessage.isNullOrBlank()) {
                    InlineBanner(message = errorMessage, tone = StatusTone.Danger)
                }
            }
        },
        confirmButton = {
            val tid = teacherIdText.toLongOrNull()
            val sid = studentIdText.toLongOrNull()
            SistaButton(
                text = stringResource(R.string.busi_save_btn),
                onClick = {
                    if (tid != null && sid != null) {
                        onConfirm(tid, sid, schoolYearIdText.toLongOrNull(), notes.takeIf { it.isNotBlank() })
                    }
                },
                loading = isMutating,
                enabled = !isMutating && tid != null && sid != null,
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
private fun CarryOverAssignmentsDialog(
    isMutating: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (fromSchoolYearId: Long, toSchoolYearId: Long) -> Unit,
) {
    var fromIdText by rememberSaveable { mutableStateOf("") }
    var toIdText by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mentor_carry_over_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = stringResource(R.string.mentor_carry_over_desc),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
                SistaTextField(
                    value = fromIdText,
                    onValueChange = { fromIdText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.mentor_from_year_id_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                SistaTextField(
                    value = toIdText,
                    onValueChange = { toIdText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.mentor_to_year_id_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                if (!errorMessage.isNullOrBlank()) {
                    InlineBanner(message = errorMessage, tone = StatusTone.Danger)
                }
            }
        },
        confirmButton = {
            val fromId = fromIdText.toLongOrNull()
            val toId = toIdText.toLongOrNull()
            SistaButton(
                text = stringResource(R.string.mentor_carry_over_confirm_btn),
                onClick = {
                    if (fromId != null && toId != null) {
                        onConfirm(fromId, toId)
                    }
                },
                loading = isMutating,
                enabled = !isMutating && fromId != null && toId != null && fromId != toId,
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

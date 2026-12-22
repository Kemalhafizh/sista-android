package com.sultanagung1.sista.ui.mentor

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.sultanagung1.sista.core.ui.component.CardVariant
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
import com.sultanagung1.sista.data.model.MenteeSummary360Dto
import com.sultanagung1.sista.data.model.MentorMentoringLogDto
import com.sultanagung1.sista.feature.academic.R
import java.util.Locale

private enum class MentoringDomainOption(
    val apiValue: String,
    @param:StringRes val labelRes: Int,
) {
    KARAKTER_7_KASIAT("karakter_7_kasiat", R.string.mentor_domain_karakter_7_kasiat),
    AKADEMIK("akademik", R.string.mentor_domain_akademik),
    IBADAH_BUSI("ibadah_busi", R.string.mentor_domain_ibadah_busi),
    KESEHATAN_MENTAL("kesehatan_mental", R.string.mentor_domain_kesehatan_mental),
    KARIER_PTN("karier_ptn", R.string.mentor_domain_karier_ptn),
}

private enum class HabitKasiatOption(
    val apiKey: String,
    @param:StringRes val labelRes: Int,
) {
    BANGUN_PAGI("bangun_pagi", R.string.habit_bangun_pagi),
    BERIBADAH("beribadah", R.string.habit_beribadah),
    BEROLAHRAGA("berolahraga", R.string.habit_berolahraga),
    MAKAN_SEHAT("makan_sehat", R.string.habit_makan_sehat),
    GEMAR_BELAJAR("gemar_belajar", R.string.habit_gemar_belajar),
    BERMASYARAKAT("bermasyarakat", R.string.habit_bermasyarakat),
    TIDUR_CEPAT("tidur_cepat", R.string.habit_tidur_cepat),
}

@Composable
fun MenteeSummaryScreen(
    viewModel: MenteeSummaryViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    MenteeSummaryContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.loadSummary()
        },
        onRecordLog = viewModel::recordMentoringLog,
        onDismissBanner = viewModel::dismissBanner,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun MenteeSummaryContent(
    state: MenteeSummaryUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onRecordLog: (
        domain: String,
        habitScores: Map<String, Int>,
        summaryText: String,
        followUpAction: String?,
        escalateToBk: Boolean,
        visibleToParent: Boolean,
        onSuccess: () -> Unit,
    ) -> Unit,
    onDismissBanner: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    var showLogDialog by rememberSaveable { mutableStateOf(false) }

    val domainLabels = MentoringDomainOption.entries.associateWith { stringResource(it.labelRes) }
    val habitLabels = HabitKasiatOption.entries.associateWith { stringResource(it.labelRes) }
    val scoreOptions = remember { listOf<Int?>(null, 1, 2, 3, 4) }
    val scoreLabelMap = mapOf(
        null to stringResource(R.string.habit_score_none),
        1 to "1",
        2 to "2",
        3 to "3",
        4 to "4",
    )

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.mentor_summary_title),
                    subtitle = state.summary?.student?.name?.takeIf { it.isNotBlank() },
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
                        .testTag("mentee_summary_list"),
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
                                MenteeSummaryFeedback.LogSaved -> stringResource(R.string.mentor_fb_log_saved)
                                MenteeSummaryFeedback.LogEscalatedToBk -> stringResource(R.string.mentor_fb_log_escalated_bk)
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
                        state.isLoading && state.summary == null -> {
                            item(key = "loading") { SkeletonList(rows = 5) }
                        }
                        state.summary == null && state.errorMessage != null -> {
                            item(key = "error") {
                                ErrorState(
                                    title = stringResource(R.string.mentor_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRefresh,
                                )
                            }
                        }
                        state.summary != null -> {
                            val summary = state.summary
                            item(key = "student_header") {
                                MenteeIdentityCard(
                                    summary = summary,
                                    onAddLogClick = { showLogDialog = true },
                                )
                            }

                            item(key = "snapshot_360") {
                                Mentee360OverviewCard(summary = summary)
                            }

                            item(key = "habits_card") {
                                MenteeSevenKasiatCard(
                                    averages = summary.habit7KasiatAverages,
                                    habitLabels = habitLabels,
                                )
                            }

                            item(key = "logs_header") {
                                SectionHeader(title = stringResource(R.string.mentor_section_recent_logs))
                            }

                            if (summary.recentLogs.isEmpty()) {
                                item(key = "empty_logs") {
                                    SistaCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = stringResource(R.string.mentor_recent_logs_empty),
                                            style = SistaTheme.typography.bodySmall,
                                            color = SistaTheme.colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            } else {
                                items(summary.recentLogs, key = { "mlog_${it.id}" }) { log ->
                                    MentoringLogDetailCard(log = log)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showLogDialog) {
            RecordMentoringLogDialog(
                domainLabels = domainLabels,
                habitLabels = habitLabels,
                scoreOptions = scoreOptions,
                scoreLabelMap = scoreLabelMap,
                isMutating = state.isMutating,
                errorMessage = state.actionErrorMessage,
                onDismiss = { showLogDialog = false },
                onConfirm = { domain, scores, summaryText, followUp, escalateBk, visibleParent ->
                    onRecordLog(domain, scores, summaryText, followUp, escalateBk, visibleParent) {
                        showLogDialog = false
                    }
                },
            )
        }
    }
}

@Composable
private fun MenteeIdentityCard(
    summary: MenteeSummary360Dto,
    onAddLogClick: () -> Unit,
) {
    SistaCard(modifier = Modifier.fillMaxWidth(), variant = CardVariant.Highlighted) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = summary.student.name.orEmpty(),
                style = SistaTheme.typography.titleMedium,
            )
            val meta = listOfNotNull(
                summary.student.classroomName,
                summary.student.nis?.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
            summary.assignment?.teacherName?.takeIf { it.isNotBlank() }?.let { teacher ->
                Text(
                    text = stringResource(R.string.mentor_teacher_line, teacher),
                    style = SistaTheme.typography.labelSmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
            if (summary.assignment != null) {
                SistaButton(
                    text = stringResource(R.string.mentor_add_log_btn),
                    onClick = onAddLogClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun Mentee360OverviewCard(summary: MenteeSummary360Dto) {
    val att = summary.attendanceLast30Days
    val disc = summary.discipline
    val busi = summary.busi
    val certStatusLabel = when (busi.certificationStatus) {
        "passed" -> stringResource(R.string.syahadah_status_passed)
        "remedial" -> stringResource(R.string.syahadah_status_remedial)
        "in_progress" -> stringResource(R.string.syahadah_status_in_progress)
        else -> stringResource(R.string.mentor_cert_not_assessed)
    }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                text = stringResource(R.string.mentor_attendance_30d_title),
                style = SistaTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(
                    R.string.mentor_attendance_30d_line,
                    att.hadir,
                    att.telat,
                    att.sakit,
                    att.izin,
                    att.alpha,
                ),
                style = SistaTheme.typography.bodySmall.tabular(),
                color = SistaTheme.colors.onSurfaceVariant,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                StatusPill(
                    text = stringResource(R.string.mentor_reward_points, disc.rewardPoints),
                    tone = StatusTone.Success,
                )
                StatusPill(
                    text = stringResource(R.string.mentor_penalty_points, disc.penaltyPoints),
                    tone = if (disc.penaltyPoints > 0) StatusTone.Danger else StatusTone.Neutral,
                )
            }

            Text(
                text = stringResource(R.string.mentor_busi_section_title),
                style = SistaTheme.typography.titleSmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                StatusPill(
                    text = stringResource(R.string.busi_metric_uzur_syari, busi.uzurSyariCount),
                    tone = StatusTone.Info,
                )
                StatusPill(
                    text = stringResource(R.string.busi_metric_absent, busi.tidakHadirCount),
                    tone = if (busi.tidakHadirCount > 0) StatusTone.Danger else StatusTone.Neutral,
                )
            }
            Text(
                text = stringResource(
                    R.string.mentor_tahfidz_syahadah_line,
                    busi.tahfidzLogsCount,
                    certStatusLabel,
                ),
                style = SistaTheme.typography.bodySmall,
                color = SistaTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MenteeSevenKasiatCard(
    averages: Map<String, Double?>,
    habitLabels: Map<HabitKasiatOption, String>,
) {
    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                text = stringResource(R.string.mentor_7_kasiat_title),
                style = SistaTheme.typography.titleSmall,
            )
            HabitKasiatOption.entries.forEach { option ->
                val avg = averages[option.apiKey]
                val progress = ((avg ?: 0.0) / 4.0).toFloat().coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = habitLabels[option].orEmpty(),
                            style = SistaTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (avg != null) String.format(Locale.US, "%.2f/4", avg) else "-",
                            style = SistaTheme.typography.labelMedium.tabular(),
                            color = SistaTheme.colors.primary,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun MentoringLogDetailCard(log: MentorMentoringLogDto) {
    val domainLabel = when (log.domain) {
        "akademik" -> stringResource(R.string.mentor_domain_akademik)
        "ibadah_busi" -> stringResource(R.string.mentor_domain_ibadah_busi)
        "karakter_7_kasiat" -> stringResource(R.string.mentor_domain_karakter_7_kasiat)
        "kesehatan_mental" -> stringResource(R.string.mentor_domain_kesehatan_mental)
        "karier_ptn" -> stringResource(R.string.mentor_domain_karier_ptn)
        else -> log.domain
    }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    text = log.sessionDate,
                    style = SistaTheme.typography.labelMedium.tabular(),
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = domainLabel, tone = StatusTone.Brand)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                if (log.escalatedToBk) {
                    StatusPill(
                        text = stringResource(R.string.mentor_badge_bk_confidential),
                        tone = StatusTone.Danger,
                    )
                }
                StatusPill(
                    text = if (log.visibleToParent) {
                        stringResource(R.string.mentor_badge_parent_visible)
                    } else {
                        stringResource(R.string.mentor_badge_internal_only)
                    },
                    tone = if (log.visibleToParent) StatusTone.Success else StatusTone.Warning,
                )
            }

            Text(text = log.summary, style = SistaTheme.typography.bodyMedium)

            log.followUpAction?.takeIf { it.isNotBlank() }?.let { action ->
                Text(
                    text = stringResource(R.string.mentor_followup_line, action),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            log.teacherName?.takeIf { it.isNotBlank() }?.let { teacher ->
                Text(
                    text = teacher,
                    style = SistaTheme.typography.labelSmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RecordMentoringLogDialog(
    domainLabels: Map<MentoringDomainOption, String>,
    habitLabels: Map<HabitKasiatOption, String>,
    scoreOptions: List<Int?>,
    scoreLabelMap: Map<Int?, String>,
    isMutating: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (
        domain: String,
        habitScores: Map<String, Int>,
        summaryText: String,
        followUpAction: String?,
        escalateToBk: Boolean,
        visibleToParent: Boolean,
    ) -> Unit,
) {
    var selectedDomain by rememberSaveable { mutableStateOf(MentoringDomainOption.KARAKTER_7_KASIAT) }
    var summaryText by rememberSaveable { mutableStateOf("") }
    var followUpText by rememberSaveable { mutableStateOf("") }
    var escalateToBk by rememberSaveable { mutableStateOf(false) }
    var visibleToParent by rememberSaveable { mutableStateOf(true) }
    val habitScoreMap = remember { mutableStateMapOf<String, Int?>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mentor_log_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.mentor_domain_label),
                    style = SistaTheme.typography.labelMedium,
                )
                FilterChipFlowRow(
                    options = MentoringDomainOption.entries,
                    selected = selectedDomain,
                    onSelect = { selectedDomain = it },
                    label = { domainLabels[it].orEmpty() },
                )

                Text(
                    text = stringResource(R.string.mentor_7_kasiat_input_label),
                    style = SistaTheme.typography.labelMedium,
                )
                HabitKasiatOption.entries.forEach { habit ->
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                        Text(
                            text = habitLabels[habit].orEmpty(),
                            style = SistaTheme.typography.bodySmall,
                            color = SistaTheme.colors.onSurfaceVariant,
                        )
                        FilterChipFlowRow(
                            options = scoreOptions,
                            selected = habitScoreMap[habit.apiKey],
                            onSelect = { score ->
                                if (score == null) {
                                    habitScoreMap.remove(habit.apiKey)
                                } else {
                                    habitScoreMap[habit.apiKey] = score
                                }
                            },
                            label = { scoreLabelMap[it].orEmpty() },
                        )
                    }
                }

                SistaTextField(
                    value = summaryText,
                    onValueChange = { summaryText = it },
                    label = stringResource(R.string.mentor_summary_input_label),
                    singleLine = false,
                    minLines = 3,
                )
                SistaTextField(
                    value = followUpText,
                    onValueChange = { followUpText = it },
                    label = stringResource(R.string.mentor_followup_input_label),
                    singleLine = false,
                    minLines = 2,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.mentor_escalate_bk_switch),
                        style = SistaTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = escalateToBk,
                        onCheckedChange = { checked ->
                            escalateToBk = checked
                            if (checked) {
                                visibleToParent = false
                            }
                        },
                    )
                }

                if (escalateToBk) {
                    InlineBanner(
                        message = stringResource(R.string.mentor_escalate_bk_notice),
                        tone = StatusTone.Warning,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.mentor_visible_parent_switch),
                        style = SistaTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = visibleToParent && !escalateToBk,
                        enabled = !escalateToBk,
                        onCheckedChange = { visibleToParent = it },
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    InlineBanner(message = errorMessage, tone = StatusTone.Danger)
                }
            }
        },
        confirmButton = {
            SistaButton(
                text = stringResource(R.string.busi_save_btn),
                onClick = {
                    val cleanScores = habitScoreMap.mapNotNull { (k, v) -> v?.let { k to it } }.toMap()
                    onConfirm(
                        selectedDomain.apiValue,
                        cleanScores,
                        summaryText,
                        followUpText.takeIf { it.isNotBlank() },
                        escalateToBk,
                        visibleToParent && !escalateToBk,
                    )
                },
                loading = isMutating,
                enabled = !isMutating && summaryText.isNotBlank(),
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

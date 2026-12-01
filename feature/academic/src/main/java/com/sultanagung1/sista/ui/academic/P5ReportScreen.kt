package com.sultanagung1.sista.ui.academic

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
import androidx.compose.material.icons.outlined.WorkspacePremium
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.sultanagung1.sista.core.designsystem.SulaonePullToRefreshBox
import com.sultanagung1.sista.core.ui.R as CoreUiR
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.FilterChipFlowRow
import com.sultanagung1.sista.core.ui.component.InlineBanner
import com.sultanagung1.sista.core.ui.component.SectionHeader
import com.sultanagung1.sista.core.ui.component.SistaCard
import com.sultanagung1.sista.core.ui.component.SistaTopBar
import com.sultanagung1.sista.core.ui.component.SkeletonList
import com.sultanagung1.sista.core.ui.component.StatusPill
import com.sultanagung1.sista.core.ui.theme.ShellTheme
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.data.model.P5DimensionAssessmentItem
import com.sultanagung1.sista.data.model.P5ProjectReportItem
import com.sultanagung1.sista.data.model.P5StudentReportData
import com.sultanagung1.sista.feature.academic.R

@Composable
fun P5ReportScreen(
    viewModel: P5ReportViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    P5ReportContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.refresh()
        },
        onRetry = viewModel::refresh,
        onSelectChild = viewModel::selectChild,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun P5ReportContent(
    state: P5ReportUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSelectChild: (String) -> Unit,
    onNavigateBack: () -> Unit,
) {
    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .testTag("p5_report_root"),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.p5_title),
                    subtitle = stringResource(R.string.p5_subtitle),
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
                val report = state.report
                when {
                    state.isLoading && report == null -> {
                        SkeletonList(
                            rows = 4,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(Spacing.screen),
                        )
                    }
                    state.errorMessage != null && report == null -> {
                        ErrorState(
                            title = stringResource(R.string.p5_error_title),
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
                            if (state.children.size > 1) {
                                item(key = "child_selector") {
                                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                        SectionHeader(title = stringResource(R.string.p5_select_child_label))
                                        val selectedChild = state.children.firstOrNull {
                                            it.uuid == state.selectedChildUuid
                                        } ?: state.children.first()
                                        FilterChipFlowRow(
                                            options = state.children,
                                            selected = selectedChild,
                                            onSelect = { child -> onSelectChild(child.uuid) },
                                            label = { it.name },
                                            contentPadding = PaddingValues(),
                                        )
                                    }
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

                            if (report != null) {
                                item(key = "student_header") {
                                    P5StudentHeaderCard(report = report)
                                }

                                item(key = "legend") {
                                    P5PredicatesLegendCard(legend = report.predicatesLegend)
                                }

                                if (report.projects.isEmpty()) {
                                    item(key = "empty_projects") {
                                        EmptyState(
                                            title = stringResource(R.string.p5_empty_title),
                                            body = stringResource(R.string.p5_empty_body),
                                            icon = Icons.Outlined.WorkspacePremium,
                                        )
                                    }
                                } else {
                                    item(key = "projects_header") {
                                        SectionHeader(title = stringResource(R.string.p5_projects_section))
                                    }
                                    items(report.projects, key = { it.uuid.ifBlank { it.title } }) { project ->
                                        P5ProjectCard(project = project)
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

@Composable
private fun P5StudentHeaderCard(report: P5StudentReportData) {
    val studentName = report.student.name?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.rapor_student_fallback)
    val studentId = report.student.nis?.takeIf { it.isNotBlank() }
        ?: report.student.nisn?.takeIf { it.isNotBlank() }
        ?: "-"
    val classroom = report.student.classroom?.takeIf { it.isNotBlank() } ?: "-"
    val phase = report.phase?.takeIf { it.isNotBlank() } ?: "-"
    val yearName = report.schoolYear?.name?.takeIf { it.isNotBlank() } ?: "-"

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = studentName,
                    style = SistaTheme.typography.titleMedium,
                    color = SistaTheme.colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(
                    text = stringResource(R.string.p5_phase_year_badge, phase, yearName),
                    tone = StatusTone.Brand,
                )
            }
            Text(
                text = stringResource(R.string.p5_student_identity_meta, studentId, classroom),
                style = SistaTheme.typography.bodySmall,
                color = SistaTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun P5PredicatesLegendCard(legend: Map<String, String>) {
    val items = listOf(
        "MB" to (legend["MB"]?.let { "MB - $it" } ?: stringResource(R.string.p5_pred_mb_label)),
        "SB" to (legend["SB"]?.let { "SB - $it" } ?: stringResource(R.string.p5_pred_sb_label)),
        "BSH" to (legend["BSH"]?.let { "BSH - $it" } ?: stringResource(R.string.p5_pred_bsh_label)),
        "SAB" to (legend["SAB"]?.let { "SAB - $it" } ?: stringResource(R.string.p5_pred_sab_label)),
    )
    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = stringResource(R.string.p5_legend_title),
                style = SistaTheme.typography.titleSmall,
                color = SistaTheme.colors.onSurface,
            )
            items.forEach { (code, text) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(text = code, tone = predicateTone(code))
                    Text(
                        text = text,
                        style = SistaTheme.typography.bodySmall,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun P5ProjectCard(project: P5ProjectReportItem) {
    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    project.themeLabel?.takeIf { it.isNotBlank() }?.let { theme ->
                        StatusPill(text = theme, tone = StatusTone.Info)
                    }
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = project.title,
                        style = SistaTheme.typography.titleMedium,
                        color = SistaTheme.colors.onSurface,
                    )
                    project.coordinatorName?.takeIf { it.isNotBlank() }?.let { coordinator ->
                        Text(
                            text = stringResource(R.string.p5_coordinator_format, coordinator),
                            style = SistaTheme.typography.bodySmall,
                            color = SistaTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }

            project.description?.takeIf { it.isNotBlank() }?.let { desc ->
                Text(
                    text = desc,
                    style = SistaTheme.typography.bodyMedium,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            project.dimensions.forEachIndexed { index, dim ->
                if (index > 0 || project.dimensions.isNotEmpty()) {
                    HorizontalDivider(color = SistaTheme.colors.outlineVariant)
                }
                P5DimensionRow(dimension = dim)
            }

            project.processNotes?.takeIf { it.isNotBlank() }?.let { note ->
                HorizontalDivider(color = SistaTheme.colors.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    Text(
                        text = stringResource(R.string.p5_process_notes_label),
                        style = SistaTheme.typography.labelLarge,
                        color = SistaTheme.colors.onSurface,
                    )
                    Text(
                        text = note,
                        style = SistaTheme.typography.bodyMedium,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun P5DimensionRow(dimension: P5DimensionAssessmentItem) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dimension.dimensionName,
                    style = SistaTheme.typography.titleSmall,
                    color = SistaTheme.colors.onSurface,
                )
                val elementLine = listOfNotNull(
                    dimension.element?.takeIf { it.isNotBlank() },
                    dimension.subElement?.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                if (elementLine.isNotEmpty()) {
                    Text(
                        text = elementLine,
                        style = SistaTheme.typography.labelMedium,
                        color = SistaTheme.colors.primary,
                    )
                }
            }
            if (dimension.isAssessed) {
                val code = dimension.predicate.orEmpty()
                val pillLabel = dimension.predicateLabel?.takeIf { it.isNotBlank() }
                    ?.let { "$code · $it" }
                    ?: code
                StatusPill(text = pillLabel, tone = predicateTone(code))
            } else {
                StatusPill(
                    text = stringResource(R.string.p5_unassessed_badge),
                    tone = StatusTone.Neutral,
                )
            }
        }
        dimension.targetAchievement?.takeIf { it.isNotBlank() }?.let { target ->
            Text(
                text = target,
                style = SistaTheme.typography.bodySmall,
                color = SistaTheme.colors.onSurfaceVariant,
            )
        }
    }
}

private fun predicateTone(predicate: String?): StatusTone = when (predicate?.uppercase()) {
    "SAB" -> StatusTone.Success
    "BSH" -> StatusTone.Brand
    "SB" -> StatusTone.Info
    "MB" -> StatusTone.Warning
    else -> StatusTone.Neutral
}

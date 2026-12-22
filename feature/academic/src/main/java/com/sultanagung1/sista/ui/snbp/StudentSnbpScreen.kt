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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VerifiedUser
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
import com.sultanagung1.sista.core.ui.component.CardVariant
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.InlineBanner
import com.sultanagung1.sista.core.ui.component.SectionHeader
import com.sultanagung1.sista.core.ui.component.SistaButton
import com.sultanagung1.sista.core.ui.component.SistaCard
import com.sultanagung1.sista.core.ui.component.SistaTopBar
import com.sultanagung1.sista.core.ui.component.SkeletonList
import com.sultanagung1.sista.core.ui.component.StatusPill
import com.sultanagung1.sista.core.ui.theme.ShellTheme
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.core.ui.theme.tabular
import com.sultanagung1.sista.feature.academic.R
import java.util.Locale

@Composable
fun StudentSnbpScreen(
    viewModel: StudentSnbpViewModel,
    onOpenUniversityPlan: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    StudentSnbpContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.load()
        },
        onOpenUniversityPlan = onOpenUniversityPlan,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun StudentSnbpContent(
    state: StudentSnbpUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenUniversityPlan: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val dash = stringResource(R.string.snbp_value_dash)

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.snbp_student_title),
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
                        .testTag("student_snbp_list"),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.sm,
                        bottom = Spacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    val payload = state.payload
                    when {
                        state.isLoading && payload == null -> {
                            item(key = "loading") { SkeletonList(rows = 3) }
                        }
                        payload == null && state.errorMessage != null -> {
                            item(key = "error") {
                                ErrorState(
                                    title = stringResource(R.string.snbp_student_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRefresh,
                                )
                            }
                        }
                        payload != null -> {
                            val ranking = payload.ranking
                            if (!payload.published || ranking == null) {
                                item(key = "unpublished_state") {
                                    EmptyState(
                                        title = stringResource(R.string.snbp_unpublished_title),
                                        body = stringResource(R.string.snbp_unpublished_body),
                                        icon = Icons.Outlined.VerifiedUser,
                                    )
                                }
                            } else {
                                item(key = "private_status_card") {
                                    val (statusText, statusTone) = rankingStatusPresentation(ranking.eligibilityStatus)
                                    val overallVal = ranking.overallAverage
                                    val supportingVal = ranking.supportingAverage
                                    val overallText = if (overallVal != null) {
                                        String.format(Locale.US, "%.2f", overallVal)
                                    } else {
                                        dash
                                    }
                                    val supportingText = if (supportingVal != null) {
                                        String.format(Locale.US, "%.2f", supportingVal)
                                    } else {
                                        dash
                                    }
                                    val batch = payload.batch
                                    val schoolYearName = batch?.schoolYearName?.takeIf { it.isNotBlank() }

                                    SistaCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        variant = CardVariant.Highlighted,
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.snbp_private_status_heading),
                                                    style = SistaTheme.typography.titleSmall,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                StatusPill(text = statusText, tone = statusTone)
                                            }
                                            if (schoolYearName != null) {
                                                Text(
                                                    text = stringResource(R.string.snbp_school_year_line, schoolYearName),
                                                    style = SistaTheme.typography.bodySmall,
                                                    color = SistaTheme.colors.onSurfaceVariant,
                                                )
                                            }
                                            Text(
                                                text = stringResource(
                                                    R.string.snbp_personal_rank_line,
                                                    ranking.rankPosition,
                                                    ranking.semestersCount,
                                                ),
                                                style = SistaTheme.typography.bodyMedium.tabular(),
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.snbp_scores_line,
                                                    overallText,
                                                    supportingText,
                                                    ranking.verifiedAchievementCount,
                                                ),
                                                style = SistaTheme.typography.bodySmall.tabular(),
                                                color = SistaTheme.colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                if (!ranking.isCompleteSemesters) {
                                    item(key = "student_incomplete_notice") {
                                        InlineBanner(
                                            message = stringResource(
                                                R.string.snbp_student_incomplete_semesters,
                                                ranking.semestersCount,
                                            ),
                                            tone = StatusTone.Warning,
                                        )
                                    }
                                }

                                if (ranking.semesterAverages.isNotEmpty()) {
                                    item(key = "semesters_header") {
                                        SectionHeader(title = stringResource(R.string.snbp_semesters_breakdown_section))
                                    }
                                    items(
                                        ranking.semesterAverages,
                                        key = { "sem_${it.academicYearId}_${it.label}" },
                                    ) { sem ->
                                        SistaCard(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = sem.label,
                                                    style = SistaTheme.typography.bodyMedium,
                                                )
                                                Text(
                                                    text = String.format(Locale.US, "%.2f", sem.average),
                                                    style = SistaTheme.typography.titleSmall.tabular(),
                                                    color = SistaTheme.colors.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "plan_summary_section") {
                                SectionHeader(title = stringResource(R.string.snbp_student_plan_section))
                            }

                            item(key = "plan_summary_card") {
                                val plan = payload.universityPlan
                                SistaCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                        if (plan == null) {
                                            Text(
                                                text = stringResource(R.string.snbp_student_plan_empty),
                                                style = SistaTheme.typography.bodySmall,
                                                color = SistaTheme.colors.onSurfaceVariant,
                                            )
                                        } else {
                                            val (admText, admTone) = admissionStatusPresentation(plan.admissionStatus)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                            ) {
                                                Text(
                                                    text = pathwayLabelText(plan.pathway),
                                                    style = SistaTheme.typography.titleSmall,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                StatusPill(text = admText, tone = admTone)
                                            }
                                            Text(
                                                text = stringResource(
                                                    R.string.snbp_plan_choice_1_line,
                                                    plan.firstChoiceUniversity,
                                                    plan.firstChoiceMajor,
                                                ),
                                                style = SistaTheme.typography.bodySmall,
                                            )
                                            val notes = plan.counselorNotes?.takeIf { it.isNotBlank() }
                                            if (notes != null) {
                                                Text(
                                                    text = stringResource(R.string.snbp_counselor_notes_line, notes),
                                                    style = SistaTheme.typography.bodySmall,
                                                    color = SistaTheme.colors.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        SistaButton(
                                            text = stringResource(R.string.snbp_open_plan_form_btn),
                                            onClick = onOpenUniversityPlan,
                                            modifier = Modifier.fillMaxWidth(),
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

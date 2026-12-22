package com.sultanagung1.sista.ui.parent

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
import androidx.compose.material.icons.outlined.School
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
import com.sultanagung1.sista.core.ui.component.FilterChipFlowRow
import com.sultanagung1.sista.core.ui.component.InlineBanner
import com.sultanagung1.sista.core.ui.component.SistaCard
import com.sultanagung1.sista.core.ui.component.SistaTopBar
import com.sultanagung1.sista.core.ui.component.SkeletonList
import com.sultanagung1.sista.core.ui.component.StatusPill
import com.sultanagung1.sista.core.ui.theme.ShellTheme
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.core.ui.theme.tabular
import com.sultanagung1.sista.data.model.ParentChildSnbpItemDto
import com.sultanagung1.sista.feature.parent.R
import java.util.Locale

@Composable
fun ParentSnbpScreen(
    viewModel: ParentSnbpViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    ParentSnbpContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.loadAll()
        },
        onSelectChild = viewModel::selectChild,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun ParentSnbpContent(
    state: ParentSnbpUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onSelectChild: (String?) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val allLabel = stringResource(R.string.psnbp_all_children)
    val childOptions = remember(state.children) {
        listOf<String?>(null) + state.children.map { it.uuid }
    }
    val childLabelMap = remember(state.children, allLabel) {
        buildMap<String?, String> {
            put(null, allLabel)
            state.children.forEach { put(it.uuid, it.name) }
        }
    }

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.psnbp_title),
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
                        .testTag("parent_snbp_list"),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.sm,
                        bottom = Spacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    if (state.children.isNotEmpty()) {
                        item(key = "child_switcher") {
                            FilterChipFlowRow(
                                options = childOptions,
                                selected = state.selectedChildUuid,
                                onSelect = onSelectChild,
                                label = { childLabelMap[it].orEmpty() },
                            )
                        }
                    }

                    when {
                        state.isLoading && state.items.isEmpty() -> {
                            item(key = "loading") { SkeletonList(rows = 3) }
                        }
                        state.items.isEmpty() && state.errorMessage != null -> {
                            item(key = "error") {
                                ErrorState(
                                    title = stringResource(R.string.psnbp_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRefresh,
                                )
                            }
                        }
                        state.items.isEmpty() -> {
                            item(key = "empty") {
                                EmptyState(
                                    title = stringResource(R.string.psnbp_empty_title),
                                    body = stringResource(R.string.psnbp_empty_body),
                                    icon = Icons.Outlined.School,
                                )
                            }
                        }
                        else -> {
                            items(
                                state.items,
                                key = { "child_${it.studentUuid ?: it.studentId}" },
                            ) { item ->
                                ParentChildSnbpCard(item = item)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentChildSnbpCard(item: ParentChildSnbpItemDto) {
    val dash = stringResource(R.string.psnbp_value_dash)
    val childName = item.studentName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.psnbp_child_fallback)
    val classroomName = item.classroomName?.takeIf { it.isNotBlank() }
    val ranking = item.ranking
    val plan = item.universityPlan

    SistaCard(
        modifier = Modifier.fillMaxWidth(),
        variant = CardVariant.Filled,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = childName,
                    style = SistaTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (classroomName != null) {
                    StatusPill(text = classroomName, tone = StatusTone.Brand)
                }
            }

            if (item.published && ranking != null) {
                val (statusText, statusTone) = when (ranking.eligibilityStatus) {
                    "eligible" -> stringResource(R.string.psnbp_status_eligible) to StatusTone.Success
                    "reserve" -> stringResource(R.string.psnbp_status_reserve) to StatusTone.Info
                    "opted_out" -> stringResource(R.string.psnbp_status_opted_out) to StatusTone.Warning
                    else -> stringResource(R.string.psnbp_status_not_eligible) to StatusTone.Neutral
                }
                val avg = ranking.overallAverage
                val avgText = if (avg != null) String.format(Locale.US, "%.2f", avg) else dash

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.psnbp_eligibility_label),
                        style = SistaTheme.typography.labelMedium,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                    StatusPill(text = statusText, tone = statusTone)
                }

                Text(
                    text = stringResource(
                        R.string.psnbp_rank_summary_line,
                        ranking.rankPosition,
                        avgText,
                        ranking.semestersCount,
                    ),
                    style = SistaTheme.typography.bodySmall.tabular(),
                )
            } else {
                InlineBanner(
                    message = stringResource(R.string.psnbp_unpublished_notice),
                    tone = StatusTone.Info,
                )
            }

            if (plan != null) {
                val pathwayText = when (plan.pathway) {
                    "snbp" -> stringResource(R.string.psnbp_pathway_snbp)
                    "snbt" -> stringResource(R.string.psnbp_pathway_snbt)
                    "mandiri" -> stringResource(R.string.psnbp_pathway_mandiri)
                    "ybwsa_unissula" -> stringResource(R.string.psnbp_pathway_ybwsa_unissula)
                    "kedinasan" -> stringResource(R.string.psnbp_pathway_kedinasan)
                    "kerja_wirausaha" -> stringResource(R.string.psnbp_pathway_kerja_wirausaha)
                    else -> plan.pathway
                }
                val (admText, admTone) = when (plan.admissionStatus) {
                    "accepted" -> stringResource(R.string.psnbp_admission_accepted) to StatusTone.Success
                    "registered" -> stringResource(R.string.psnbp_admission_registered) to StatusTone.Info
                    "not_accepted" -> stringResource(R.string.psnbp_admission_not_accepted) to StatusTone.Danger
                    else -> stringResource(R.string.psnbp_admission_planning) to StatusTone.Neutral
                }
                val acceptedUni = plan.acceptedUniversity?.takeIf { it.isNotBlank() }
                val acceptedMajor = plan.acceptedMajor?.takeIf { it.isNotBlank() }
                val tryout = plan.latestTryoutScore
                val counselorNotes = plan.counselorNotes?.takeIf { it.isNotBlank() }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Text(
                        text = pathwayText,
                        style = SistaTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    StatusPill(text = admText, tone = admTone)
                }

                Text(
                    text = stringResource(
                        R.string.psnbp_choice_1_line,
                        plan.firstChoiceUniversity,
                        plan.firstChoiceMajor,
                    ),
                    style = SistaTheme.typography.bodySmall,
                )

                if (tryout != null) {
                    Text(
                        text = stringResource(
                            R.string.psnbp_tryout_line,
                            String.format(Locale.US, "%.2f", tryout),
                        ),
                        style = SistaTheme.typography.labelSmall.tabular(),
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }

                if (acceptedUni != null) {
                    Text(
                        text = stringResource(
                            R.string.psnbp_accepted_line,
                            acceptedUni,
                            acceptedMajor ?: dash,
                        ),
                        style = SistaTheme.typography.bodySmall,
                        color = SistaTheme.colors.primary,
                    )
                }

                if (counselorNotes != null) {
                    Text(
                        text = stringResource(R.string.psnbp_counselor_notes_line, counselorNotes),
                        style = SistaTheme.typography.bodySmall,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.psnbp_plan_empty),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

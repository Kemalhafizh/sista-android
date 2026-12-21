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
import androidx.compose.material.icons.outlined.Badge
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
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.FilterChipFlowRow
import com.sultanagung1.sista.core.ui.component.SistaCard
import com.sultanagung1.sista.core.ui.component.SistaTopBar
import com.sultanagung1.sista.core.ui.component.SkeletonList
import com.sultanagung1.sista.core.ui.component.StatusPill
import com.sultanagung1.sista.core.ui.theme.ShellTheme
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.core.ui.theme.tabular
import com.sultanagung1.sista.data.model.StudentGatePassDto
import com.sultanagung1.sista.feature.parent.R

@Composable
fun ParentGatePassScreen(
    viewModel: ParentGatePassViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    ParentGatePassContent(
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
fun ParentGatePassContent(
    state: ParentGatePassUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onSelectChild: (String?) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val allLabel = stringResource(R.string.pgp_all_children)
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
                    title = stringResource(R.string.pgp_title),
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
                        .testTag("parent_gate_pass_list"),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.sm,
                        bottom = Spacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    if (state.children.isNotEmpty()) {
                        item(key = "child_filter") {
                            FilterChipFlowRow(
                                options = childOptions,
                                selected = state.selectedChildUuid,
                                onSelect = onSelectChild,
                                label = { childLabelMap[it].orEmpty() },
                            )
                        }
                    }

                    when {
                        state.isLoading && state.passes.isEmpty() -> {
                            item(key = "loading") { SkeletonList(rows = 3) }
                        }
                        state.passes.isEmpty() && state.errorMessage != null -> {
                            item(key = "error") {
                                ErrorState(
                                    title = stringResource(R.string.pgp_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRefresh,
                                )
                            }
                        }
                        state.passes.isEmpty() -> {
                            item(key = "empty") {
                                EmptyState(
                                    title = stringResource(R.string.pgp_empty_title),
                                    body = stringResource(R.string.pgp_empty_body),
                                    icon = Icons.Outlined.Badge,
                                )
                            }
                        }
                        else -> {
                            items(state.passes, key = { "pgp_${it.id}" }) { pass ->
                                ParentGatePassCard(pass = pass)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentGatePassCard(pass: StudentGatePassDto) {
    val (statusLabel, statusTone) = when (pass.status) {
        "approved" -> stringResource(R.string.pgp_status_approved) to StatusTone.Brand
        "checked_out" -> stringResource(R.string.pgp_status_checked_out) to StatusTone.Warning
        "returned" -> stringResource(R.string.pgp_status_returned) to StatusTone.Success
        "closed" -> stringResource(R.string.pgp_status_closed) to StatusTone.Neutral
        "rejected" -> stringResource(R.string.pgp_status_rejected) to StatusTone.Danger
        else -> stringResource(R.string.pgp_status_requested) to StatusTone.Info
    }
    val typeLabel = pass.passTypeLabel?.takeIf { it.isNotBlank() } ?: when (pass.passType) {
        "dispensasi_lomba" -> stringResource(R.string.pgp_type_dispensasi_lomba)
        "pulang_sakit_uks" -> stringResource(R.string.pgp_type_pulang_sakit_uks)
        "keterlambatan_masuk" -> stringResource(R.string.pgp_type_tardy)
        else -> stringResource(R.string.pgp_type_izin_keluar)
    }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                StatusPill(text = statusLabel, tone = statusTone)
                StatusPill(text = typeLabel, tone = StatusTone.Neutral)
                pass.lateMinutes?.takeIf { it > 0 }?.let { mins ->
                    StatusPill(
                        text = stringResource(R.string.pgp_late_minutes, mins),
                        tone = StatusTone.Warning,
                    )
                }
            }
            Text(
                text = listOfNotNull(pass.studentName, pass.classroomName).joinToString(" · "),
                style = SistaTheme.typography.titleMedium,
            )
            Text(
                text = pass.passDate,
                style = SistaTheme.typography.labelMedium.tabular(),
                color = SistaTheme.colors.onSurfaceVariant,
            )
            if (pass.reason.isNotBlank()) {
                Text(
                    text = pass.reason,
                    style = SistaTheme.typography.bodyMedium,
                    color = SistaTheme.colors.onSurface,
                )
            }
            pass.actualOutAt?.takeIf { it.isNotBlank() }?.let { outAt ->
                Text(
                    text = stringResource(R.string.pgp_time_out, outAt),
                    style = SistaTheme.typography.bodySmall.tabular(),
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
            pass.actualReturnAt?.takeIf { it.isNotBlank() }?.let { retAt ->
                Text(
                    text = stringResource(R.string.pgp_time_return, retAt),
                    style = SistaTheme.typography.bodySmall.tabular(),
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
            pass.approvedByName?.takeIf { it.isNotBlank() }?.let { approver ->
                Text(
                    text = stringResource(R.string.pgp_approved_by, approver),
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
            if (pass.disciplineLogId != null) {
                StatusPill(
                    text = stringResource(R.string.pgp_bk_point_badge),
                    tone = StatusTone.Danger,
                )
            }
        }
    }
}

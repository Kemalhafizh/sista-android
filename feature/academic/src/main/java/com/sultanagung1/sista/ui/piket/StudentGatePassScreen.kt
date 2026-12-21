package com.sultanagung1.sista.ui.piket

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.designsystem.SulaonePullToRefreshBox
import com.sultanagung1.sista.core.designsystem.SulaoneQrCode
import com.sultanagung1.sista.core.ui.component.CardVariant
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.SectionHeader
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
import com.sultanagung1.sista.feature.academic.R

@Composable
fun StudentGatePassScreen(
    viewModel: StudentGatePassViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    StudentGatePassContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.loadPasses()
        },
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun StudentGatePassContent(
    state: StudentGatePassUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.gp_student_title),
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
                        .testTag("student_gate_pass_list"),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.sm,
                        bottom = Spacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    when {
                        state.isLoading && state.passes.isEmpty() -> {
                            item(key = "loading") { SkeletonList(rows = 3) }
                        }
                        state.passes.isEmpty() && state.errorMessage != null -> {
                            item(key = "error") {
                                ErrorState(
                                    title = stringResource(R.string.gp_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRefresh,
                                )
                            }
                        }
                        state.passes.isEmpty() -> {
                            item(key = "empty") {
                                EmptyState(
                                    title = stringResource(R.string.gp_empty_title),
                                    body = stringResource(R.string.gp_empty_body),
                                    icon = Icons.Outlined.Badge,
                                )
                            }
                        }
                        else -> {
                            if (state.activeAndRegularPasses.isNotEmpty()) {
                                item(key = "passes_header") {
                                    SectionHeader(title = stringResource(R.string.gp_section_student_passes))
                                }
                                items(state.activeAndRegularPasses, key = { "sgp_${it.id}" }) { pass ->
                                    StudentPassCard(pass = pass)
                                }
                            }
                            if (state.morningTardies.isNotEmpty()) {
                                item(key = "tardies_header") {
                                    SectionHeader(title = stringResource(R.string.gp_section_student_tardies))
                                }
                                items(state.morningTardies, key = { "stardy_${it.id}" }) { tardy ->
                                    SistaCard(modifier = Modifier.fillMaxWidth()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = tardy.passDate,
                                                    style = SistaTheme.typography.titleSmall.tabular(),
                                                    modifier = Modifier.weight(1f),
                                                )
                                                tardy.lateMinutes?.let { mins ->
                                                    StatusPill(
                                                        text = stringResource(R.string.gp_tardy_minutes_chip, mins),
                                                        tone = StatusTone.Warning,
                                                    )
                                                }
                                            }
                                            if (tardy.reason.isNotBlank()) {
                                                Text(
                                                    text = tardy.reason,
                                                    style = SistaTheme.typography.bodySmall,
                                                    color = SistaTheme.colors.onSurfaceVariant,
                                                )
                                            }
                                            if (tardy.disciplineLogId != null) {
                                                StatusPill(
                                                    text = stringResource(R.string.gp_bk_point_badge),
                                                    tone = StatusTone.Danger,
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

@Composable
private fun StudentPassCard(pass: StudentGatePassDto) {
    val (statusLabel, statusTone) = gatePassStatusUi(pass.status)
    val typeLabel = pass.passTypeLabel?.takeIf { it.isNotBlank() } ?: gatePassTypeLabel(pass.passType)
    val showScannableQr = (pass.status == "approved" || pass.status == "checked_out") && pass.qrToken.isNotBlank()

    SistaCard(
        modifier = Modifier.fillMaxWidth(),
        variant = if (showScannableQr) CardVariant.Highlighted else CardVariant.Filled,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                StatusPill(text = statusLabel, tone = statusTone)
                StatusPill(text = typeLabel, tone = StatusTone.Neutral)
            }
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
            if (showScannableQr) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    SulaoneQrCode(
                        payload = pass.verifyUrl?.takeIf { it.isNotBlank() } ?: pass.qrToken,
                        modifier = Modifier.widthIn(max = 200.dp).fillMaxWidth(),
                        contentDescription = stringResource(R.string.gp_qr_cd),
                    )
                    Text(
                        text = pass.qrToken,
                        style = SistaTheme.typography.labelLarge.tabular(),
                        color = SistaTheme.colors.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.gp_student_qr_hint),
                        style = SistaTheme.typography.bodySmall,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

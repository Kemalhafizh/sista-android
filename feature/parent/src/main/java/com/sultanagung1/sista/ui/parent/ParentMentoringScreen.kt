package com.sultanagung1.sista.ui.parent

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
import androidx.compose.material.icons.outlined.FamilyRestroom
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
import com.sultanagung1.sista.core.ui.component.FilterChipFlowRow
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
import com.sultanagung1.sista.data.model.IslamicCertificationDto
import com.sultanagung1.sista.data.model.MentorMentoringLogDto
import com.sultanagung1.sista.feature.parent.R
import java.util.Locale

@Composable
fun ParentMentoringScreen(
    viewModel: ParentMentoringViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    ParentMentoringContent(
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
fun ParentMentoringContent(
    state: ParentMentoringUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onSelectChild: (String?) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val allLabel = stringResource(R.string.pmentor_all_children)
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
                    title = stringResource(R.string.pmentor_title),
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
                        .testTag("parent_mentoring_list"),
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

                    state.certification?.let { cert ->
                        item(key = "syahadah_header") {
                            SectionHeader(title = stringResource(R.string.pmentor_syahadah_section))
                        }
                        item(key = "syahadah_card") {
                            ParentChildSyahadahCard(cert = cert, qrPayload = state.qrPayload)
                        }
                    }

                    state.activeAssignment?.let { assignment ->
                        item(key = "mentor_card") {
                            SistaCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                                    Text(
                                        text = stringResource(R.string.pmentor_mentor_label),
                                        style = SistaTheme.typography.labelMedium,
                                        color = SistaTheme.colors.onSurfaceVariant,
                                    )
                                    Text(
                                        text = assignment.teacherName.orEmpty(),
                                        style = SistaTheme.typography.titleSmall,
                                    )
                                }
                            }
                        }
                    }

                    item(key = "logs_header") {
                        SectionHeader(title = stringResource(R.string.pmentor_logs_section))
                    }

                    when {
                        state.isLoading && state.logs.isEmpty() -> {
                            item(key = "loading") { SkeletonList(rows = 3) }
                        }
                        state.logs.isEmpty() && state.errorMessage != null -> {
                            item(key = "error") {
                                ErrorState(
                                    title = stringResource(R.string.pmentor_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRefresh,
                                )
                            }
                        }
                        state.logs.isEmpty() -> {
                            item(key = "empty") {
                                EmptyState(
                                    title = stringResource(R.string.pmentor_empty_title),
                                    body = stringResource(R.string.pmentor_empty_body),
                                    icon = Icons.Outlined.FamilyRestroom,
                                )
                            }
                        }
                        else -> {
                            items(state.logs, key = { "pmlog_${it.id}" }) { log ->
                                ParentMentoringLogCard(log = log)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentChildSyahadahCard(
    cert: IslamicCertificationDto,
    qrPayload: String?,
) {
    val (statusLabel, statusTone) = when (cert.status) {
        "passed" -> stringResource(R.string.pmentor_syahadah_passed) to StatusTone.Success
        "remedial" -> stringResource(R.string.pmentor_syahadah_remedial) to StatusTone.Danger
        else -> stringResource(R.string.pmentor_syahadah_in_progress) to StatusTone.Warning
    }

    SistaCard(modifier = Modifier.fillMaxWidth(), variant = CardVariant.Highlighted) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = cert.certificateNumber?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.pmentor_syahadah_pending_number),
                    style = SistaTheme.typography.titleSmall.tabular(),
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = statusLabel, tone = statusTone)
            }
            val juzFormatted = String.format(Locale.US, "%.2f", cert.tahfidzJuzAchieved)
            Text(
                text = stringResource(
                    R.string.pmentor_syahadah_metrics,
                    juzFormatted,
                    cert.btaqPredicateLabel ?: cert.btaqPredicate ?: "-",
                    cert.ibadahPracticePredicateLabel ?: cert.ibadahPracticePredicate ?: "-",
                ),
                style = SistaTheme.typography.bodySmall,
                color = SistaTheme.colors.onSurfaceVariant,
            )
            if (!qrPayload.isNullOrBlank()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SulaoneQrCode(
                        payload = qrPayload,
                        modifier = Modifier.widthIn(max = 172.dp),
                        contentDescription = stringResource(R.string.pmentor_syahadah_qr_cd),
                    )
                }
            }
        }
    }
}

@Composable
private fun ParentMentoringLogCard(log: MentorMentoringLogDto) {
    val domainLabel = when (log.domain) {
        "akademik" -> stringResource(R.string.pmentor_domain_akademik)
        "ibadah_busi" -> stringResource(R.string.pmentor_domain_ibadah_busi)
        "karakter_7_kasiat" -> stringResource(R.string.pmentor_domain_karakter_7_kasiat)
        "kesehatan_mental" -> stringResource(R.string.pmentor_domain_kesehatan_mental)
        "karier_ptn" -> stringResource(R.string.pmentor_domain_karier_ptn)
        else -> log.domain
    }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = listOfNotNull(log.studentName, log.sessionDate.takeIf { it.isNotBlank() }).joinToString(" · "),
                    style = SistaTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = domainLabel, tone = StatusTone.Brand)
            }
            Text(text = log.summary, style = SistaTheme.typography.bodyMedium)
            log.followUpAction?.takeIf { it.isNotBlank() }?.let { action ->
                Text(
                    text = stringResource(R.string.pmentor_followup_line, action),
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

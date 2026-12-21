package com.sultanagung1.sista.ui.busi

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
import androidx.compose.material.icons.outlined.WorkspacePremium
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
import com.sultanagung1.sista.data.model.IslamicCertificationDto
import com.sultanagung1.sista.data.model.MentorMentoringLogDto
import com.sultanagung1.sista.feature.academic.R
import java.util.Locale

@Composable
fun StudentCertificationAndMentoringScreen(
    viewModel: StudentCertificationAndMentoringViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    StudentCertificationAndMentoringContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.loadAll()
        },
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun StudentCertificationAndMentoringContent(
    state: StudentCertificationAndMentoringUiState,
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
                    title = stringResource(R.string.student_syahadah_title),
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
                        .testTag("student_syahadah_list"),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.sm,
                        bottom = Spacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    when {
                        state.isLoading && state.certification == null && state.mentoring == null -> {
                            item(key = "loading") { SkeletonList(rows = 4) }
                        }
                        state.certification == null && state.mentoring == null && state.errorMessage != null -> {
                            item(key = "error") {
                                ErrorState(
                                    title = stringResource(R.string.syahadah_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRefresh,
                                )
                            }
                        }
                        else -> {
                            item(key = "syahadah_header") {
                                SectionHeader(title = stringResource(R.string.student_syahadah_section))
                            }
                            item(key = "syahadah_card") {
                                val cert = state.certification
                                if (cert != null) {
                                    StudentSyahadahCard(cert = cert, qrPayload = state.qrPayload)
                                } else {
                                    EmptyState(
                                        title = stringResource(R.string.student_syahadah_empty_title),
                                        body = stringResource(R.string.student_syahadah_empty_body),
                                        icon = Icons.Outlined.WorkspacePremium,
                                    )
                                }
                            }

                            item(key = "mentor_header") {
                                SectionHeader(title = stringResource(R.string.student_mentor_section))
                            }

                            val assignment = state.mentoring?.assignment
                            if (assignment != null) {
                                item(key = "mentor_assignment") {
                                    SistaCard(modifier = Modifier.fillMaxWidth()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                                            Text(
                                                text = assignment.teacherName.orEmpty(),
                                                style = SistaTheme.typography.titleSmall,
                                            )
                                            assignment.schoolYearName?.takeIf { it.isNotBlank() }?.let { sy ->
                                                Text(
                                                    text = stringResource(R.string.mentor_school_year_line, sy),
                                                    style = SistaTheme.typography.bodySmall,
                                                    color = SistaTheme.colors.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val logs = state.mentoring?.logs.orEmpty()
                            if (logs.isEmpty()) {
                                item(key = "mentor_logs_empty") {
                                    SistaCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = stringResource(R.string.student_mentor_logs_empty),
                                            style = SistaTheme.typography.bodySmall,
                                            color = SistaTheme.colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            } else {
                                items(logs, key = { "st_mlog_${it.id}" }) { log ->
                                    StudentMentoringLogCard(log = log)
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
private fun StudentSyahadahCard(
    cert: IslamicCertificationDto,
    qrPayload: String?,
) {
    val (statusLabel, statusTone) = when (cert.status) {
        "passed" -> stringResource(R.string.syahadah_status_passed) to StatusTone.Success
        "remedial" -> stringResource(R.string.syahadah_status_remedial) to StatusTone.Danger
        else -> stringResource(R.string.syahadah_status_in_progress) to StatusTone.Warning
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
                        ?: stringResource(R.string.student_syahadah_in_assessment),
                    style = SistaTheme.typography.titleSmall.tabular(),
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = statusLabel, tone = statusTone)
            }

            val juzFormatted = String.format(Locale.US, "%.2f", cert.tahfidzJuzAchieved)
            Text(
                text = stringResource(
                    R.string.syahadah_metrics_line,
                    juzFormatted,
                    cert.btaqPredicateLabel ?: cert.btaqPredicate ?: "-",
                    cert.ibadahPracticePredicateLabel ?: cert.ibadahPracticePredicate ?: "-",
                ),
                style = SistaTheme.typography.bodySmall,
                color = SistaTheme.colors.onSurfaceVariant,
            )

            cert.verifiedByName?.takeIf { it.isNotBlank() }?.let { verifier ->
                Text(
                    text = stringResource(R.string.syahadah_verified_by_line, verifier),
                    style = SistaTheme.typography.labelSmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            if (!qrPayload.isNullOrBlank()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    SulaoneQrCode(
                        payload = qrPayload,
                        modifier = Modifier.widthIn(max = 180.dp),
                        contentDescription = stringResource(R.string.syahadah_qr_cd),
                    )
                    Text(
                        text = stringResource(R.string.syahadah_qr_caption),
                        style = SistaTheme.typography.labelSmall,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentMentoringLogCard(log: MentorMentoringLogDto) {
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
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = log.sessionDate,
                    style = SistaTheme.typography.labelMedium.tabular(),
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = domainLabel, tone = StatusTone.Brand)
            }
            Text(text = log.summary, style = SistaTheme.typography.bodyMedium)
            log.followUpAction?.takeIf { it.isNotBlank() }?.let { followUp ->
                Text(
                    text = stringResource(R.string.mentor_followup_line, followUp),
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

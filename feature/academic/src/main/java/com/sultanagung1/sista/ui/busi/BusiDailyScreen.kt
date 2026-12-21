package com.sultanagung1.sista.ui.busi

import androidx.annotation.StringRes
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.designsystem.SulaonePullToRefreshBox
import com.sultanagung1.sista.core.designsystem.SulaoneQrCode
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
import com.sultanagung1.sista.data.model.BusiDailyRecordDto
import com.sultanagung1.sista.data.model.BusiDailySummaryDto
import com.sultanagung1.sista.data.model.BusiExceptionInput
import com.sultanagung1.sista.data.model.IslamicCertificationDto
import com.sultanagung1.sista.feature.academic.R
import java.util.Locale

private enum class BusiHubTab(@param:StringRes val labelRes: Int) {
    DAILY(R.string.busi_tab_daily),
    CERTIFICATIONS(R.string.busi_tab_certifications),
}

private enum class BusiActivityOption(
    val apiValue: String,
    @param:StringRes val labelRes: Int,
) {
    TADARUS_PAGI("tadarus_pagi", R.string.busi_act_tadarus_pagi),
    SHOLAT_DHUHA("sholat_dhuha", R.string.busi_act_sholat_dhuha),
    SHOLAT_DZUHUR("sholat_dzuhur", R.string.busi_act_sholat_dzuhur),
    SHOLAT_ASHAR("sholat_ashar", R.string.busi_act_sholat_ashar),
    KULTUM_JUMAT("kultum_jumat", R.string.busi_act_kultum_jumat),
}

private enum class BusiExceptionStatusOption(
    val apiValue: String,
    @param:StringRes val labelRes: Int,
) {
    UZUR_SYARI("uzur_syari", R.string.busi_exc_uzur_syari),
    IZIN("izin", R.string.busi_exc_izin),
    TIDAK_HADIR("tidak_hadir", R.string.busi_exc_tidak_hadir),
}

private enum class SyahadahPredicateOption(
    val apiValue: String,
    @param:StringRes val labelRes: Int,
) {
    MUMTAZ("mumtaz", R.string.syahadah_pred_mumtaz),
    JAYYID_JIDDAN("jayyid_jiddan", R.string.syahadah_pred_jayyid_jiddan),
    JAYYID("jayyid", R.string.syahadah_pred_jayyid),
    MAQBUL("maqbul", R.string.syahadah_pred_maqbul),
    REMEDIAL("remedial", R.string.syahadah_pred_remedial),
}

@Composable
fun BusiDailyScreen(
    viewModel: BusiDailyViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    BusiDailyContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.loadAll()
        },
        onSelectActivityFilter = viewModel::selectActivityFilter,
        onRecordDaily = viewModel::recordDaily,
        onUpsertCertification = viewModel::upsertCertification,
        onVerifyCertification = viewModel::verifyCertification,
        onDismissBanner = viewModel::dismissBanner,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun BusiDailyContent(
    state: BusiDailyUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onSelectActivityFilter: (String?) -> Unit,
    onRecordDaily: (
        classroomId: Long,
        activityType: String,
        surahName: String?,
        ayahRange: String?,
        notes: String?,
        exceptions: List<BusiExceptionInput>,
        onSuccess: () -> Unit,
    ) -> Unit,
    onUpsertCertification: (
        studentId: Long,
        tahfidzJuzAchieved: Double?,
        btaqPredicate: String?,
        ibadahPracticePredicate: String?,
        notes: String?,
        onSuccess: () -> Unit,
    ) -> Unit,
    onVerifyCertification: (certificationKey: String, certificateNumber: String?) -> Unit,
    onDismissBanner: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableStateOf(BusiHubTab.DAILY) }
    var showRecordDialog by rememberSaveable { mutableStateOf(false) }
    var showCertDialog by rememberSaveable { mutableStateOf(false) }
    var qrPreviewCert by remember { mutableStateOf<IslamicCertificationDto?>(null) }

    val tabLabels = BusiHubTab.entries.associateWith { stringResource(it.labelRes) }
    val allActivityLabel = stringResource(R.string.busi_filter_all)
    val activityLabels = BusiActivityOption.entries.associateWith { stringResource(it.labelRes) }
    val activityFilterOptions = remember { listOf<String?>(null) + BusiActivityOption.entries.map { it.apiValue } }
    val activityFilterLabels = buildMap<String?, String> {
        put(null, allActivityLabel)
        BusiActivityOption.entries.forEach { put(it.apiValue, activityLabels[it].orEmpty()) }
    }
    val exceptionLabels = BusiExceptionStatusOption.entries.associateWith { stringResource(it.labelRes) }
    val predicateLabels = SyahadahPredicateOption.entries.associateWith { stringResource(it.labelRes) }

    val permissions = state.board?.permissions

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.busi_title),
                    subtitle = state.selectedDate?.takeIf { it.isNotBlank() },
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
                        .testTag("busi_daily_list"),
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
                                BusiDailyFeedback.DailyRecorded -> stringResource(R.string.busi_fb_daily_saved)
                                BusiDailyFeedback.CertificationSaved -> stringResource(R.string.busi_fb_cert_saved)
                                BusiDailyFeedback.CertificationVerified -> stringResource(R.string.busi_fb_cert_verified)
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

                    item(key = "tabs") {
                        FilterChipFlowRow(
                            options = BusiHubTab.entries,
                            selected = selectedTab,
                            onSelect = { selectedTab = it },
                            label = { tabLabels[it].orEmpty() },
                        )
                    }

                    when (selectedTab) {
                        BusiHubTab.DAILY -> {
                            when {
                                state.isLoadingBoard && state.board == null -> {
                                    item(key = "loading_board") { SkeletonList(rows = 4) }
                                }
                                state.board == null && state.boardErrorMessage != null -> {
                                    item(key = "error_board") {
                                        ErrorState(
                                            title = stringResource(R.string.busi_error_title),
                                            body = state.boardErrorMessage,
                                            onRetry = onRefresh,
                                        )
                                    }
                                }
                                state.board != null -> {
                                    item(key = "summary") {
                                        BusiDailySummaryCard(
                                            summary = state.board.summary,
                                            canRecordBusi = state.board.permissions.canRecordBusi,
                                            onRecordClick = { showRecordDialog = true },
                                        )
                                    }

                                    item(key = "activity_filter") {
                                        FilterChipFlowRow(
                                            options = activityFilterOptions,
                                            selected = state.selectedActivityType,
                                            onSelect = onSelectActivityFilter,
                                            label = { activityFilterLabels[it].orEmpty() },
                                        )
                                    }

                                    item(key = "records_header") {
                                        SectionHeader(title = stringResource(R.string.busi_section_records))
                                    }

                                    if (state.board.records.isEmpty()) {
                                        item(key = "empty_records") {
                                            EmptyState(
                                                title = stringResource(R.string.busi_empty_title),
                                                body = stringResource(R.string.busi_empty_body),
                                                icon = Icons.Outlined.SelfImprovement,
                                            )
                                        }
                                    } else {
                                        items(state.board.records, key = { "busi_rec_${it.id}" }) { record ->
                                            BusiDailyRecordCard(record = record)
                                        }
                                    }
                                }
                            }
                        }

                        BusiHubTab.CERTIFICATIONS -> {
                            val canExamine = (permissions?.canRecordBusi == true) || (permissions?.canManageCertifications == true)
                            val canManage = permissions?.canManageCertifications == true

                            if (canExamine) {
                                item(key = "cert_action") {
                                    SistaButton(
                                        text = stringResource(R.string.syahadah_add_assessment_btn),
                                        onClick = { showCertDialog = true },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            when {
                                state.isLoadingCertifications && state.certifications.isEmpty() -> {
                                    item(key = "loading_certs") { SkeletonList(rows = 3) }
                                }
                                state.certifications.isEmpty() && state.certificationsErrorMessage != null -> {
                                    item(key = "error_certs") {
                                        ErrorState(
                                            title = stringResource(R.string.syahadah_error_title),
                                            body = state.certificationsErrorMessage,
                                            onRetry = onRefresh,
                                        )
                                    }
                                }
                                state.certifications.isEmpty() -> {
                                    item(key = "empty_certs") {
                                        EmptyState(
                                            title = stringResource(R.string.syahadah_empty_title),
                                            body = stringResource(R.string.syahadah_empty_body),
                                            icon = Icons.Outlined.WorkspacePremium,
                                        )
                                    }
                                }
                                else -> {
                                    items(state.certifications, key = { "cert_${it.id}" }) { cert ->
                                        IslamicCertificationStaffCard(
                                            cert = cert,
                                            canManageCertifications = canManage,
                                            currentUserId = state.currentUserId,
                                            isMutating = state.isMutating,
                                            onVerify = {
                                                val key = cert.uuid.ifBlank { cert.id.toString() }
                                                onVerifyCertification(key, null)
                                            },
                                            onPreviewQr = { qrPreviewCert = cert },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showRecordDialog) {
            RecordBusiDailyDialog(
                activityLabels = activityLabels,
                exceptionLabels = exceptionLabels,
                isMutating = state.isMutating,
                errorMessage = state.actionErrorMessage,
                onDismiss = { showRecordDialog = false },
                onConfirm = { classroomId, activityType, surah, ayah, notes, exceptions ->
                    onRecordDaily(classroomId, activityType, surah, ayah, notes, exceptions) {
                        showRecordDialog = false
                    }
                },
            )
        }

        if (showCertDialog) {
            UpsertCertificationDialog(
                predicateLabels = predicateLabels,
                isMutating = state.isMutating,
                errorMessage = state.actionErrorMessage,
                onDismiss = { showCertDialog = false },
                onConfirm = { studentId, juz, btaq, ibadah, notes ->
                    onUpsertCertification(studentId, juz, btaq, ibadah, notes) {
                        showCertDialog = false
                    }
                },
            )
        }

        qrPreviewCert?.let { cert ->
            val payload = cert.verifyUrl?.takeIf { it.isNotBlank() } ?: cert.verificationToken.orEmpty()
            AlertDialog(
                onDismissRequest = { qrPreviewCert = null },
                title = { Text(stringResource(R.string.syahadah_qr_dialog_title)) },
                text = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (payload.isNotBlank()) {
                            SulaoneQrCode(
                                payload = payload,
                                modifier = Modifier.widthIn(max = 200.dp),
                                contentDescription = stringResource(R.string.syahadah_qr_cd),
                            )
                        }
                        cert.certificateNumber?.takeIf { it.isNotBlank() }?.let { number ->
                            Text(text = number, style = SistaTheme.typography.titleSmall.tabular())
                        }
                        cert.studentName?.takeIf { it.isNotBlank() }?.let { name ->
                            Text(
                                text = listOfNotNull(name, cert.classroomName).joinToString(" · "),
                                style = SistaTheme.typography.bodySmall,
                                color = SistaTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                },
                confirmButton = {
                    SistaButton(
                        text = stringResource(R.string.busi_close_btn),
                        onClick = { qrPreviewCert = null },
                        variant = ButtonVariant.Text,
                    )
                },
            )
        }
    }
}

@Composable
private fun BusiDailySummaryCard(
    summary: BusiDailySummaryDto,
    canRecordBusi: Boolean,
    onRecordClick: () -> Unit,
) {
    SistaCard(modifier = Modifier.fillMaxWidth(), variant = CardVariant.Highlighted) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                text = stringResource(R.string.busi_summary_heading),
                style = SistaTheme.typography.titleSmall,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                StatusPill(
                    text = stringResource(R.string.busi_metric_present, summary.totalPresent),
                    tone = StatusTone.Success,
                )
                StatusPill(
                    text = stringResource(R.string.busi_metric_uzur_syari, summary.totalUzurSyari),
                    tone = StatusTone.Info,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                StatusPill(
                    text = stringResource(R.string.busi_metric_exempt, summary.totalExempt),
                    tone = StatusTone.Neutral,
                )
                StatusPill(
                    text = stringResource(R.string.busi_metric_absent, summary.totalAbsent),
                    tone = if (summary.totalAbsent > 0) StatusTone.Danger else StatusTone.Neutral,
                )
            }
            Text(
                text = stringResource(R.string.busi_uzur_ethics_note),
                style = SistaTheme.typography.bodySmall,
                color = SistaTheme.colors.onSurfaceVariant,
            )
            if (canRecordBusi) {
                SistaButton(
                    text = stringResource(R.string.busi_record_daily_btn),
                    onClick = onRecordClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun BusiDailyRecordCard(record: BusiDailyRecordDto) {
    val activityTitle = record.activityLabel?.takeIf { it.isNotBlank() } ?: when (record.activityType) {
        "tadarus_pagi" -> stringResource(R.string.busi_act_tadarus_pagi)
        "sholat_dhuha" -> stringResource(R.string.busi_act_sholat_dhuha)
        "sholat_dzuhur" -> stringResource(R.string.busi_act_sholat_dzuhur)
        "sholat_ashar" -> stringResource(R.string.busi_act_sholat_ashar)
        "kultum_jumat" -> stringResource(R.string.busi_act_kultum_jumat)
        else -> record.activityType
    }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = record.classroomName ?: stringResource(R.string.busi_classroom_fallback, record.classroomId),
                    style = SistaTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = activityTitle, tone = StatusTone.Brand)
            }

            val surahName = record.surahName?.takeIf { it.isNotBlank() }
            if (surahName != null) {
                val ayahRange = record.ayahRange?.takeIf { it.isNotBlank() }
                val surahDetail = if (ayahRange != null) {
                    stringResource(R.string.busi_surah_ayah_value, surahName, ayahRange)
                } else {
                    surahName
                }
                Text(
                    text = surahDetail,
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                StatusPill(
                    text = stringResource(R.string.busi_present_ratio, record.presentCount, record.totalStudents),
                    tone = StatusTone.Success,
                )
                if (record.exemptCount > 0) {
                    StatusPill(
                        text = stringResource(R.string.busi_metric_exempt, record.exemptCount),
                        tone = StatusTone.Info,
                    )
                }
                if (record.absentCount > 0) {
                    StatusPill(
                        text = stringResource(R.string.busi_metric_absent, record.absentCount),
                        tone = StatusTone.Danger,
                    )
                }
            }

            if (record.exceptions.isNotEmpty()) {
                HorizontalDivider(color = SistaTheme.colors.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    record.exceptions.forEach { exc ->
                        val (statusLabel, tone) = when (exc.status) {
                            "uzur_syari" -> stringResource(R.string.busi_exc_uzur_syari) to StatusTone.Info
                            "izin" -> stringResource(R.string.busi_exc_izin) to StatusTone.Warning
                            else -> stringResource(R.string.busi_exc_tidak_hadir) to StatusTone.Danger
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            Text(
                                text = exc.studentName ?: stringResource(R.string.busi_student_fallback, exc.studentId),
                                style = SistaTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            StatusPill(text = statusLabel, tone = tone)
                        }
                    }
                }
            }

            record.recordedByName?.takeIf { it.isNotBlank() }?.let { recorder ->
                Text(
                    text = stringResource(R.string.busi_recorded_by, recorder),
                    style = SistaTheme.typography.labelSmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun IslamicCertificationStaffCard(
    cert: IslamicCertificationDto,
    canManageCertifications: Boolean,
    currentUserId: Long?,
    isMutating: Boolean,
    onVerify: () -> Unit,
    onPreviewQr: () -> Unit,
) {
    val (statusLabel, statusTone) = when (cert.status) {
        "passed" -> stringResource(R.string.syahadah_status_passed) to StatusTone.Success
        "remedial" -> stringResource(R.string.syahadah_status_remedial) to StatusTone.Danger
        else -> stringResource(R.string.syahadah_status_in_progress) to StatusTone.Warning
    }
    val canVerify = BusiDailyViewModel.canVerifyCertification(cert, canManageCertifications, currentUserId)
    val isSelfExaminer = cert.status != "passed" && cert.examinerId != null && currentUserId != null && cert.examinerId == currentUserId

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = cert.studentName ?: stringResource(R.string.busi_student_fallback, cert.studentId),
                    style = SistaTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = statusLabel, tone = statusTone)
            }

            cert.classroomName?.takeIf { it.isNotBlank() }?.let { cls ->
                Text(
                    text = cls,
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            cert.certificateNumber?.takeIf { it.isNotBlank() }?.let { num ->
                Text(
                    text = num,
                    style = SistaTheme.typography.labelMedium.tabular(),
                    color = SistaTheme.colors.primary,
                )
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

            cert.examinerName?.takeIf { it.isNotBlank() }?.let { examiner ->
                Text(
                    text = stringResource(R.string.syahadah_examiner_line, examiner),
                    style = SistaTheme.typography.labelSmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            if (cert.status == "passed" && (!cert.verifyUrl.isNullOrBlank() || !cert.verificationToken.isNullOrBlank())) {
                SistaButton(
                    text = stringResource(R.string.syahadah_view_qr_btn),
                    onClick = onPreviewQr,
                    variant = ButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (canVerify) {
                SistaButton(
                    text = stringResource(R.string.syahadah_verify_btn),
                    onClick = onVerify,
                    loading = isMutating,
                    enabled = !isMutating,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (isSelfExaminer) {
                StatusPill(
                    text = stringResource(R.string.syahadah_maker_checker_wait),
                    tone = StatusTone.Warning,
                )
            }
        }
    }
}

@Composable
private fun RecordBusiDailyDialog(
    activityLabels: Map<BusiActivityOption, String>,
    exceptionLabels: Map<BusiExceptionStatusOption, String>,
    isMutating: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (
        classroomId: Long,
        activityType: String,
        surahName: String?,
        ayahRange: String?,
        notes: String?,
        exceptions: List<BusiExceptionInput>,
    ) -> Unit,
) {
    var classroomIdText by rememberSaveable { mutableStateOf("") }
    var selectedActivity by rememberSaveable { mutableStateOf(BusiActivityOption.TADARUS_PAGI) }
    var surahName by rememberSaveable { mutableStateOf("") }
    var ayahRange by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var excStudentIdText by rememberSaveable { mutableStateOf("") }
    var excStatus by rememberSaveable { mutableStateOf(BusiExceptionStatusOption.UZUR_SYARI) }
    var excNotes by rememberSaveable { mutableStateOf("") }
    val exceptions = remember { mutableStateListOf<BusiExceptionInput>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.busi_record_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                SistaTextField(
                    value = classroomIdText,
                    onValueChange = { classroomIdText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.busi_classroom_id_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                FilterChipFlowRow(
                    options = BusiActivityOption.entries,
                    selected = selectedActivity,
                    onSelect = { selectedActivity = it },
                    label = { activityLabels[it].orEmpty() },
                )
                SistaTextField(
                    value = surahName,
                    onValueChange = { surahName = it },
                    label = stringResource(R.string.busi_surah_label),
                )
                SistaTextField(
                    value = ayahRange,
                    onValueChange = { ayahRange = it },
                    label = stringResource(R.string.busi_ayah_label),
                )
                HorizontalDivider(color = SistaTheme.colors.outlineVariant)
                Text(
                    text = stringResource(R.string.busi_exceptions_section_label),
                    style = SistaTheme.typography.labelMedium,
                )
                SistaTextField(
                    value = excStudentIdText,
                    onValueChange = { excStudentIdText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.busi_exception_student_id_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                FilterChipFlowRow(
                    options = BusiExceptionStatusOption.entries,
                    selected = excStatus,
                    onSelect = { excStatus = it },
                    label = { exceptionLabels[it].orEmpty() },
                )
                SistaTextField(
                    value = excNotes,
                    onValueChange = { excNotes = it },
                    label = stringResource(R.string.busi_exception_notes_label),
                )
                SistaButton(
                    text = stringResource(R.string.busi_add_exception_btn),
                    onClick = {
                        val sid = excStudentIdText.toLongOrNull() ?: return@SistaButton
                        exceptions.removeAll { it.studentId == sid }
                        exceptions.add(
                            BusiExceptionInput(
                                studentId = sid,
                                status = excStatus.apiValue,
                                notes = excNotes.trim().takeIf { it.isNotBlank() },
                            ),
                        )
                        excStudentIdText = ""
                        excNotes = ""
                    },
                    enabled = excStudentIdText.toLongOrNull() != null,
                    variant = ButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (exceptions.isNotEmpty()) {
                    exceptions.forEach { item ->
                        Text(
                            text = stringResource(R.string.busi_exception_preview_row, item.studentId, item.status),
                            style = SistaTheme.typography.bodySmall,
                            color = SistaTheme.colors.onSurfaceVariant,
                        )
                    }
                }
                SistaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = stringResource(R.string.busi_notes_label),
                    singleLine = false,
                    minLines = 2,
                )
                if (!errorMessage.isNullOrBlank()) {
                    InlineBanner(message = errorMessage, tone = StatusTone.Danger)
                }
            }
        },
        confirmButton = {
            val classroomId = classroomIdText.toLongOrNull()
            SistaButton(
                text = stringResource(R.string.busi_save_btn),
                onClick = {
                    if (classroomId != null) {
                        onConfirm(
                            classroomId,
                            selectedActivity.apiValue,
                            surahName.takeIf { it.isNotBlank() },
                            ayahRange.takeIf { it.isNotBlank() },
                            notes.takeIf { it.isNotBlank() },
                            exceptions.toList(),
                        )
                    }
                },
                loading = isMutating,
                enabled = !isMutating && classroomId != null,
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
private fun UpsertCertificationDialog(
    predicateLabels: Map<SyahadahPredicateOption, String>,
    isMutating: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (
        studentId: Long,
        tahfidzJuzAchieved: Double?,
        btaqPredicate: String?,
        ibadahPracticePredicate: String?,
        notes: String?,
    ) -> Unit,
) {
    var studentIdText by rememberSaveable { mutableStateOf("") }
    var juzText by rememberSaveable { mutableStateOf("") }
    var btaq by rememberSaveable { mutableStateOf(SyahadahPredicateOption.JAYYID_JIDDAN) }
    var ibadah by rememberSaveable { mutableStateOf(SyahadahPredicateOption.JAYYID_JIDDAN) }
    var notes by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.syahadah_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                SistaTextField(
                    value = studentIdText,
                    onValueChange = { studentIdText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.syahadah_student_id_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                SistaTextField(
                    value = juzText,
                    onValueChange = { juzText = it },
                    label = stringResource(R.string.syahadah_juz_optional_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                Text(
                    text = stringResource(R.string.syahadah_btaq_label),
                    style = SistaTheme.typography.labelMedium,
                )
                FilterChipFlowRow(
                    options = SyahadahPredicateOption.entries,
                    selected = btaq,
                    onSelect = { btaq = it },
                    label = { predicateLabels[it].orEmpty() },
                )
                Text(
                    text = stringResource(R.string.syahadah_ibadah_label),
                    style = SistaTheme.typography.labelMedium,
                )
                FilterChipFlowRow(
                    options = SyahadahPredicateOption.entries,
                    selected = ibadah,
                    onSelect = { ibadah = it },
                    label = { predicateLabels[it].orEmpty() },
                )
                SistaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = stringResource(R.string.busi_notes_label),
                    singleLine = false,
                    minLines = 2,
                )
                if (!errorMessage.isNullOrBlank()) {
                    InlineBanner(message = errorMessage, tone = StatusTone.Danger)
                }
            }
        },
        confirmButton = {
            val sid = studentIdText.toLongOrNull()
            SistaButton(
                text = stringResource(R.string.busi_save_btn),
                onClick = {
                    if (sid != null) {
                        onConfirm(
                            sid,
                            juzText.replace(',', '.').toDoubleOrNull(),
                            btaq.apiValue,
                            ibadah.apiValue,
                            notes.takeIf { it.isNotBlank() },
                        )
                    }
                },
                loading = isMutating,
                enabled = !isMutating && sid != null,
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

package com.sultanagung1.sista.ui.graduation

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
import androidx.compose.material.icons.outlined.School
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.sultanagung1.sista.core.designsystem.SulaonePullToRefreshBox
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
import com.sultanagung1.sista.data.model.DocumentLegalizationDto
import com.sultanagung1.sista.data.model.GraduationDocumentDto
import com.sultanagung1.sista.feature.academic.R
import java.util.Locale

@Composable
fun MyGraduationDocumentsScreen(
    viewModel: MyGraduationDocumentsViewModel,
    onOpenPdf: (url: String, title: String) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    MyGraduationDocumentsContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.load()
        },
        onSubmitLegalization = viewModel::submitLegalization,
        onOpenPdf = onOpenPdf,
        onLinkCopied = viewModel::notifyLinkCopied,
        onDismissBanner = viewModel::dismissBanner,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun MyGraduationDocumentsContent(
    state: MyGraduationDocumentsUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onSubmitLegalization: (String, Int, String, String?, () -> Unit) -> Unit,
    onOpenPdf: (url: String, title: String) -> Unit,
    onLinkCopied: () -> Unit,
    onDismissBanner: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipLabel = stringResource(R.string.gdoc_copy_qr_clip_label)
    val sklTitlePrefix = stringResource(R.string.gdoc_pdf_title_prefix)
    val dash = stringResource(R.string.gdoc_value_dash)
    val notAvailable = stringResource(R.string.gdoc_not_available)

    var showLegalizationDialog by rememberSaveable { mutableStateOf(false) }

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.gdoc_my_title),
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
                        .testTag("my_graduation_documents_list"),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.sm,
                        bottom = Spacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    state.feedback?.let { fb ->
                        item(key = "my_feedback_banner") {
                            val msg = when (fb) {
                                MyGraduationFeedback.LegalizationSubmitted -> {
                                    stringResource(R.string.gdoc_fb_my_legalization_submitted)
                                }
                                MyGraduationFeedback.LinkCopied -> {
                                    stringResource(R.string.gdoc_fb_link_copied)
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
                        item(key = "my_action_error") {
                            InlineBanner(
                                message = err,
                                tone = StatusTone.Danger,
                                onDismiss = onDismissBanner,
                            )
                        }
                    }

                    val payload = state.payload
                    when {
                        state.isLoading && payload == null -> {
                            item(key = "my_loading") { SkeletonList(rows = 3) }
                        }
                        payload == null && state.errorMessage != null -> {
                            item(key = "my_error") {
                                ErrorState(
                                    title = stringResource(R.string.gdoc_my_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRefresh,
                                )
                            }
                        }
                        payload != null -> {
                            val doc = payload.document
                            if (doc == null) {
                                item(key = "my_empty_doc") {
                                    EmptyState(
                                        title = stringResource(R.string.gdoc_my_empty_title),
                                        body = stringResource(R.string.gdoc_my_empty_body),
                                        icon = Icons.Outlined.School,
                                    )
                                }
                            } else {
                                item(key = "my_skl_card") {
                                    val sklNo = doc.sklNumber?.takeIf { it.isNotBlank() }
                                    val sklPdfUrl = doc.sklPdfUrl?.takeIf { it.isNotBlank() }
                                    val sklVerifyUrl = doc.sklVerifyUrl?.takeIf { it.isNotBlank() }
                                    val skNo = doc.skNumber?.takeIf { it.isNotBlank() } ?: dash
                                    val gradYear = doc.graduationYear
                                    val gradYearText = gradYear?.toString() ?: dash
                                    val examAvg = doc.finalExamAverage
                                    val avgText = if (examAvg != null) {
                                        String.format(Locale.US, "%.2f", examAvg)
                                    } else {
                                        notAvailable
                                    }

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
                                                    text = stringResource(R.string.gdoc_my_skl_heading),
                                                    style = SistaTheme.typography.titleSmall,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                StatusPill(
                                                    text = stringResource(
                                                        if (doc.sklIssued) {
                                                            R.string.gdoc_skl_status_issued
                                                        } else {
                                                            R.string.gdoc_skl_status_pending
                                                        },
                                                    ),
                                                    tone = if (doc.sklIssued) {
                                                        StatusTone.Success
                                                    } else {
                                                        StatusTone.Warning
                                                    },
                                                )
                                            }
                                            Text(
                                                text = stringResource(
                                                    R.string.gdoc_my_sk_year_line,
                                                    skNo,
                                                    gradYearText,
                                                ),
                                                style = SistaTheme.typography.bodySmall,
                                                color = SistaTheme.colors.onSurfaceVariant,
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.gdoc_skl_line,
                                                    sklNo ?: notAvailable,
                                                    avgText,
                                                ),
                                                style = SistaTheme.typography.bodyMedium.tabular(),
                                            )
                                            if (sklPdfUrl != null || sklVerifyUrl != null) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                                ) {
                                                    if (sklPdfUrl != null) {
                                                        SistaButton(
                                                            text = stringResource(R.string.gdoc_open_skl_pdf_btn),
                                                            onClick = { onOpenPdf(sklPdfUrl, sklTitlePrefix) },
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                    }
                                                    if (sklVerifyUrl != null) {
                                                        SistaButton(
                                                            text = stringResource(R.string.gdoc_copy_qr_btn),
                                                            onClick = {
                                                                copyTextToClipboard(context, clipLabel, sklVerifyUrl)
                                                                onLinkCopied()
                                                            },
                                                            variant = ButtonVariant.Outlined,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                item(key = "my_ijazah_card") {
                                    val ijazahNo = doc.ijazahSerialNumber?.takeIf { it.isNotBlank() }
                                    val (handoverText, handoverTone) = handoverStatusPresentation(doc.handoverStatus)
                                    val (thumbText, thumbTone) = thumbprintStatusPresentation(doc.thumbprintStatus)
                                    val handedTo = doc.handedOverTo?.takeIf { it.isNotBlank() }

                                    SistaCard(modifier = Modifier.fillMaxWidth()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.gdoc_my_ijazah_heading),
                                                    style = SistaTheme.typography.titleSmall,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                StatusPill(text = handoverText, tone = handoverTone)
                                            }
                                            Text(
                                                text = stringResource(
                                                    R.string.gdoc_ijazah_line,
                                                    ijazahNo ?: notAvailable,
                                                ),
                                                style = SistaTheme.typography.bodyMedium.tabular(),
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.gdoc_thumbprint_label),
                                                    style = SistaTheme.typography.bodySmall,
                                                    color = SistaTheme.colors.onSurfaceVariant,
                                                )
                                                StatusPill(text = thumbText, tone = thumbTone)
                                            }
                                            if (doc.handoverStatus == "handed_over" && handedTo != null) {
                                                Text(
                                                    text = stringResource(
                                                        R.string.gdoc_handed_over_audit_line,
                                                        handedTo,
                                                        doc.handedOverAt?.takeIf { it.isNotBlank() } ?: dash,
                                                    ),
                                                    style = SistaTheme.typography.bodySmall,
                                                    color = SistaTheme.colors.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }

                                item(key = "my_clearance_card") {
                                    val clearance = doc.clearance
                                    SistaCard(modifier = Modifier.fillMaxWidth()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                            Text(
                                                text = stringResource(R.string.gdoc_my_clearance_heading),
                                                style = SistaTheme.typography.titleSmall,
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.gdoc_clearance_line,
                                                    clearance.activeLibraryLoans,
                                                    clearance.activeAssetLoans,
                                                ),
                                                style = SistaTheme.typography.bodySmall.tabular(),
                                                color = if (clearance.requiresLeadershipOverride) {
                                                    SistaTheme.colors.error
                                                } else {
                                                    SistaTheme.colors.onSurfaceVariant
                                                },
                                            )
                                            clearance.libraryItems.forEach { libItem ->
                                                Text(
                                                    text = stringResource(
                                                        R.string.gdoc_loan_item_line,
                                                        libItem.title,
                                                        libItem.dueAt?.takeIf { it.isNotBlank() } ?: dash,
                                                    ),
                                                    style = SistaTheme.typography.bodySmall,
                                                    color = SistaTheme.colors.onSurfaceVariant,
                                                )
                                            }
                                            clearance.assetItems.forEach { assetItem ->
                                                Text(
                                                    text = stringResource(
                                                        R.string.gdoc_loan_item_line,
                                                        assetItem.title,
                                                        assetItem.dueAt?.takeIf { it.isNotBlank() } ?: dash,
                                                    ),
                                                    style = SistaTheme.typography.bodySmall,
                                                    color = SistaTheme.colors.onSurfaceVariant,
                                                )
                                            }
                                            if (clearance.unpaidBillingsCount > 0) {
                                                InlineBanner(
                                                    message = stringResource(
                                                        R.string.gdoc_billing_non_blocking_info,
                                                        clearance.unpaidBillingsCount,
                                                    ),
                                                    tone = StatusTone.Info,
                                                )
                                            } else if (!clearance.requiresLeadershipOverride) {
                                                InlineBanner(
                                                    message = stringResource(R.string.gdoc_clearance_all_clear),
                                                    tone = StatusTone.Success,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (doc.transcriptSubjects.isNotEmpty()) {
                                    item(key = "transcript_header") {
                                        SectionHeader(title = stringResource(R.string.gdoc_transcript_section))
                                    }
                                    items(
                                        doc.transcriptSubjects,
                                        key = { "subj_${it.subjectId}_${it.subjectName}" },
                                    ) { subj ->
                                        SistaCard(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = subj.subjectName,
                                                    style = SistaTheme.typography.bodyMedium,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Text(
                                                    text = String.format(Locale.US, "%.2f", subj.finalScore),
                                                    style = SistaTheme.typography.titleSmall.tabular(),
                                                    color = SistaTheme.colors.primary,
                                                )
                                            }
                                        }
                                    }
                                }

                                item(key = "my_legalization_header") {
                                    SectionHeader(title = stringResource(R.string.gdoc_my_leg_section))
                                }

                                item(key = "my_legalization_cta") {
                                    SistaButton(
                                        text = stringResource(R.string.gdoc_submit_leg_btn),
                                        onClick = { showLegalizationDialog = true },
                                        loading = state.isSubmitting,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }

                                if (payload.legalizations.isEmpty()) {
                                    item(key = "my_leg_empty") {
                                        SistaCard(modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                text = stringResource(R.string.gdoc_my_leg_empty),
                                                style = SistaTheme.typography.bodySmall,
                                                color = SistaTheme.colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                } else {
                                    items(
                                        payload.legalizations,
                                        key = { "my_leg_${it.id}_${it.uuid}" },
                                    ) { req ->
                                        MyLegalizationHistoryCard(item = req)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeDoc = state.payload?.document
    if (showLegalizationDialog && activeDoc != null) {
        SubmitLegalizationDialog(
            document = activeDoc,
            isSubmitting = state.isSubmitting,
            onDismiss = { showLegalizationDialog = false },
            onConfirm = { docType, copies, purpose, notes ->
                onSubmitLegalization(docType, copies, purpose, notes) {
                    showLegalizationDialog = false
                }
            },
        )
    }
}

@Composable
private fun MyLegalizationHistoryCard(item: DocumentLegalizationDto) {
    val dash = stringResource(R.string.gdoc_value_dash)
    val typeLabels = rememberLegalizationTypeLabelMap()
    val typeLabel = typeLabels[item.documentType]
        ?: item.documentTypeLabel.takeIf { it.isNotBlank() }
        ?: item.documentType
    val (statusText, statusTone) = legalizationStatusPresentation(item.status)
    val rejectedReason = item.rejectedReason?.takeIf { it.isNotBlank() }

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.gdoc_leg_type_copies_line, typeLabel, item.copiesCount),
                    style = SistaTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(text = statusText, tone = statusTone)
            }
            Text(
                text = stringResource(R.string.gdoc_leg_purpose_line, item.purpose.ifBlank { dash }),
                style = SistaTheme.typography.bodySmall,
                color = SistaTheme.colors.onSurfaceVariant,
            )
            if (rejectedReason != null) {
                InlineBanner(
                    message = stringResource(R.string.gdoc_leg_rejected_reason_line, rejectedReason),
                    tone = StatusTone.Danger,
                )
            }
        }
    }
}

@Composable
private fun SubmitLegalizationDialog(
    document: GraduationDocumentDto,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (documentType: String, copiesCount: Int, purpose: String, notes: String?) -> Unit,
) {
    var docType by rememberSaveable {
        val defaultType = when {
            !document.ijazahSerialNumber.isNullOrBlank() -> "ijazah"
            !document.sklNumber.isNullOrBlank() -> "skl"
            else -> "transkrip"
        }
        mutableStateOf(defaultType)
    }
    var copiesText by rememberSaveable { mutableStateOf("5") }
    var purpose by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }

    val typeLabels = rememberLegalizationTypeLabelMap()
    val parsedCopies = copiesText.toIntOrNull() ?: 0
    val sklMissing = docType == "skl" && document.sklNumber.isNullOrBlank()
    val ijazahMissing = docType == "ijazah" && document.ijazahSerialNumber.isNullOrBlank()
    val canSubmit = MyGraduationDocumentsViewModel.canSubmitLegalization(
        document = document,
        documentType = docType,
        copiesCount = parsedCopies,
        purpose = purpose,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.gdoc_submit_leg_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = stringResource(R.string.gdoc_doc_type_label),
                    style = SistaTheme.typography.labelMedium,
                )
                FilterChipFlowRow(
                    options = GraduationDocumentsBoardViewModel.VALID_LEGALIZATION_TYPES,
                    selected = docType,
                    onSelect = { docType = it },
                    label = { typeLabels[it].orEmpty() },
                )
                if (sklMissing) {
                    InlineBanner(
                        message = stringResource(R.string.gdoc_leg_skl_not_ready_hint),
                        tone = StatusTone.Warning,
                    )
                }
                if (ijazahMissing) {
                    InlineBanner(
                        message = stringResource(R.string.gdoc_leg_ijazah_not_ready_hint),
                        tone = StatusTone.Warning,
                    )
                }
                SistaTextField(
                    value = copiesText,
                    onValueChange = { copiesText = it.filter(Char::isDigit) },
                    label = stringResource(R.string.gdoc_copies_input_label),
                    helperText = stringResource(R.string.gdoc_copies_helper),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                SistaTextField(
                    value = purpose,
                    onValueChange = { purpose = it },
                    label = stringResource(R.string.gdoc_purpose_input_label),
                    singleLine = false,
                    minLines = 2,
                )
                SistaTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = stringResource(R.string.gdoc_notes_input_label),
                )
            }
        },
        confirmButton = {
            SistaButton(
                text = stringResource(R.string.gdoc_confirm_submit_leg_btn),
                onClick = { onConfirm(docType, parsedCopies, purpose, notes) },
                enabled = canSubmit && !isSubmitting,
                loading = isSubmitting,
            )
        },
        dismissButton = {
            SistaButton(
                text = stringResource(R.string.gdoc_cancel_btn),
                onClick = onDismiss,
                variant = ButtonVariant.Text,
            )
        },
    )
}

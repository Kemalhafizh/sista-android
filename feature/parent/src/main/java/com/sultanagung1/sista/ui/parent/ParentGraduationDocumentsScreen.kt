package com.sultanagung1.sista.ui.parent

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.sultanagung1.sista.core.designsystem.SulaonePullToRefreshBox
import com.sultanagung1.sista.core.ui.component.ButtonVariant
import com.sultanagung1.sista.core.ui.component.CardVariant
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.FilterChipFlowRow
import com.sultanagung1.sista.core.ui.component.InlineBanner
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
import com.sultanagung1.sista.data.model.ParentChildGraduationDocumentItemDto
import com.sultanagung1.sista.feature.parent.R
import java.util.Locale

@Composable
fun ParentGraduationDocumentsScreen(
    viewModel: ParentGraduationDocumentsViewModel,
    onOpenPdf: (url: String, title: String) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    ParentGraduationDocumentsContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.loadAll()
        },
        onSelectChild = viewModel::selectChild,
        onOpenPdf = onOpenPdf,
        onLinkCopied = viewModel::notifyLinkCopied,
        onDismissLinkCopied = viewModel::dismissLinkCopied,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun ParentGraduationDocumentsContent(
    state: ParentGraduationDocumentsUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onSelectChild: (String?) -> Unit,
    onOpenPdf: (url: String, title: String) -> Unit,
    onLinkCopied: () -> Unit,
    onDismissLinkCopied: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipLabel = stringResource(R.string.pgdoc_copy_qr_clip_label)
    val allLabel = stringResource(R.string.pgdoc_all_children)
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
                    title = stringResource(R.string.pgdoc_title),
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
                        .testTag("parent_graduation_documents_list"),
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

                    if (state.linkCopied) {
                        item(key = "link_copied_banner") {
                            InlineBanner(
                                message = stringResource(R.string.pgdoc_link_copied),
                                tone = StatusTone.Success,
                                onDismiss = onDismissLinkCopied,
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
                                    title = stringResource(R.string.pgdoc_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRefresh,
                                )
                            }
                        }
                        state.items.isEmpty() -> {
                            item(key = "empty") {
                                EmptyState(
                                    title = stringResource(R.string.pgdoc_empty_title),
                                    body = stringResource(R.string.pgdoc_empty_body),
                                    icon = Icons.Outlined.WorkspacePremium,
                                )
                            }
                        }
                        else -> {
                            items(
                                state.items,
                                key = { "child_gdoc_${it.studentId}_${it.studentName}" },
                            ) { item ->
                                ParentChildGraduationDocumentCard(
                                    item = item,
                                    onOpenPdf = onOpenPdf,
                                    onCopyQrLink = { url ->
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText(clipLabel, url))
                                        onLinkCopied()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentChildGraduationDocumentCard(
    item: ParentChildGraduationDocumentItemDto,
    onOpenPdf: (url: String, title: String) -> Unit,
    onCopyQrLink: (String) -> Unit,
) {
    val dash = stringResource(R.string.pgdoc_value_dash)
    val notAvailable = stringResource(R.string.pgdoc_not_available)
    val pdfPrefix = stringResource(R.string.pgdoc_pdf_title_prefix)
    val childName = item.studentName.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.pgdoc_child_fallback)
    val classroomName = item.classroomName?.takeIf { it.isNotBlank() } ?: dash
    val nisText = item.nis?.takeIf { it.isNotBlank() } ?: dash
    val doc = item.document

    SistaCard(
        modifier = Modifier.fillMaxWidth(),
        variant = CardVariant.Highlighted,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = childName,
                style = SistaTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.pgdoc_child_meta_line, nisText, classroomName),
                style = SistaTheme.typography.bodySmall,
                color = SistaTheme.colors.onSurfaceVariant,
            )

            if (doc == null) {
                InlineBanner(
                    message = stringResource(R.string.pgdoc_no_document_notice),
                    tone = StatusTone.Info,
                )
            } else {
                val sklNo = doc.sklNumber?.takeIf { it.isNotBlank() }
                val ijazahNo = doc.ijazahSerialNumber?.takeIf { it.isNotBlank() }
                val sklPdfUrl = doc.sklPdfUrl?.takeIf { it.isNotBlank() }
                val sklVerifyUrl = doc.sklVerifyUrl?.takeIf { it.isNotBlank() }
                val examAvg = doc.finalExamAverage
                val avgText = if (examAvg != null) {
                    String.format(Locale.US, "%.2f", examAvg)
                } else {
                    notAvailable
                }
                val (handoverText, handoverTone) = parentHandoverPresentation(doc.handoverStatus)
                val (thumbText, thumbTone) = parentThumbprintPresentation(doc.thumbprintStatus)
                val clearance = doc.clearance

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.pgdoc_skl_line, sklNo ?: notAvailable, avgText),
                        style = SistaTheme.typography.bodySmall.tabular(),
                        modifier = Modifier.weight(1f),
                    )
                    StatusPill(text = handoverText, tone = handoverTone)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Text(
                        text = stringResource(R.string.pgdoc_ijazah_line, ijazahNo ?: notAvailable),
                        style = SistaTheme.typography.bodySmall.tabular(),
                        modifier = Modifier.weight(1f),
                    )
                    StatusPill(text = thumbText, tone = thumbTone)
                }

                Text(
                    text = stringResource(
                        R.string.pgdoc_clearance_line,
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

                if (clearance.unpaidBillingsCount > 0) {
                    InlineBanner(
                        message = stringResource(
                            R.string.pgdoc_billing_non_blocking_info,
                            clearance.unpaidBillingsCount,
                        ),
                        tone = StatusTone.Info,
                    )
                }

                if (sklPdfUrl != null || sklVerifyUrl != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        if (sklPdfUrl != null) {
                            SistaButton(
                                text = stringResource(R.string.pgdoc_open_skl_pdf_btn),
                                onClick = { onOpenPdf(sklPdfUrl, "$pdfPrefix - $childName") },
                                variant = ButtonVariant.Secondary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (sklVerifyUrl != null) {
                            SistaButton(
                                text = stringResource(R.string.pgdoc_copy_qr_btn),
                                onClick = { onCopyQrLink(sklVerifyUrl) },
                                variant = ButtonVariant.Outlined,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            if (item.legalizations.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.pgdoc_leg_history_heading),
                    style = SistaTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
                item.legalizations.forEach { req ->
                    val (statusText, statusTone) = parentLegalizationStatusPresentation(req.status)
                    val docTypeLabel = parentLegalizationTypeLabel(req.documentType, req.documentTypeLabel)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.pgdoc_leg_item_line,
                                docTypeLabel,
                                req.copiesCount,
                                req.purpose.ifBlank { dash },
                            ),
                            style = SistaTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        StatusPill(text = statusText, tone = statusTone)
                    }
                }
            }
        }
    }
}

@Composable
private fun parentHandoverPresentation(status: String): Pair<String, StatusTone> = when (status) {
    "handed_over" -> stringResource(R.string.pgdoc_handover_handed_over) to StatusTone.Success
    "ready" -> stringResource(R.string.pgdoc_handover_ready) to StatusTone.Info
    else -> stringResource(R.string.pgdoc_handover_stored) to StatusTone.Neutral
}

@Composable
private fun parentThumbprintPresentation(status: String): Pair<String, StatusTone> = when (status) {
    "completed" -> stringResource(R.string.pgdoc_thumbprint_completed) to StatusTone.Success
    else -> stringResource(R.string.pgdoc_thumbprint_pending) to StatusTone.Warning
}

@Composable
private fun parentLegalizationStatusPresentation(status: String): Pair<String, StatusTone> = when (status) {
    "completed" -> stringResource(R.string.pgdoc_leg_status_completed) to StatusTone.Success
    "ready_for_pickup" -> stringResource(R.string.pgdoc_leg_status_ready) to StatusTone.Brand
    "verified" -> stringResource(R.string.pgdoc_leg_status_verified) to StatusTone.Info
    "rejected" -> stringResource(R.string.pgdoc_leg_status_rejected) to StatusTone.Danger
    else -> stringResource(R.string.pgdoc_leg_status_submitted) to StatusTone.Warning
}

@Composable
private fun parentLegalizationTypeLabel(type: String, fallback: String): String = when (type) {
    "ijazah" -> stringResource(R.string.pgdoc_type_ijazah)
    "skl" -> stringResource(R.string.pgdoc_type_skl)
    "transkrip" -> stringResource(R.string.pgdoc_type_transkrip)
    else -> fallback.ifBlank { type }
}

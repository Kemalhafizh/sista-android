package com.sultanagung1.sista.ui.discipline

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sultanagung1.sista.core.haptics.rememberHapticFeedbackHelper
import com.sultanagung1.sista.core.ui.R as CoreUiR
import com.sultanagung1.sista.core.ui.component.ButtonVariant
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.FilterChipFlowRow
import com.sultanagung1.sista.core.ui.component.InlineBanner
import com.sultanagung1.sista.core.ui.component.SectionHeader
import com.sultanagung1.sista.core.ui.component.SistaButton
import com.sultanagung1.sista.core.ui.component.SistaCard
import com.sultanagung1.sista.core.ui.component.SistaTopBar
import com.sultanagung1.sista.core.ui.component.SkeletonList
import com.sultanagung1.sista.core.ui.component.StatTile
import com.sultanagung1.sista.core.ui.component.StatusPill
import com.sultanagung1.sista.core.ui.theme.ShellTheme
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.core.ui.theme.tabular
import com.sultanagung1.sista.data.model.DisciplineRecord
import com.sultanagung1.sista.data.model.DisciplineSummary
import com.sultanagung1.sista.data.model.WarningLetterItem
import com.sultanagung1.sista.feature.academic.R
import com.sultanagung1.sista.ui.common.SignaturePad
import com.sultanagung1.sista.ui.common.SignatureStroke
import com.sultanagung1.sista.ui.common.captureSignatureAsBase64Png
import kotlin.math.abs

@Composable
fun DisciplineScreen(
    viewModel: DisciplineViewModel,
    onNavigateBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val haptics = rememberHapticFeedbackHelper()

    var activeSignLetter by remember { mutableStateOf<WarningLetterItem?>(null) }
    val signatureStrokes = remember { mutableStateListOf<SignatureStroke>() }
    var signatureCanvasSize by remember { mutableStateOf(IntSize.Zero) }
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(R.string.disc_sig_saved_snackbar)

    // The dialog stays open until the server confirms, so a failed save
    // doesn't throw away the parent's drawn signature.
    LaunchedEffect(uiState.signatureSuccess) {
        if (uiState.signatureSuccess) {
            haptics.success()
            activeSignLetter = null
            signatureStrokes.clear()
            viewModel.clearSignatureSuccess()
            snackbarHostState.showSnackbar(savedMessage)
        }
    }

    DisciplineContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onSelectChild = { uuid ->
            haptics.tapLight()
            viewModel.selectChild(uuid)
        },
        onSelectTab = { index ->
            haptics.tapLight()
            viewModel.selectTab(index)
        },
        onRetry = viewModel::loadData,
        onOpenSignLetter = { letter ->
            haptics.tapHeavy()
            viewModel.clearSignError()
            activeSignLetter = letter
        },
        onNavigateBack = onNavigateBack,
    )

    // Modal Digital Signature SP Ortu
    if (activeSignLetter != null) {
        val letter = activeSignLetter!!
        SignatureDialog(
            letter = letter,
            studentName = uiState.summary?.student?.name,
            strokes = signatureStrokes,
            isSigning = uiState.isSigning,
            signError = uiState.signError,
            onCanvasSized = { signatureCanvasSize = it },
            onDismiss = {
                if (!uiState.isSigning) {
                    activeSignLetter = null
                    signatureStrokes.clear()
                }
            },
            onConfirm = {
                val base64Signature = captureSignatureAsBase64Png(signatureStrokes, signatureCanvasSize)
                    ?: return@SignatureDialog
                haptics.tapHeavy()
                viewModel.signWarningLetter(letter.id, base64Signature)
            },
        )
    }
}

/** Stateless Discipline screen content for previews and screenshot tests. */
@Composable
fun DisciplineContent(
    uiState: DisciplineUiState,
    onSelectChild: (String) -> Unit,
    onSelectTab: (Int) -> Unit,
    onRetry: () -> Unit,
    onOpenSignLetter: (WarningLetterItem) -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val summary = uiState.summary
    val tabIndices = remember { listOf(0, 1, 2) }
    val tabLabels = listOf(
        stringResource(R.string.disc_tab_handbook),
        stringResource(R.string.disc_tab_history),
        stringResource(R.string.disc_tab_letters),
    )
    val initialLoad = uiState.isLoading && summary == null && !uiState.recordsLoaded && !uiState.lettersLoaded

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.disc_title),
                    subtitle = stringResource(R.string.disc_subtitle),
                    onBack = onNavigateBack,
                    scrollBehavior = scrollBehavior,
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = SistaTheme.colors.background,
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(
                    start = Spacing.screen,
                    end = Spacing.screen,
                    top = Spacing.sm,
                    bottom = Spacing.xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                if (uiState.children.size > 1) {
                    item(key = "children") {
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            Text(
                                text = stringResource(R.string.disc_child_label),
                                style = SistaTheme.typography.labelMedium,
                                color = SistaTheme.colors.onSurfaceVariant,
                            )
                            FilterChipFlowRow(
                                options = uiState.children,
                                selected = uiState.children.firstOrNull { it.uuid == uiState.selectedChildUuid },
                                onSelect = { child -> child?.let { onSelectChild(it.uuid) } },
                                label = { child ->
                                    if (child == null) "" else listOfNotNull(child.name, child.classroom).joinToString(" · ")
                                },
                                contentPadding = PaddingValues(0.dp),
                            )
                        }
                    }
                }

                item(key = "tabs") {
                    FilterChipFlowRow(
                        options = tabIndices,
                        selected = uiState.selectedTab,
                        onSelect = onSelectTab,
                        label = { index -> tabLabels[index] },
                        contentPadding = PaddingValues(0.dp),
                    )
                }

                if (initialLoad) {
                    item(key = "loading") {
                        SkeletonList(rows = 5)
                    }
                } else if (uiState.errorMessage != null && summary == null && uiState.records.isEmpty() && uiState.warningLetters.isEmpty()) {
                    item(key = "error_full") {
                        ErrorState(
                            title = stringResource(R.string.disc_error_title),
                            body = uiState.errorMessage,
                            onRetry = onRetry,
                        )
                    }
                } else {
                    uiState.errorMessage?.let { message ->
                        item(key = "error_banner") {
                            InlineBanner(
                                message = message,
                                tone = StatusTone.Warning,
                                actionLabel = stringResource(CoreUiR.string.core_reload),
                                onAction = onRetry,
                            )
                        }
                    }

                    when (uiState.selectedTab) {
                        0 -> {
                            item(key = "summary_card") {
                                DisciplineSummarySection(
                                    summary = summary,
                                    showStudentIdentity = uiState.children.isNotEmpty(),
                                )
                            }

                            item(key = "rules_header") {
                                SectionHeader(title = stringResource(R.string.disc_rules_header))
                            }

                            item(key = "rules_card") {
                                DisciplineRulesCard(summary = summary)
                            }
                        }

                        1 -> {
                            if (uiState.recordsLoaded && uiState.records.isEmpty()) {
                                item(key = "records_empty") {
                                    EmptyState(
                                        title = stringResource(R.string.disc_records_empty_title),
                                        body = stringResource(R.string.disc_records_empty_body),
                                        icon = Icons.Outlined.CheckCircle,
                                    )
                                }
                            } else {
                                items(uiState.records, key = { it.id }) { record ->
                                    DisciplineRecordCard(record = record)
                                }
                            }
                        }

                        else -> {
                            if (uiState.warningLetters.isEmpty()) {
                                if (uiState.lettersLoaded) {
                                    item(key = "letters_empty") {
                                        EmptyState(
                                            title = stringResource(R.string.disc_letters_empty_title),
                                            body = stringResource(R.string.disc_letters_empty_body),
                                            icon = Icons.Outlined.VerifiedUser,
                                        )
                                    }
                                }
                            } else {
                                items(uiState.warningLetters, key = { it.id }) { letter ->
                                    WarningLetterCard(
                                        letter = letter,
                                        onSign = { onOpenSignLetter(letter) },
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

@Composable
private fun DisciplineSummarySection(
    summary: DisciplineSummary?,
    showStudentIdentity: Boolean,
) {
    val netPoints = summary?.totalPoints ?: 0
    val sortedStages = remember(summary?.thresholds) {
        summary?.thresholds?.entries?.sortedBy { it.value }.orEmpty()
    }
    val firstWarningThreshold = sortedStages.firstOrNull()?.value ?: summary?.nextWarningThreshold ?: 50
    val attentionThreshold = ((firstWarningThreshold * 3) / 5).coerceAtLeast(1)
    val highestStage = sortedStages.lastOrNull()
    val maxStageReached = summary != null && summary.nextWarningLevel == null && netPoints > 0

    val statusTone = when {
        summary == null -> StatusTone.Neutral
        maxStageReached || netPoints >= attentionThreshold -> StatusTone.Danger
        netPoints > 0 -> StatusTone.Warning
        else -> StatusTone.Success
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        SistaCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    Text(
                        text = stringResource(R.string.disc_status_label),
                        style = SistaTheme.typography.labelMedium,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                    if (showStudentIdentity) {
                        summary?.student?.let { student ->
                            Text(
                                text = listOfNotNull(student.name, student.classroom).joinToString(" · "),
                                style = SistaTheme.typography.bodySmall,
                                color = SistaTheme.colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.disc_predicate, summary?.status ?: "–"),
                        style = SistaTheme.typography.titleLarge,
                        color = SistaTheme.colors.onSurface,
                    )
                }

                Spacer(modifier = Modifier.width(Spacing.sm))

                StatusPill(
                    text = summary?.let { stringResource(R.string.disc_balance_pill, it.totalPoints) }
                        ?: stringResource(R.string.disc_balance_empty),
                    tone = statusTone,
                )
            }

            if (sortedStages.isNotEmpty()) {
                val maxCeiling = (highestStage?.value ?: firstWarningThreshold).coerceAtLeast(1)
                val progressFraction = (netPoints.coerceAtLeast(0).toFloat() / maxCeiling.toFloat()).coerceIn(0f, 1f)
                Spacer(modifier = Modifier.height(Spacing.md))
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(SistaTheme.shapes.extraSmall),
                    color = if (netPoints >= firstWarningThreshold) SistaTheme.colors.error else SistaTheme.colors.primary,
                    trackColor = SistaTheme.colors.surfaceContainerHigh,
                    drawStopIndicator = {},
                )
                Spacer(modifier = Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(
                        R.string.disc_thresholds_scale,
                        sortedStages.joinToString(" · ") { "${it.key}: ${it.value}" },
                    ),
                    style = SistaTheme.typography.labelSmall.tabular(),
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            val nextLevel = summary?.nextWarningLevel
            val nextThreshold = summary?.nextWarningThreshold
            val violationSupport = when {
                summary == null -> "–"
                nextLevel != null && nextThreshold != null ->
                    stringResource(R.string.disc_next_sp, nextLevel, nextThreshold)
                highestStage != null ->
                    stringResource(R.string.disc_max_stage_reached, highestStage.key)
                else -> stringResource(R.string.disc_sp3_reached)
            }

            StatTile(
                label = stringResource(R.string.disc_violation_points),
                value = summary?.totalViolationPoints?.toString() ?: "–",
                supporting = violationSupport,
                icon = Icons.Outlined.WarningAmber,
                tone = when {
                    summary == null -> StatusTone.Neutral
                    maxStageReached || netPoints >= attentionThreshold -> StatusTone.Danger
                    else -> StatusTone.Warning
                },
                modifier = Modifier.weight(1f),
            )

            StatTile(
                label = stringResource(R.string.disc_reward_points),
                value = summary?.let { "+${it.totalRewardPoints}" } ?: "–",
                supporting = stringResource(R.string.disc_reward_hint),
                icon = Icons.Outlined.VerifiedUser,
                tone = if (summary != null) StatusTone.Success else StatusTone.Neutral,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DisciplineRulesCard(summary: DisciplineSummary?) {
    SistaCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp),
    ) {
        val rules = summary?.rules.orEmpty()
        when {
            summary == null -> Text(
                text = stringResource(R.string.disc_rules_pending),
                style = SistaTheme.typography.bodyMedium,
                color = SistaTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(Spacing.lg),
            )

            rules.isEmpty() -> Text(
                text = stringResource(R.string.disc_rules_empty),
                style = SistaTheme.typography.bodyMedium,
                color = SistaTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(Spacing.lg),
            )

            else -> rules.forEachIndexed { index, rule ->
                if (index > 0) {
                    HorizontalDivider(color = SistaTheme.colors.outlineVariant)
                }
                val isReward = rule.type == "reward"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = rule.name,
                        style = SistaTheme.typography.bodyMedium,
                        color = SistaTheme.colors.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = Spacing.md),
                    )
                    Text(
                        text = stringResource(
                            if (isReward) R.string.disc_rule_reward_pts else R.string.disc_rule_penalty_pts,
                            rule.points,
                        ),
                        style = SistaTheme.typography.labelLarge.tabular(),
                        color = if (isReward) SistaTheme.extendedColors.success else SistaTheme.colors.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun DisciplineRecordCard(record: DisciplineRecord) {
    val isReward = record.type == "reward"
    val tone = when (record.type) {
        "reward" -> StatusTone.Success
        "penalty" -> StatusTone.Danger
        else -> StatusTone.Neutral
    }
    val badgeText = when (record.type) {
        "reward" -> stringResource(R.string.disc_badge_reward, abs(record.points))
        "penalty" -> stringResource(R.string.disc_badge_penalty, abs(record.points))
        else -> if (record.points > 0) {
            stringResource(R.string.disc_badge_adjustment_pos, record.points)
        } else {
            stringResource(R.string.disc_badge_adjustment, record.points)
        }
    }
    val title = record.categoryName ?: stringResource(
        when (record.type) {
            "reward" -> R.string.disc_fallback_reward
            "penalty" -> R.string.disc_fallback_penalty
            else -> R.string.disc_fallback_adjustment
        },
    )

    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusPill(text = badgeText, tone = tone)
            Text(
                text = record.date.orEmpty(),
                style = SistaTheme.typography.labelSmall.tabular(),
                color = SistaTheme.colors.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(Spacing.sm))

        Text(
            text = title,
            style = SistaTheme.typography.titleMedium,
            color = if (isReward) SistaTheme.extendedColors.success else SistaTheme.colors.onSurface,
        )

        record.description?.takeIf { it.isNotBlank() }?.let { description ->
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = description,
                style = SistaTheme.typography.bodyMedium,
                color = SistaTheme.colors.onSurfaceVariant,
            )
        }

        record.recordedBy?.takeIf { it.isNotBlank() }?.let { recorder ->
            Spacer(modifier = Modifier.height(Spacing.sm))
            Text(
                text = stringResource(R.string.disc_recorded_by, recorder),
                style = SistaTheme.typography.labelSmall,
                color = SistaTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WarningLetterCard(
    letter: WarningLetterItem,
    onSign: () -> Unit,
) {
    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusPill(
                text = letter.level.orEmpty(),
                tone = if (letter.isSigned) StatusTone.Success else StatusTone.Danger,
            )
            StatusPill(
                text = stringResource(
                    if (letter.isSigned) R.string.disc_letter_signed else R.string.disc_letter_pending,
                ),
                tone = if (letter.isSigned) StatusTone.Success else StatusTone.Warning,
            )
        }

        Spacer(modifier = Modifier.height(Spacing.sm))

        Text(
            text = letter.issuedAt?.takeIf { it.isNotBlank() }?.let { issued ->
                stringResource(R.string.disc_letter_issued_threshold, issued, letter.pointThreshold)
            } ?: stringResource(R.string.disc_letter_threshold_only, letter.pointThreshold),
            style = SistaTheme.typography.labelMedium.tabular(),
            color = SistaTheme.colors.onSurfaceVariant,
        )

        if (letter.counselingSessionId != null) {
            Spacer(modifier = Modifier.height(Spacing.xs))
            StatusPill(
                text = stringResource(R.string.disc_letter_counseling_scheduled),
                tone = StatusTone.Info,
            )
        }

        letter.notes?.takeIf { it.isNotBlank() }?.let { notes ->
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = notes,
                style = SistaTheme.typography.bodyMedium,
                color = SistaTheme.colors.onSurface,
            )
        }

        Spacer(modifier = Modifier.height(Spacing.md))

        when {
            letter.isSigned -> Text(
                text = stringResource(R.string.disc_letter_signed_at, letter.signedAt.orEmpty()),
                style = SistaTheme.typography.labelMedium.tabular(),
                color = SistaTheme.extendedColors.success,
            )

            // Only the student's own parent gets the pad; the server rejects anyone else anyway.
            letter.canSign -> SistaButton(
                text = stringResource(R.string.disc_letter_sign_btn),
                onClick = onSign,
                leadingIcon = Icons.Outlined.Draw,
                fullWidth = true,
            )

            else -> Text(
                text = stringResource(R.string.disc_letter_wait_parent),
                style = SistaTheme.typography.bodySmall,
                color = SistaTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SignatureDialog(
    letter: WarningLetterItem,
    studentName: String?,
    strokes: androidx.compose.runtime.snapshots.SnapshotStateList<SignatureStroke>,
    isSigning: Boolean,
    signError: String?,
    onCanvasSized: (IntSize) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    ShellTheme {
        Dialog(onDismissRequest = onDismiss) {
            Surface(
                shape = SistaTheme.shapes.extraLarge,
                color = SistaTheme.colors.surfaceContainerLowest,
                border = androidx.compose.foundation.BorderStroke(1.dp, SistaTheme.colors.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.sm),
            ) {
                Column(modifier = Modifier.padding(Spacing.lg)) {
                    Text(
                        text = stringResource(R.string.disc_sig_title),
                        style = SistaTheme.typography.titleLarge,
                        color = SistaTheme.colors.onSurface,
                    )
                    Spacer(modifier = Modifier.height(Spacing.xxs))
                    Text(
                        text = if (!studentName.isNullOrBlank()) {
                            stringResource(R.string.disc_sig_subtitle_student, letter.level.orEmpty(), studentName)
                        } else {
                            stringResource(R.string.disc_sig_subtitle_only, letter.level.orEmpty())
                        },
                        style = SistaTheme.typography.bodyMedium,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(Spacing.xxs))
                    Text(
                        text = stringResource(R.string.disc_sig_account_note),
                        style = SistaTheme.typography.labelSmall,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(Spacing.md))

                    // Real touch-drawable signature pad (dark-safe ink on crisp container,
                    // rendered to black-on-white bitmap upon submission).
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(SistaTheme.shapes.medium)
                            .background(SistaTheme.colors.surfaceContainerLow)
                            .border(
                                width = 1.dp,
                                color = if (strokes.isEmpty()) SistaTheme.colors.outlineVariant else SistaTheme.colors.primary,
                                shape = SistaTheme.shapes.medium,
                            ),
                    ) {
                        SignaturePad(
                            strokes = strokes,
                            onCanvasSized = onCanvasSized,
                            strokeColor = SistaTheme.colors.onSurface,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (strokes.isEmpty()) {
                            Text(
                                text = stringResource(R.string.disc_sig_hint),
                                style = SistaTheme.typography.labelMedium,
                                color = SistaTheme.colors.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                    }

                    if (strokes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(Spacing.xs))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            SistaButton(
                                text = stringResource(R.string.disc_sig_undo),
                                onClick = { strokes.removeLastOrNull() },
                                variant = ButtonVariant.Text,
                            )
                            SistaButton(
                                text = stringResource(R.string.disc_sig_clear),
                                onClick = { strokes.clear() },
                                variant = ButtonVariant.Text,
                            )
                        }
                    }

                    signError?.let { message ->
                        Spacer(modifier = Modifier.height(Spacing.sm))
                        InlineBanner(
                            message = stringResource(R.string.disc_sig_error, message),
                            tone = StatusTone.Danger,
                        )
                    }

                    Spacer(modifier = Modifier.height(Spacing.md))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        SistaButton(
                            text = stringResource(R.string.disc_sig_cancel),
                            onClick = onDismiss,
                            variant = ButtonVariant.Outlined,
                            enabled = !isSigning,
                            modifier = Modifier.weight(1f),
                        )
                        SistaButton(
                            text = stringResource(R.string.disc_sig_confirm),
                            onClick = onConfirm,
                            enabled = strokes.isNotEmpty() && !isSigning,
                            loading = isSigning,
                            modifier = Modifier.weight(1.4f),
                        )
                    }
                }
            }
        }
    }
}

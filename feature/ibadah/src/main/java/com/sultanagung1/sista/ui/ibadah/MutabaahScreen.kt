package com.sultanagung1.sista.ui.ibadah

import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.ui.R as CoreUiR
import com.sultanagung1.sista.core.ui.component.ButtonVariant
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
import com.sultanagung1.sista.data.model.MutabaahLogItem
import com.sultanagung1.sista.data.model.StoreMutabaahRequest
import com.sultanagung1.sista.feature.ibadah.R

private enum class MutabaahCategory(
    @param:StringRes val labelRes: Int,
    val tone: StatusTone,
) {
    FARDHU(R.string.mutabaah_cat_fardhu, StatusTone.Brand),
    SUNNAH(R.string.mutabaah_cat_sunnah, StatusTone.Warning),
    ADAB(R.string.mutabaah_cat_adab, StatusTone.Info),
}

private enum class PrayerOption(val score: Int, @param:StringRes val labelRes: Int) {
    NONE(0, R.string.mutabaah_prayer_none),
    MUNFARID(1, R.string.mutabaah_prayer_munfarid),
    JAMAAH(2, R.string.mutabaah_prayer_jamaah),
}

private data class MutabaahRow(
    @param:StringRes val labelRes: Int,
    val category: MutabaahCategory,
    val isDone: (MutabaahLogItem) -> Boolean,
)

private val MUTABAAH_ROWS = listOf(
    MutabaahRow(R.string.mutabaah_tahajud, MutabaahCategory.SUNNAH) { it.sholatTahajud },
    MutabaahRow(R.string.mutabaah_subuh, MutabaahCategory.FARDHU) { it.sholatSubuh },
    MutabaahRow(R.string.mutabaah_dhuha, MutabaahCategory.SUNNAH) { it.sholatDhuha },
    MutabaahRow(R.string.mutabaah_dzuhur, MutabaahCategory.FARDHU) { it.sholatDzuhur },
    MutabaahRow(R.string.mutabaah_ashar, MutabaahCategory.FARDHU) { it.sholatAshar },
    MutabaahRow(R.string.mutabaah_maghrib, MutabaahCategory.FARDHU) { it.sholatMaghrib },
    MutabaahRow(R.string.mutabaah_isya, MutabaahCategory.FARDHU) { it.sholatIsya },
    MutabaahRow(R.string.mutabaah_puasa, MutabaahCategory.SUNNAH) { it.puasaSunnah },
    MutabaahRow(R.string.mutabaah_sedekah, MutabaahCategory.ADAB) { it.sedekah },
    MutabaahRow(R.string.mutabaah_dzikir_pagi, MutabaahCategory.ADAB) { it.dzikirPagi },
    MutabaahRow(R.string.mutabaah_dzikir_sore, MutabaahCategory.ADAB) { it.dzikirSore },
)

/**
 * Daily Mutaba'ah Yaumiyah screen backed by GET & POST /api/v1/student/mutabaah.
 */
@Composable
fun MutabaahScreen(
    viewModel: IbadahViewModel,
    onNavigateBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    MutabaahContent(
        uiState = uiState,
        onRetry = viewModel::loadMutabaah,
        onSubmitMutabaah = viewModel::submitMutabaah,
        onDismissSubmitFeedback = viewModel::dismissSubmitFeedback,
        onNavigateBack = onNavigateBack,
    )
}

/** Stateless Mutabaah view for previews and screenshot testing. */
@Composable
fun MutabaahContent(
    uiState: IbadahUiState,
    onRetry: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    onSubmitMutabaah: (StoreMutabaahRequest) -> Unit = {},
    onDismissSubmitFeedback: () -> Unit = {},
) {
    val latest = uiState.latestLog
    val completedCount = latest?.let { log -> MUTABAAH_ROWS.count { it.isDone(log) } } ?: 0
    val totalCount = MUTABAAH_ROWS.size
    var showFormDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.submitSucceeded) {
        if (uiState.submitSucceeded) {
            showFormDialog = false
        }
    }

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.mutabaah_title),
                    subtitle = stringResource(R.string.mutabaah_subtitle),
                    onBack = onNavigateBack,
                    scrollBehavior = scrollBehavior,
                )
            },
            containerColor = SistaTheme.colors.background,
        ) { padding ->
            when {
                uiState.isLoading && uiState.mutabaahLogs.isEmpty() -> {
                    SkeletonList(
                        rows = 5,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(top = Spacing.sm),
                    )
                }

                uiState.errorMessage != null && uiState.mutabaahLogs.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentAlignment = Alignment.Center,
                    ) {
                        ErrorState(
                            title = stringResource(R.string.mutabaah_error_title),
                            body = uiState.errorMessage,
                            onRetry = onRetry,
                        )
                    }
                }

                latest == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(Spacing.screen),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        EmptyState(
                            title = stringResource(R.string.mutabaah_empty_title),
                            body = stringResource(R.string.mutabaah_empty_body),
                            icon = Icons.Outlined.Mosque,
                        )
                        Spacer(modifier = Modifier.height(Spacing.md))
                        SistaButton(
                            text = stringResource(R.string.mutabaah_record_today_btn),
                            onClick = { showFormDialog = true },
                            leadingIcon = Icons.Outlined.EditNote,
                            loading = uiState.isSubmitting,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        contentPadding = PaddingValues(
                            start = Spacing.screen,
                            end = Spacing.screen,
                            top = Spacing.sm,
                            bottom = Spacing.xxl,
                        ),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        if (uiState.submitSucceeded) {
                            item(key = "submit_success") {
                                InlineBanner(
                                    message = stringResource(R.string.mutabaah_saved_banner),
                                    tone = StatusTone.Success,
                                    actionLabel = stringResource(CoreUiR.string.core_close),
                                    onAction = onDismissSubmitFeedback,
                                )
                            }
                        }

                        uiState.submitErrorMessage?.let { submitErr ->
                            item(key = "submit_error") {
                                InlineBanner(
                                    message = submitErr,
                                    tone = StatusTone.Danger,
                                    actionLabel = stringResource(CoreUiR.string.core_close),
                                    onAction = onDismissSubmitFeedback,
                                )
                            }
                        }

                        uiState.errorMessage?.let { error ->
                            item(key = "banner") {
                                InlineBanner(
                                    message = error,
                                    tone = StatusTone.Warning,
                                    actionLabel = stringResource(CoreUiR.string.core_reload),
                                    onAction = onRetry,
                                )
                            }
                        }

                        item(key = "summary") {
                            MutabaahSummaryCard(
                                log = latest,
                                completedCount = completedCount,
                                totalCount = totalCount,
                            )
                        }

                        item(key = "record_action") {
                            SistaButton(
                                text = stringResource(R.string.mutabaah_record_today_btn),
                                onClick = { showFormDialog = true },
                                leadingIcon = Icons.Outlined.EditNote,
                                variant = ButtonVariant.Secondary,
                                loading = uiState.isSubmitting,
                                fullWidth = true,
                            )
                        }

                        latest.catatanHarian?.takeIf { it.isNotBlank() }?.let { note ->
                            item(key = "teacher_note") {
                                SistaCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = stringResource(R.string.mutabaah_teacher_note),
                                        style = SistaTheme.typography.labelLarge,
                                        color = SistaTheme.colors.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(Spacing.xs))
                                    Text(
                                        text = note,
                                        style = SistaTheme.typography.bodyMedium,
                                        color = SistaTheme.colors.onSurface,
                                    )
                                }
                            }
                        }

                        item(key = "header") {
                            SectionHeader(title = stringResource(R.string.mutabaah_practices_header))
                        }

                        item(key = "checklist") {
                            SistaCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                MUTABAAH_ROWS.forEachIndexed { index, row ->
                                    if (index > 0) {
                                        HorizontalDivider(color = SistaTheme.colors.outlineVariant)
                                    }
                                    MutabaahPracticeRow(
                                        label = stringResource(row.labelRes),
                                        categoryLabel = stringResource(row.category.labelRes),
                                        categoryTone = row.category.tone,
                                        done = row.isDone(latest),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showFormDialog) {
                MutabaahEntryDialog(
                    initial = latest,
                    submitting = uiState.isSubmitting,
                    onSubmit = onSubmitMutabaah,
                    onDismiss = { if (!uiState.isSubmitting) showFormDialog = false },
                )
            }
        }
    }
}

@Composable
private fun MutabaahEntryDialog(
    initial: MutabaahLogItem?,
    submitting: Boolean,
    onSubmit: (StoreMutabaahRequest) -> Unit,
    onDismiss: () -> Unit,
) {
    var subuh by remember { mutableIntStateOf(if (initial?.sholatSubuh == true) 2 else 0) }
    var dzuhur by remember { mutableIntStateOf(if (initial?.sholatDzuhur == true) 2 else 0) }
    var ashar by remember { mutableIntStateOf(if (initial?.sholatAshar == true) 2 else 0) }
    var maghrib by remember { mutableIntStateOf(if (initial?.sholatMaghrib == true) 2 else 0) }
    var isya by remember { mutableIntStateOf(if (initial?.sholatIsya == true) 2 else 0) }
    var dhuha by remember { mutableStateOf(initial?.sholatDhuha == true) }
    var tahajud by remember { mutableStateOf(initial?.sholatTahajud == true) }
    var puasa by remember { mutableStateOf(initial?.puasaSunnah == true) }
    var sedekah by remember { mutableStateOf(initial?.sedekah == true) }
    var dzikirPagi by remember { mutableStateOf(initial?.dzikirPagi == true) }
    var dzikirSore by remember { mutableStateOf(initial?.dzikirSore == true) }
    var tadarusText by remember { mutableStateOf((initial?.tadarusPages ?: 0).toString()) }
    var dailyNote by remember { mutableStateOf(initial?.catatanHarian.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.mutabaah_sheet_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                FardhuPrayerPicker(R.string.mutabaah_subuh, subuh) { subuh = it }
                FardhuPrayerPicker(R.string.mutabaah_dzuhur, dzuhur) { dzuhur = it }
                FardhuPrayerPicker(R.string.mutabaah_ashar, ashar) { ashar = it }
                FardhuPrayerPicker(R.string.mutabaah_maghrib, maghrib) { maghrib = it }
                FardhuPrayerPicker(R.string.mutabaah_isya, isya) { isya = it }

                HorizontalDivider(color = SistaTheme.colors.outlineVariant)

                SunnahToggleRow(R.string.mutabaah_dhuha, dhuha) { dhuha = it }
                SunnahToggleRow(R.string.mutabaah_tahajud, tahajud) { tahajud = it }
                SunnahToggleRow(R.string.mutabaah_puasa, puasa) { puasa = it }
                SunnahToggleRow(R.string.mutabaah_sedekah, sedekah) { sedekah = it }
                SunnahToggleRow(R.string.mutabaah_dzikir_pagi, dzikirPagi) { dzikirPagi = it }
                SunnahToggleRow(R.string.mutabaah_dzikir_sore, dzikirSore) { dzikirSore = it }

                SistaTextField(
                    value = tadarusText,
                    onValueChange = { raw -> tadarusText = raw.filter(Char::isDigit).take(3) },
                    label = stringResource(R.string.mutabaah_tadarus_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                SistaTextField(
                    value = dailyNote,
                    onValueChange = { dailyNote = it.take(500) },
                    label = stringResource(R.string.mutabaah_daily_note_label),
                    singleLine = false,
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !submitting,
                onClick = {
                    onSubmit(
                        StoreMutabaahRequest(
                            sholatSubuh = subuh,
                            sholatDzuhur = dzuhur,
                            sholatAshar = ashar,
                            sholatMaghrib = maghrib,
                            sholatIsya = isya,
                            sholatDhuha = if (dhuha) 1 else 0,
                            sholatTahajud = if (tahajud) 1 else 0,
                            tadarusPages = tadarusText.toIntOrNull() ?: 0,
                            puasaSunnah = puasa,
                            sedekah = sedekah,
                            dzikirPagi = dzikirPagi,
                            dzikirSore = dzikirSore,
                            catatanHarian = dailyNote.trim().ifBlank { null },
                        )
                    )
                },
            ) {
                Text(text = stringResource(R.string.mutabaah_save_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitting) {
                Text(text = stringResource(R.string.mutabaah_cancel_btn))
            }
        },
    )
}

@Composable
private fun FardhuPrayerPicker(
    @StringRes labelRes: Int,
    selectedScore: Int,
    onSelect: (Int) -> Unit,
) {
    val selectedOption = PrayerOption.entries.firstOrNull { it.score == selectedScore } ?: PrayerOption.NONE
    val optionLabels = PrayerOption.entries.associateWith { stringResource(it.labelRes) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        Text(
            text = stringResource(labelRes),
            style = SistaTheme.typography.labelMedium,
            color = SistaTheme.colors.onSurface,
        )
        FilterChipFlowRow(
            options = PrayerOption.entries,
            selected = selectedOption,
            onSelect = { onSelect(it.score) },
            label = { optionLabels[it].orEmpty() },
            contentPadding = PaddingValues(),
        )
    }
}

@Composable
private fun SunnahToggleRow(
    @StringRes labelRes: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(labelRes),
            style = SistaTheme.typography.bodyMedium,
            color = SistaTheme.colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun MutabaahSummaryCard(
    log: MutabaahLogItem,
    completedCount: Int,
    totalCount: Int,
) {
    val ratio = if (totalCount > 0) (completedCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f
    SistaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mosque,
                    contentDescription = null,
                    tint = SistaTheme.colors.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.mutabaah_latest),
                    style = SistaTheme.typography.labelMedium,
                    color = SistaTheme.colors.primary,
                )
            }
            Text(
                text = log.date,
                style = SistaTheme.typography.labelMedium.tabular(),
                color = SistaTheme.colors.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(Spacing.sm))

        Text(
            text = stringResource(R.string.mutabaah_progress, completedCount, totalCount),
            style = SistaTheme.typography.headlineSmall.tabular(),
            color = SistaTheme.colors.onSurface,
        )

        Spacer(modifier = Modifier.height(Spacing.sm))

        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(SistaTheme.shapes.extraSmall),
            color = SistaTheme.colors.primary,
            trackColor = SistaTheme.colors.surfaceContainerHigh,
            drawStopIndicator = {},
        )

        if (log.tadarusPages > 0) {
            Spacer(modifier = Modifier.height(Spacing.md))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                    contentDescription = null,
                    tint = SistaTheme.colors.tertiary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.mutabaah_tadarus, log.tadarusPages),
                    style = SistaTheme.typography.bodyMedium.tabular(),
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MutabaahPracticeRow(
    label: String,
    categoryLabel: String,
    categoryTone: StatusTone,
    done: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    if (done) SistaTheme.colors.primaryContainer
                    else SistaTheme.colors.surfaceContainer,
                )
                .border(
                    width = 1.dp,
                    color = if (done) SistaTheme.colors.primary.copy(alpha = 0.25f) else SistaTheme.colors.outlineVariant,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (done) Icons.Outlined.Check else Icons.Outlined.Remove,
                contentDescription = null,
                tint = if (done) SistaTheme.colors.onPrimaryContainer else SistaTheme.colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }

        Text(
            text = label,
            style = SistaTheme.typography.bodyLarge.copy(
                fontWeight = if (done) FontWeight.Medium else FontWeight.Normal,
            ),
            color = if (done) SistaTheme.colors.onSurface else SistaTheme.colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        StatusPill(text = categoryLabel, tone = categoryTone)
    }
}

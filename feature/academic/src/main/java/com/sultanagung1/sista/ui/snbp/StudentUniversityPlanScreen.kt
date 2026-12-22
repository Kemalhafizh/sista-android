package com.sultanagung1.sista.ui.snbp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.sultanagung1.sista.core.designsystem.SulaonePullToRefreshBox
import com.sultanagung1.sista.core.ui.component.CardVariant
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.FilterChipFlowRow
import com.sultanagung1.sista.core.ui.component.InlineBanner
import com.sultanagung1.sista.core.ui.component.SectionHeader
import com.sultanagung1.sista.core.ui.component.SistaButton
import com.sultanagung1.sista.core.ui.component.SistaCard
import com.sultanagung1.sista.core.ui.component.SistaTextField
import com.sultanagung1.sista.core.ui.component.SistaTopBar
import com.sultanagung1.sista.core.ui.component.SkeletonList
import com.sultanagung1.sista.core.ui.theme.ShellTheme
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.feature.academic.R

@Composable
fun StudentUniversityPlanScreen(
    viewModel: StudentUniversityPlanViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var refreshRequested by remember { mutableStateOf(false) }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) refreshRequested = false
    }

    StudentUniversityPlanContent(
        state = state,
        refreshing = refreshRequested && state.isLoading,
        onRefresh = {
            refreshRequested = true
            viewModel.load()
        },
        onSavePlan = viewModel::savePlan,
        onDismissBanner = viewModel::dismissBanner,
        onNavigateBack = onNavigateBack,
    )
}

@Composable
fun StudentUniversityPlanContent(
    state: StudentUniversityPlanUiState,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onSavePlan: (
        pathway: String,
        firstChoiceUniversity: String,
        firstChoiceMajor: String,
        secondChoiceUniversity: String?,
        secondChoiceMajor: String?,
        latestTryoutScore: Double?,
        admissionStatus: String,
        acceptedUniversity: String?,
        acceptedMajor: String?,
    ) -> Unit,
    onDismissBanner: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    var initialized by rememberSaveable { mutableStateOf(false) }
    var pathway by rememberSaveable { mutableStateOf("snbp") }
    var firstUni by rememberSaveable { mutableStateOf("") }
    var firstMajor by rememberSaveable { mutableStateOf("") }
    var secondUni by rememberSaveable { mutableStateOf("") }
    var secondMajor by rememberSaveable { mutableStateOf("") }
    var tryoutText by rememberSaveable { mutableStateOf("") }
    var admissionStatus by rememberSaveable { mutableStateOf("planning") }
    var acceptedUni by rememberSaveable { mutableStateOf("") }
    var acceptedMajor by rememberSaveable { mutableStateOf("") }

    val loadedPlan = state.plan
    LaunchedEffect(loadedPlan) {
        if (loadedPlan != null && !initialized) {
            pathway = loadedPlan.pathway.ifBlank { "snbp" }
            firstUni = loadedPlan.firstChoiceUniversity
            firstMajor = loadedPlan.firstChoiceMajor
            secondUni = loadedPlan.secondChoiceUniversity.orEmpty()
            secondMajor = loadedPlan.secondChoiceMajor.orEmpty()
            tryoutText = loadedPlan.latestTryoutScore?.toString().orEmpty()
            admissionStatus = loadedPlan.admissionStatus.ifBlank { "planning" }
            acceptedUni = loadedPlan.acceptedUniversity.orEmpty()
            acceptedMajor = loadedPlan.acceptedMajor.orEmpty()
            initialized = true
        }
    }

    val pathwayLabels = rememberPathwayLabelMap()
    val admissionLabels = rememberAdmissionStatusLabelMap()
    val acceptedValid = StudentUniversityPlanViewModel.isAcceptedUniversityValid(admissionStatus, acceptedUni)
    val canSave = firstUni.isNotBlank() && firstMajor.isNotBlank() && acceptedValid && !state.isSaving

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.snbp_student_plan_title),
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
                        .testTag("student_university_plan_form"),
                    contentPadding = PaddingValues(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.sm,
                        bottom = Spacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    state.feedback?.let { fb ->
                        item(key = "plan_feedback") {
                            val msg = when (fb) {
                                StudentUniversityPlanFeedback.Saved -> stringResource(R.string.snbp_fb_student_plan_saved)
                            }
                            InlineBanner(
                                message = msg,
                                tone = StatusTone.Success,
                                onDismiss = onDismissBanner,
                            )
                        }
                    }

                    state.saveErrorMessage?.let { err ->
                        item(key = "save_error") {
                            InlineBanner(
                                message = err,
                                tone = StatusTone.Danger,
                                onDismiss = onDismissBanner,
                            )
                        }
                    }

                    when {
                        state.isLoading && loadedPlan == null && state.errorMessage == null -> {
                            item(key = "loading") { SkeletonList(rows = 4) }
                        }
                        state.errorMessage != null && loadedPlan == null -> {
                            item(key = "load_error") {
                                ErrorState(
                                    title = stringResource(R.string.snbp_plans_error_title),
                                    body = state.errorMessage,
                                    onRetry = onRefresh,
                                )
                            }
                        }
                        else -> {
                            val existingNotes = loadedPlan?.counselorNotes?.takeIf { it.isNotBlank() }
                            if (existingNotes != null) {
                                item(key = "counselor_notes_card") {
                                    SistaCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        variant = CardVariant.Highlighted,
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                                            Text(
                                                text = stringResource(R.string.snbp_counselor_notes_readonly_title),
                                                style = SistaTheme.typography.titleSmall,
                                            )
                                            Text(
                                                text = existingNotes,
                                                style = SistaTheme.typography.bodySmall,
                                                color = SistaTheme.colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "pathway_section") {
                                SectionHeader(title = stringResource(R.string.snbp_pathway_section))
                            }

                            item(key = "pathway_chips") {
                                FilterChipFlowRow(
                                    options = SnbpBoardViewModel.VALID_PATHWAYS,
                                    selected = pathway,
                                    onSelect = { pathway = it },
                                    label = { pathwayLabels[it].orEmpty() },
                                )
                            }

                            item(key = "choices_card") {
                                SistaCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                        SistaTextField(
                                            value = firstUni,
                                            onValueChange = { firstUni = it },
                                            label = stringResource(R.string.snbp_first_uni_label),
                                        )
                                        SistaTextField(
                                            value = firstMajor,
                                            onValueChange = { firstMajor = it },
                                            label = stringResource(R.string.snbp_first_major_label),
                                        )
                                        SistaTextField(
                                            value = secondUni,
                                            onValueChange = { secondUni = it },
                                            label = stringResource(R.string.snbp_second_uni_label),
                                        )
                                        SistaTextField(
                                            value = secondMajor,
                                            onValueChange = { secondMajor = it },
                                            label = stringResource(R.string.snbp_second_major_label),
                                        )
                                        SistaTextField(
                                            value = tryoutText,
                                            onValueChange = { tryoutText = it },
                                            label = stringResource(R.string.snbp_tryout_score_label),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        )
                                    }
                                }
                            }

                            item(key = "admission_section") {
                                SectionHeader(title = stringResource(R.string.snbp_admission_section))
                            }

                            item(key = "admission_chips") {
                                FilterChipFlowRow(
                                    options = SnbpBoardViewModel.VALID_ADMISSION_STATUSES,
                                    selected = admissionStatus,
                                    onSelect = { admissionStatus = it },
                                    label = { admissionLabels[it].orEmpty() },
                                )
                            }

                            if (admissionStatus == "accepted") {
                                item(key = "accepted_fields") {
                                    SistaCard(modifier = Modifier.fillMaxWidth()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                            SistaTextField(
                                                value = acceptedUni,
                                                onValueChange = { acceptedUni = it },
                                                label = stringResource(R.string.snbp_accepted_uni_label),
                                            )
                                            SistaTextField(
                                                value = acceptedMajor,
                                                onValueChange = { acceptedMajor = it },
                                                label = stringResource(R.string.snbp_accepted_major_label),
                                            )
                                            if (!acceptedValid) {
                                                InlineBanner(
                                                    message = stringResource(R.string.snbp_accepted_uni_required_hint),
                                                    tone = StatusTone.Warning,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "submit_btn") {
                                SistaButton(
                                    text = stringResource(R.string.snbp_save_plan_btn),
                                    onClick = {
                                        onSavePlan(
                                            pathway,
                                            firstUni,
                                            firstMajor,
                                            secondUni,
                                            secondMajor,
                                            tryoutText.replace(',', '.').toDoubleOrNull(),
                                            admissionStatus,
                                            acceptedUni,
                                            acceptedMajor,
                                        )
                                    },
                                    enabled = canSave,
                                    loading = state.isSaving,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

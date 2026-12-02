package com.sultanagung1.sista.ui.academic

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.designsystem.Emerald100
import com.sultanagung1.sista.core.designsystem.Emerald200
import com.sultanagung1.sista.core.designsystem.Emerald50
import com.sultanagung1.sista.core.designsystem.Emerald700
import com.sultanagung1.sista.core.designsystem.Emerald800
import com.sultanagung1.sista.core.designsystem.Emerald900
import com.sultanagung1.sista.core.designsystem.Gold100
import com.sultanagung1.sista.core.designsystem.Gold400
import com.sultanagung1.sista.core.designsystem.Gold800
import com.sultanagung1.sista.core.designsystem.Slate600
import com.sultanagung1.sista.core.designsystem.SulaoneCard
import com.sultanagung1.sista.core.designsystem.SulaoneTopBar
import com.sultanagung1.sista.core.ui.R as CoreUiR
import com.sultanagung1.sista.core.ui.component.ButtonVariant
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.InlineBanner
import com.sultanagung1.sista.core.ui.component.PrivateDocumentPreviewDialog
import com.sultanagung1.sista.core.ui.component.SistaButton
import com.sultanagung1.sista.core.ui.theme.ShellTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.data.model.RaporCharacterItem
import com.sultanagung1.sista.data.model.RaporEntryItem
import com.sultanagung1.sista.feature.academic.R

@Composable
fun RaporDetailScreen(
    viewModel: RaporViewModel,
    childId: Long? = null,
    onNavigateBack: () -> Unit,
    onNavigateToPdfViewer: (String, String) -> Unit = { _, _ -> },
    onNavigateToP5Report: (() -> Unit)? = null,
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(childId) {
        viewModel.fetchRapor(childId)
    }

    ShellTheme {
        Scaffold(
            topBar = {
                SulaoneTopBar(
                    title = stringResource(R.string.rapor_screen_title),
                    onNavigateBack = onNavigateBack,
                    actions = {
                        val pdfStatus = uiState.raporData?.pdfStatus
                        if (pdfStatus?.isOfficial == true) {
                            Surface(
                                color = Emerald700.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.rapor_official_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Emerald700,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        val filePath = pdfStatus?.filePath
                        if (pdfStatus?.isReady == true && !filePath.isNullOrBlank()) {
                            val studentName = uiState.raporData?.student?.name
                                ?: stringResource(R.string.rapor_student_fallback)
                            val pdfTitle = stringResource(R.string.rapor_pdf_title_format, studentName)
                            IconButton(
                                onClick = {
                                    if (filePath.startsWith("http://", ignoreCase = true) ||
                                        filePath.startsWith("https://", ignoreCase = true)
                                    ) {
                                        viewModel.downloadOfficialPdf(filePath)
                                    } else {
                                        onNavigateToPdfViewer(filePath, pdfTitle)
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = stringResource(R.string.rapor_open_pdf_cd),
                                    tint = Emerald700,
                                )
                            }
                        }
                    },
                )
            },
        ) { paddingValues ->
            when {
                uiState.isLoading && uiState.raporData == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = Emerald700)
                    }
                }
                uiState.errorMessage != null && uiState.raporData == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentAlignment = Alignment.Center,
                    ) {
                        ErrorState(
                            title = stringResource(R.string.rapor_error_title),
                            body = uiState.errorMessage.orEmpty(),
                            onRetry = { viewModel.fetchRapor(childId) },
                        )
                    }
                }
                uiState.raporData == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyState(
                            title = stringResource(R.string.rapor_empty_title),
                            body = stringResource(R.string.rapor_empty_body),
                            icon = Icons.Outlined.Description,
                        )
                    }
                }
                else -> {
                    val data = uiState.raporData!!
                    val pdfStatus = data.pdfStatus

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        uiState.verification?.let { verified ->
                            item(key = "verification_banner") {
                                InlineBanner(
                                    message = stringResource(
                                        R.string.rapor_verified_banner,
                                        verified.semester?.takeIf { it.isNotBlank() } ?: "-",
                                        verified.generatedAt?.take(10) ?: "-",
                                    ),
                                    tone = StatusTone.Success,
                                    actionLabel = stringResource(CoreUiR.string.core_close),
                                    onAction = viewModel::dismissVerification,
                                )
                            }
                        }

                        uiState.errorMessage?.let { error ->
                            item(key = "inline_error") {
                                InlineBanner(
                                    message = error,
                                    tone = StatusTone.Warning,
                                )
                            }
                        }

                        item(key = "header_card") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Emerald800),
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = data.student.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.rapor_student_meta_format,
                                                    data.student.nisn ?: "-",
                                                    data.student.className ?: "-",
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Emerald100,
                                            )
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = Emerald700,
                                        ) {
                                            Box(
                                                modifier = Modifier.size(54.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = data.academicSummary.predikatUmum,
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Gold400,
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))
                                    HorizontalDivider(color = Emerald700.copy(alpha = 0.5f))
                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column {
                                            Text(
                                                text = stringResource(R.string.rapor_avg_score_label),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Emerald200,
                                            )
                                            Text(
                                                text = data.academicSummary.averageScore.toString(),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = stringResource(R.string.rapor_subjects_label),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Emerald200,
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.rapor_subjects_count_format,
                                                    data.academicSummary.totalSubjects,
                                                ),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if ((pdfStatus.isReady && !pdfStatus.filePath.isNullOrBlank()) ||
                            !pdfStatus.sha256Hash.isNullOrBlank() ||
                            onNavigateToP5Report != null
                        ) {
                            item(key = "rapor_actions") {
                                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                    ) {
                                        val filePath = pdfStatus.filePath
                                        if (pdfStatus.isReady && !filePath.isNullOrBlank()) {
                                            val pdfTitle = stringResource(R.string.rapor_pdf_title_format, data.student.name)
                                            SistaButton(
                                                text = stringResource(R.string.rapor_download_official_btn),
                                                onClick = {
                                                    if (filePath.startsWith("http://", ignoreCase = true) ||
                                                        filePath.startsWith("https://", ignoreCase = true)
                                                    ) {
                                                        viewModel.downloadOfficialPdf(filePath)
                                                    } else {
                                                        onNavigateToPdfViewer(filePath, pdfTitle)
                                                    }
                                                },
                                                leadingIcon = Icons.Outlined.Description,
                                                loading = uiState.isDownloadingPdf,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        val hash = pdfStatus.sha256Hash
                                        if (!hash.isNullOrBlank()) {
                                            SistaButton(
                                                text = stringResource(R.string.rapor_verify_hash_btn),
                                                onClick = { viewModel.verifyCertificate(hash) },
                                                variant = ButtonVariant.Outlined,
                                                leadingIcon = Icons.Outlined.VerifiedUser,
                                                loading = uiState.isVerifyingHash,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                    if (onNavigateToP5Report != null) {
                                        SistaButton(
                                            text = stringResource(R.string.rapor_open_p5_btn),
                                            onClick = onNavigateToP5Report,
                                            variant = ButtonVariant.Secondary,
                                            leadingIcon = Icons.Outlined.WorkspacePremium,
                                            fullWidth = true,
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "entries_header") {
                            Text(
                                text = stringResource(R.string.rapor_entries_section_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Emerald900,
                            )
                        }

                        items(data.entries) { entry ->
                            RaporEntryCard(entry = entry)
                        }

                        if (data.characters.isNotEmpty()) {
                            item(key = "characters_header") {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.rapor_character_section_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Emerald900,
                                )
                            }

                            items(data.characters) { character ->
                                RaporCharacterCard(character = character)
                            }
                        }

                        item(key = "bottom_spacer") {
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }

            uiState.previewDocument?.let { doc ->
                PrivateDocumentPreviewDialog(
                    title = stringResource(R.string.rapor_screen_title),
                    fileName = doc.fileName,
                    isPdf = doc.isPdf,
                    bytes = doc.bytes,
                    onDismiss = viewModel::dismissPreview,
                )
            }
        }
    }
}

@Composable
private fun RaporEntryCard(entry: RaporEntryItem) {
    SulaoneCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = entry.subjectName ?: stringResource(R.string.rapor_subjects_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            val badgeText = entry.predikat?.takeIf { it.isNotBlank() }
                ?.let { "${entry.score.toInt()} ($it)" }
                ?: entry.score.toInt().toString()
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = when (entry.predikat) {
                    "A" -> Emerald100
                    "B" -> Emerald50
                    else -> Gold100
                },
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = when (entry.predikat) {
                        "A" -> Emerald900
                        "B" -> Emerald700
                        else -> Gold800
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        val capaian = entry.capaianKompetensi
        if (!capaian.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.rapor_competency_label),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Emerald700,
            )
            Text(
                text = capaian,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val catatan = entry.catatanGuru
        if (!catatan.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.rapor_teacher_note_format, catatan),
                style = MaterialTheme.typography.labelSmall,
                color = Slate600,
            )
        }
    }
}

@Composable
private fun RaporCharacterCard(character: RaporCharacterItem) {
    SulaoneCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = character.dimension,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Emerald100,
            ) {
                Text(
                    text = character.grade,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Emerald800,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
        val description = character.description
        if (!description.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

package com.sultanagung1.sista.core.ui.component

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sultanagung1.sista.core.ui.R
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Full-screen preview dialog for private documents (JPEG, PNG, or PDF) already fetched
 * over an authenticated HTTP call so raw storage URLs never leak without a Bearer token.
 */
@Composable
fun PrivateDocumentPreviewDialog(
    title: String,
    fileName: String,
    isPdf: Boolean,
    bytes: ByteArray,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var pages by remember(bytes) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var decoding by remember(bytes) { mutableStateOf(true) }
    var decodeFailed by remember(bytes) { mutableStateOf(false) }

    LaunchedEffect(bytes, isPdf) {
        decoding = true
        decodeFailed = false
        val rendered = withContext(Dispatchers.IO) {
            runCatching {
                if (isPdf) {
                    val tempFile = File.createTempFile("sista_doc_", ".pdf", context.cacheDir)
                    try {
                        tempFile.writeBytes(bytes)
                        ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                            PdfRenderer(pfd).use { renderer ->
                                (0 until renderer.pageCount).map { pageIndex ->
                                    renderer.openPage(pageIndex).use { page ->
                                        val scale = 2
                                        val bmp = Bitmap.createBitmap(
                                            (page.width * scale).coerceAtLeast(1),
                                            (page.height * scale).coerceAtLeast(1),
                                            Bitmap.Config.ARGB_8888,
                                        )
                                        bmp.eraseColor(-1)
                                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                        bmp
                                    }
                                }
                            }
                        }
                    } finally {
                        tempFile.delete()
                    }
                } else {
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bitmap != null) listOf(bitmap) else emptyList()
                }
            }.getOrElse { emptyList() }
        }
        pages = rendered
        decodeFailed = rendered.isEmpty()
        decoding = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Scaffold(
            topBar = {
                SistaTopBar(
                    title = title,
                    subtitle = fileName,
                    onBack = onDismiss,
                )
            },
            containerColor = SistaTheme.colors.background,
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    decoding -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = SistaTheme.colors.primary)
                        Spacer(Modifier.height(Spacing.md))
                        Text(
                            text = stringResource(R.string.core_loading),
                            style = SistaTheme.typography.bodyMedium,
                            color = SistaTheme.colors.onSurfaceVariant,
                        )
                    }
                    decodeFailed -> InlineBanner(
                        message = stringResource(R.string.core_document_render_failed),
                        tone = StatusTone.Danger,
                        modifier = Modifier.padding(Spacing.screen),
                    )
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(Spacing.screen),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        items(pages) { page ->
                            Image(
                                bitmap = page.asImageBitmap(),
                                contentDescription = fileName,
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(SistaTheme.shapes.medium)
                                    .background(SistaTheme.colors.surfaceContainerLowest)
                                    .border(1.dp, SistaTheme.colors.outlineVariant, SistaTheme.shapes.medium),
                            )
                        }
                    }
                }
            }
        }
    }
}

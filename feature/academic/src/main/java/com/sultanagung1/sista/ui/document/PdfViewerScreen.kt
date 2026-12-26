package com.sultanagung1.sista.ui.document

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.Environment
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.designsystem.*
import com.sultanagung1.sista.core.network.BuildConfig as NetworkBuildConfig
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.feature.academic.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Renders a real PDF (downloaded to app cache, paged via Android's built-in
 * PdfRenderer - no external library needed) instead of a static mockup of one
 * specific student's report card. Remote [fileUrl] values are restricted by
 * [PdfDocumentUrlPolicy] to HTTPS (or debug loopback), and local file:// URIs
 * are restricted strictly to app-owned download/cache PDFs.
 */
private sealed interface PdfViewerError {
    data object MissingUrl : PdfViewerError
    data object BlockedUrl : PdfViewerError
    data class LoadFailed(val detail: String?) : PdfViewerError
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    fileUrl: String,
    documentTitle: String,
    sizeBytes: Long,
    onNavigateBack: () -> Unit,
    onDownloadPdf: () -> Unit = {}
) {
    val context = LocalContext.current
    var pageBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorState by remember { mutableStateOf<PdfViewerError?>(null) }
    var isDownloaded by remember { mutableStateOf(false) }
    val isLocalFile = remember(fileUrl) { fileUrl.trim().startsWith("file://", ignoreCase = true) }

    LaunchedEffect(fileUrl) {
        isLoading = true
        errorState = null
        if (fileUrl.isBlank()) {
            isLoading = false
            errorState = PdfViewerError.MissingUrl
            return@LaunchedEffect
        }
        try {
            val bitmaps = withContext(Dispatchers.IO) {
                val allowedLocalDirs = listOfNotNull(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                    context.cacheDir,
                )
                val targetFile: File = if (isLocalFile) {
                    val local = PdfDocumentUrlPolicy.validateLocalDownloadFile(fileUrl, allowedLocalDirs)
                        ?: throw SecurityException("Blocked disallowed local PDF path")
                    PdfDocumentUrlPolicy.assertValidPdfHeader(local)
                    local
                } else {
                    val allowDebugLoopback = NetworkBuildConfig.DEBUG
                    PdfDocumentUrlPolicy.validateRemoteUrl(fileUrl, allowDebugLoopback)
                        ?: throw SecurityException("Blocked disallowed PDF URL scheme or host")
                    val sessionManager = SessionManager(context.applicationContext)
                    val activeToken = sessionManager.authTokenFlow.firstOrNull()
                    val activeUserId = sessionManager.userIdFlow.firstOrNull()
                        ?: sessionManager.userIdentifierFlow.firstOrNull()
                    val cacheFile = PdfDocumentUrlPolicy.buildScopedPreviewCacheFile(
                        cacheDir = context.cacheDir,
                        userScope = activeUserId,
                        rawUrl = fileUrl,
                    )
                    if (!cacheFile.exists() || cacheFile.length() == 0L) {
                        PdfDocumentUrlPolicy.downloadValidatedPdf(
                            rawUrl = fileUrl,
                            destinationFile = cacheFile,
                            allowDebugLoopback = allowDebugLoopback,
                            authToken = activeToken,
                        )
                    } else {
                        PdfDocumentUrlPolicy.assertValidPdfHeader(cacheFile)
                    }
                    cacheFile
                }

                ParcelFileDescriptor.open(targetFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        (0 until renderer.pageCount).map { index ->
                            renderer.openPage(index).use { page ->
                                val bitmap = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                                bitmap.eraseColor(android.graphics.Color.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmap
                            }
                        }
                    }
                }
            }
            pageBitmaps = bitmaps
            isLoading = false
        } catch (_: SecurityException) {
            isLoading = false
            errorState = PdfViewerError.BlockedUrl
        } catch (e: Exception) {
            isLoading = false
            errorState = PdfViewerError.LoadFailed(e.localizedMessage)
        }
    }

    Scaffold(
        topBar = {
            SulaoneTopBar(
                title = stringResource(R.string.pdf_viewer_title),
                subtitle = documentTitle,
                onNavigateBack = onNavigateBack
            )
        },
        bottomBar = {
            Surface(tonalElevation = 8.dp, shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (sizeBytes > 0) "${"%.1f".format(sizeBytes / 1_000_000.0)} MB" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!isLocalFile) {
                        Button(
                            onClick = {
                                isDownloaded = true
                                onDownloadPdf()
                            },
                            enabled = errorState == null && !isLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = if (isDownloaded) Emerald700 else Gold600),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Default.CheckCircle else Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (isDownloaded) R.string.pdf_viewer_downloaded_btn
                                    else R.string.pdf_viewer_download_btn
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier.fillMaxSize().padding(paddingValues).background(Slate950),
            contentAlignment = Alignment.Center
        ) {
            val currentError = errorState
            when {
                isLoading -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Gold400)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.pdf_viewer_loading),
                        color = androidx.compose.ui.graphics.Color.White,
                    )
                }

                currentError != null -> {
                    val errorMessage = when (currentError) {
                        PdfViewerError.MissingUrl -> stringResource(R.string.pdf_viewer_missing_url)
                        PdfViewerError.BlockedUrl -> stringResource(R.string.pdf_viewer_blocked_url)
                        is PdfViewerError.LoadFailed -> {
                            val reason = currentError.detail?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.pdf_viewer_unreadable)
                            stringResource(R.string.pdf_viewer_load_failed, reason)
                        }
                    }
                    SulaoneErrorBanner(
                        message = errorMessage,
                        modifier = Modifier.padding(24.dp)
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(pageBitmaps) { bitmap ->
                        Card(
                            modifier = Modifier.fillMaxWidth().border(1.dp, Slate700, RoundedCornerShape(8.dp)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = documentTitle,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.sultanagung1.sista.core.security

import android.content.Context
import android.os.Environment
import java.io.File

/**
 * Purges user-scoped document caches, downloaded sensitive PDFs, and encrypted CBT vaults
 * upon explicit logout or server-enforced account deactivation (`ACCOUNT_INACTIVE`).
 */
object SessionArtifactCleaner {

    fun purgeLocalUserFileArtifacts(context: Context) {
        // 1. Purge cached PDF previews, temp downloads, and HTTP disk cache
        runCatching {
            context.cacheDir?.listFiles()?.forEach { file ->
                val name = file.name.lowercase()
                when {
                    file.isDirectory && name.contains("cache") -> file.deleteRecursively()
                    name.startsWith("preview_") || name.endsWith(".pdf") || name.endsWith(".tmp") -> file.delete()
                }
            }
        }

        // 2. Purge app-private downloaded documents (SKL, Rapor, Tagihan PDFs)
        runCatching {
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?.listFiles()
                ?.forEach { file ->
                    if (file.isDirectory) file.deleteRecursively() else file.delete()
                }
        }

        // 3. Purge encrypted CBT exam payload/answer vaults in internal filesDir
        runCatching {
            purgeDirectoryMatching(context.filesDir) { name ->
                name.startsWith("cbt_vault_") || name.endsWith(".pdf") || name.endsWith(".tmp")
            }
        }
    }

    private fun purgeDirectoryMatching(dir: File?, predicate: (String) -> Boolean) {
        dir?.listFiles()?.forEach { file ->
            if (predicate(file.name.lowercase())) {
                if (file.isDirectory) file.deleteRecursively() else file.delete()
            }
        }
    }
}

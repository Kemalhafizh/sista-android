package com.sultanagung1.sista.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.R
import com.sultanagung1.sista.core.security.SecurityBlockNotice
import com.sultanagung1.sista.core.ui.component.ButtonVariant
import com.sultanagung1.sista.core.ui.component.SistaButton
import com.sultanagung1.sista.core.ui.component.StatusPill
import com.sultanagung1.sista.core.ui.theme.ShellTheme
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone

/**
 * Global runtime dialog driven by [com.sultanagung1.sista.core.security.SecurityBlockState.activeBlock].
 * Renders an honest, localized notice whenever the trusted API origin responds
 * with 503 SYSTEM_LOCKDOWN or 403 IP_BLOCKED.
 */
@Composable
fun SecurityBlockDialog(
    notice: SecurityBlockNotice,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isLockdown = notice.code.equals(CODE_SYSTEM_LOCKDOWN, ignoreCase = true)
    val isIpBlocked = notice.code.equals(CODE_IP_BLOCKED, ignoreCase = true)

    val titleRes = when {
        isLockdown -> R.string.security_lockdown_title
        isIpBlocked -> R.string.security_ip_blocked_title
        else -> R.string.security_block_generic_title
    }
    val fallbackBodyRes = when {
        isLockdown -> R.string.security_lockdown_body
        isIpBlocked -> R.string.security_ip_blocked_body
        else -> R.string.security_block_generic_body
    }
    val icon = if (isIpBlocked) Icons.Outlined.Block else Icons.Outlined.Security

    ShellTheme {
        AlertDialog(
            modifier = Modifier.testTag("security_block_dialog"),
            onDismissRequest = { /* explicit action required so users never miss active security blocks */ },
            icon = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SistaTheme.colors.error,
                    modifier = Modifier.size(32.dp),
                )
            },
            title = {
                Text(
                    text = stringResource(titleRes),
                    style = SistaTheme.typography.titleLarge,
                    color = SistaTheme.colors.onSurface,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    StatusPill(
                        text = notice.code,
                        tone = StatusTone.Danger,
                    )
                    Text(
                        text = notice.message?.takeIf { it.isNotBlank() } ?: stringResource(fallbackBodyRes),
                        style = SistaTheme.typography.bodyMedium,
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                SistaButton(
                    text = stringResource(R.string.action_retry),
                    onClick = onRetry,
                    variant = ButtonVariant.Primary,
                    modifier = Modifier.testTag("security_block_retry_button"),
                )
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("security_block_dismiss_button"),
                ) {
                    Text(text = stringResource(R.string.security_block_dismiss))
                }
            },
        )
    }
}

private const val CODE_SYSTEM_LOCKDOWN = "SYSTEM_LOCKDOWN"
private const val CODE_IP_BLOCKED = "IP_BLOCKED"

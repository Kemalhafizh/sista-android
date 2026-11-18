package com.sultanagung1.sista.core.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.res.stringResource
import com.sultanagung1.sista.core.ui.R
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.ui.theme.SistaTheme

/**
 * Screen title bar. [large] for top-level destinations (collapses on scroll
 * when given a [scrollBehavior]); the small bar for detail screens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SistaTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    large: Boolean = false,
    translucent: Boolean = false,
    showDivider: Boolean = false,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val navIcon: @Composable () -> Unit = {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.core_back))
            }
        }
    }
    val colors = TopAppBarDefaults.topAppBarColors(
        containerColor = if (translucent) SistaTheme.colors.surface.copy(alpha = 0.92f) else SistaTheme.colors.surface,
        scrolledContainerColor = if (translucent) SistaTheme.colors.surfaceContainerLowest.copy(alpha = 0.95f) else SistaTheme.colors.surfaceContainerLowest,
    )
    Column(modifier = modifier) {
        if (large) {
            LargeTopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = navIcon,
                actions = actions,
                colors = colors,
                scrollBehavior = scrollBehavior,
            )
        } else {
            TopAppBar(
                title = {
                    Column {
                        Text(title, style = SistaTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (subtitle != null) {
                            Text(
                                subtitle,
                                style = SistaTheme.typography.bodySmall,
                                color = SistaTheme.colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                navigationIcon = navIcon,
                actions = actions,
                colors = colors,
                scrollBehavior = scrollBehavior,
            )
        }
        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = SistaTheme.colors.outlineVariant)
        }
    }
}

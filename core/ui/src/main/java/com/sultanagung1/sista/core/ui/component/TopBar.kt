package com.sultanagung1.sista.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.ui.R
import com.sultanagung1.sista.core.ui.theme.SistaTheme

/**
 * iOS 26 Navigation Bar:
 * - [large] renders Apple's 34sp bold Large Title that collapses smoothly on scroll.
 * - Detail screens ([onBack] != null, no subtitle) center the 17sp SemiBold inline title
 *   with a translucent circular Cupertino back chevron button on the leading edge.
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
    val backLabel = stringResource(R.string.core_back)
    val navIcon: @Composable () -> Unit = {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(44.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    onClick = onBack,
                    modifier = Modifier
                        .size(36.dp)
                        .semantics {
                            contentDescription = backLabel
                            role = Role.Button
                        },
                    shape = CircleShape,
                    color = SistaTheme.colors.surfaceContainerLowest.copy(alpha = 0.92f),
                    border = BorderStroke(0.5.dp, SistaTheme.colors.outlineVariant),
                    shadowElevation = 1.dp,
                    tonalElevation = 0.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = SistaTheme.colors.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
    val colors = TopAppBarDefaults.topAppBarColors(
        containerColor = if (translucent) SistaTheme.colors.surface.copy(alpha = 0.88f) else SistaTheme.colors.surface,
        scrolledContainerColor = if (translucent) SistaTheme.colors.surfaceContainerLowest.copy(alpha = 0.94f) else SistaTheme.colors.surfaceContainerLowest,
        titleContentColor = SistaTheme.colors.onSurface,
        actionIconContentColor = SistaTheme.colors.primary,
    )
    Column(modifier = modifier) {
        when {
            large -> {
                LargeTopAppBar(
                    title = {
                        Text(
                            text = title,
                            style = SistaTheme.typography.displaySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = navIcon,
                    actions = actions,
                    colors = colors,
                    scrollBehavior = scrollBehavior,
                )
            }
            onBack != null && subtitle == null -> {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = title,
                            style = SistaTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = navIcon,
                    actions = actions,
                    colors = colors,
                    scrollBehavior = scrollBehavior,
                )
            }
            else -> {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = title,
                                style = if (onBack == null && subtitle != null) {
                                    SistaTheme.typography.headlineMedium
                                } else {
                                    SistaTheme.typography.titleLarge
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (subtitle != null) {
                                Text(
                                    text = subtitle,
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
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.5.dp, color = SistaTheme.colors.outlineVariant)
        }
    }
}

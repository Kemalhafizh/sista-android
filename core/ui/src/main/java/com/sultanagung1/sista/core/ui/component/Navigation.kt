package com.sultanagung1.sista.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.ui.R
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.tabular

/** One top-level destination of the app shell. */
@Immutable
data class NavEntry(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    /** Unread count; shown as a badge above 0, capped at "99+". */
    val badge: Int = 0,
)

/**
 * iOS 27 floating Liquid Glass capsule tab bar for phones.
 * Uses iOS 27's less-transparent frosted surface (`surfaceBright`), defined 0.75dp
 * border edge rather than heavy drop shadow, lighter dark-mode glass, and a recessed
 * tinted selected pill (`primaryContainer`) for crisp legibility across light & dark.
 */
@Composable
fun SistaNavigationBar(
    entries: List<NavEntry>,
    selectedKey: String?,
    onSelect: (NavEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = Spacing.lg, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            color = SistaTheme.colors.surfaceBright.copy(alpha = 0.96f),
            border = BorderStroke(0.75.dp, SistaTheme.colors.outline.copy(alpha = 0.45f)),
            shadowElevation = 2.dp,
            tonalElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                entries.forEach { entry ->
                    val selected = entry.key == selectedKey
                    val contentColor = if (selected) SistaTheme.colors.primary else SistaTheme.colors.onSurfaceVariant
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .clip(CircleShape)
                            .background(if (selected) SistaTheme.colors.primaryContainer else Color.Transparent)
                            .selectable(
                                selected = selected,
                                role = Role.Tab,
                                onClick = { if (!selected) onSelect(entry) },
                            )
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        EntryIcon(entry, selected, tint = contentColor)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = entry.label,
                            style = SistaTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * iPadOS 27 / iOS 27 landscape edge-to-edge NavigationSplitView sidebar for tablets and foldables.
 * Follows Apple's June 2026 HIG update with accent-colored sidebar icons and rounded selection pills.
 */
@Composable
fun SistaNavigationRail(
    entries: List<NavEntry>,
    selectedKey: String?,
    onSelect: (NavEntry) -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable (ColumnScope.() -> Unit)? = null,
) {
    Surface(
        modifier = modifier
            .width(88.dp)
            .fillMaxHeight(),
        color = SistaTheme.colors.surfaceContainerLowest,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (header != null) {
                header()
                Spacer(Modifier.height(Spacing.lg))
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                entries.forEach { entry ->
                    val selected = entry.key == selectedKey
                    val iconTint = if (selected) {
                        SistaTheme.colors.primary
                    } else {
                        SistaTheme.colors.primary.copy(alpha = 0.72f)
                    }
                    val labelColor = if (selected) SistaTheme.colors.primary else SistaTheme.colors.onSurfaceVariant
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) SistaTheme.colors.primaryContainer else Color.Transparent)
                            .selectable(
                                selected = selected,
                                role = Role.Tab,
                                onClick = { if (!selected) onSelect(entry) },
                            )
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        EntryIcon(entry, selected, tint = iconTint)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = entry.label,
                            style = SistaTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryIcon(entry: NavEntry, selected: Boolean, tint: Color) {
    val icon = if (selected) entry.selectedIcon else entry.icon
    if (entry.badge > 0) {
        val text = if (entry.badge > 99) "99+" else entry.badge.toString()
        val unreadLabel = stringResource(R.string.core_unread_count, text)
        BadgedBox(
            badge = {
                Badge(
                    containerColor = SistaTheme.colors.error,
                    contentColor = SistaTheme.colors.onError,
                    modifier = Modifier.semantics { contentDescription = unreadLabel },
                ) {
                    Text(text, style = SistaTheme.typography.labelSmall.tabular())
                }
            },
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
    } else {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}


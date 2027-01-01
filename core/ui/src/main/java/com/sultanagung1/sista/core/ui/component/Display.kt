package com.sultanagung1.sista.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sultanagung1.sista.core.ui.R
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.core.ui.theme.colors
import com.sultanagung1.sista.core.ui.theme.tabular

/** Cupertino capsule status badge: soft semantic tint, crisp legible label, zero heavy border. */
@Composable
fun StatusPill(
    text: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val colors = tone.colors()
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(colors.container)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = colors.onContainer, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(Spacing.xs))
        }
        Text(
            text,
            style = SistaTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold).tabular(),
            color = colors.onContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Apple HIG grouped section header with optional trailing brand-tinted action link. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = SistaTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = SistaTheme.colors.onSurface,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        if (actionLabel != null && onAction != null) {
            SistaButton(actionLabel, onAction, variant = ButtonVariant.Text)
        }
    }
}

/**
 * Apple insetGrouped list row: leading icon/avatar, headline, supporting copy,
 * trailing accessory, and automatic auto-mirrored Cupertino disclosure chevron
 * whenever [onClick] is supplied.
 */
@Composable
fun SistaListItem(
    headline: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    overline: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = Spacing.lg, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            if (overline != null) {
                Text(
                    overline,
                    style = SistaTheme.typography.labelSmall.tabular(),
                    color = SistaTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                headline,
                style = SistaTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = SistaTheme.colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (supporting != null) {
                Text(
                    supporting,
                    style = SistaTheme.typography.bodyMedium,
                    color = SistaTheme.colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(Spacing.sm))
            Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
        }
        if (onClick != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = SistaTheme.colors.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Apple Settings / Health rounded-square tinted icon tile (zero clunky border). */
@Composable
fun IconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tone: StatusTone = StatusTone.Brand,
    size: Dp = 36.dp,
) {
    val colors = tone.colors()
    val corner = (size.value * 0.27f).dp
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(colors.container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(size * 0.52f))
    }
}

/** Initials in a soft Cupertino circular avatar, hue derived stably from the name. */
@Composable
fun Avatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val tones = listOf(StatusTone.Brand, StatusTone.Info, StatusTone.Warning, StatusTone.Success)
    val colors = tones[(name.hashCode() and Int.MAX_VALUE) % tones.size].colors()
    val initials = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        .take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initials,
            color = colors.onContainer,
            style = SistaTheme.typography.labelLarge.copy(
                fontSize = (size.value * 0.36f).sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
    }
}

/** Apple Health-inspired metric tile: quiet label, tinted squircle icon, bold tabular numeral. */
@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    icon: ImageVector? = null,
    tone: StatusTone = StatusTone.Neutral,
    onClick: (() -> Unit)? = null,
) {
    SistaCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                IconBadge(icon = icon, tone = tone, size = 28.dp)
                Spacer(Modifier.width(Spacing.sm))
            }
            Text(
                label,
                style = SistaTheme.typography.labelMedium,
                color = SistaTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onClick != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = SistaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            value,
            style = SistaTheme.typography.headlineLarge.copy(fontSize = 26.sp).tabular(),
            color = if (tone == StatusTone.Neutral) SistaTheme.colors.onSurface else tone.colors().content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (supporting != null) {
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                supporting,
                style = SistaTheme.typography.bodySmall.tabular(),
                color = SistaTheme.colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Inline Cupertino callout banner: offline state, deadline reminder, or confirmation. */
@Composable
fun InlineBanner(
    message: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
    title: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val colors = tone.colors()
    val icon = when (tone) {
        StatusTone.Success -> Icons.Outlined.CheckCircle
        StatusTone.Warning -> Icons.Outlined.WarningAmber
        StatusTone.Danger -> Icons.Outlined.ErrorOutline
        else -> Icons.Outlined.Info
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SistaTheme.shapes.medium,
        color = colors.container,
        contentColor = colors.onContainer,
        border = BorderStroke(0.5.dp, colors.content.copy(alpha = 0.16f)),
    ) {
        Row(Modifier.padding(start = Spacing.lg, end = Spacing.xs, top = 12.dp, bottom = 12.dp)) {
            Icon(icon, contentDescription = null, tint = colors.content, modifier = Modifier.padding(top = 2.dp).size(20.dp))
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f).padding(end = Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                if (title != null) Text(title, style = SistaTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(message, style = SistaTheme.typography.bodyMedium)
                if (actionLabel != null && onAction != null) {
                    TextButton(
                        onClick = onAction,
                        modifier = Modifier.heightIn(min = 44.dp),
                        contentPadding = PaddingValues(horizontal = 0.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.content),
                    ) {
                        Text(actionLabel, style = SistaTheme.typography.labelLarge)
                    }
                }
            }
            if (onDismiss != null) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.core_close))
                }
            }
        }
    }
}

/**
 * Apple Control Center / Shortcuts-style service tile inside ServicesHub.
 * Displays an Apple rounded-square tinted icon, subtle hardware requirement hints,
 * and crisp semi-bold label inside a 20dp white inset squircle.
 */
@Composable
fun FeatureTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: StatusTone = StatusTone.Brand,
    hints: List<ImageVector> = emptyList(),
    hintDescription: String? = null,
) {
    SistaCard(
        modifier = modifier
            .heightIn(min = 96.dp)
            .semantics(mergeDescendants = true) {},
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            IconBadge(icon, tone = tone, size = 38.dp)
            Spacer(Modifier.weight(1f))
            if (hints.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    modifier = Modifier.semantics { if (hintDescription != null) contentDescription = hintDescription },
                ) {
                    hints.forEach { hint ->
                        Icon(hint, contentDescription = null, tint = SistaTheme.colors.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(Spacing.md))
        Text(
            title,
            style = SistaTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = SistaTheme.colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

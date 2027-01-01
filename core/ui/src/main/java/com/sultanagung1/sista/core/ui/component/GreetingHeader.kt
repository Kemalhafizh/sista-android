package com.sultanagung1.sista.core.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.ui.R
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.tabular

/** The greeting for an hour of the day (0-23): "Selamat pagi", "Good morning"... */
@StringRes
fun greetingRes(hour: Int): Int = when (hour) {
    in 3..10 -> R.string.greeting_morning
    in 11..14 -> R.string.greeting_noon
    in 15..17 -> R.string.greeting_afternoon
    else -> R.string.greeting_night
}

@Composable
fun greetingFor(hour: Int): String = stringResource(greetingRes(hour))

/**
 * Apple Health / Fitness inspired role masthead:
 * Leading bold title and calm subtitle metadata; trailing circular translucent
 * notification action and circular profile avatar.
 */
@Composable
fun GreetingHeader(
    greeting: String,
    name: String,
    details: List<String>,
    unreadCount: Int,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
    avatarModifier: Modifier = Modifier,
) {
    val notifLabel = if (unreadCount > 0) {
        stringResource(R.string.core_notifications_unread, unreadCount)
    } else {
        stringResource(R.string.core_notifications)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Spacing.screen, end = Spacing.screen, top = Spacing.lg, bottom = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = greeting,
                style = SistaTheme.typography.labelMedium,
                color = SistaTheme.colors.onSurfaceVariant,
            )
            Text(
                text = name,
                style = SistaTheme.typography.headlineLarge,
                color = SistaTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            val shown = details.filter { it.isNotBlank() }
            if (shown.isNotEmpty()) {
                Text(
                    // Each detail is isolated so "Kelas XI MIPA 2" stays one piece in Arabic.
                    text = shown.joinToString(" · ") { "\u2068$it\u2069" },
                    style = SistaTheme.typography.bodySmall,
                    color = SistaTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(Spacing.md))
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    onClick = onOpenNotifications,
                    modifier = Modifier
                        .size(40.dp)
                        .semantics {
                            contentDescription = notifLabel
                            role = Role.Button
                        },
                    shape = CircleShape,
                    color = SistaTheme.colors.surfaceContainerLowest,
                    border = BorderStroke(0.5.dp, SistaTheme.colors.outlineVariant),
                    tonalElevation = 0.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge(
                                        containerColor = SistaTheme.colors.error,
                                        contentColor = SistaTheme.colors.onError,
                                    ) {
                                        Text(
                                            if (unreadCount > 99) "99+" else "$unreadCount",
                                            style = SistaTheme.typography.labelSmall.tabular(),
                                        )
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = null,
                                tint = SistaTheme.colors.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
            Avatar(name = name, size = 40.dp, modifier = avatarModifier)
        }
    }
}

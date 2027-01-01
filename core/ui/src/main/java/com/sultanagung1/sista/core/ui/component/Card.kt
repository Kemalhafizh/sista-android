package com.sultanagung1.sista.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.core.ui.theme.colors

enum class CardVariant { Filled, Outlined, Highlighted }

/**
 * iOS Inset Grouped surface container (20dp continuous squircle).
 * Pure elevated surface (#FFFFFF light / #1C1C1E dark) separates cleanly
 * against Apple System Grouped canvas (#F2F2F7 / #000000) with whisper-thin
 * 0.5dp hairline borders and zero drop shadows.
 */
@Composable
fun SistaCard(
    modifier: Modifier = Modifier,
    variant: CardVariant = CardVariant.Filled,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(Spacing.lg),
    accentTone: StatusTone? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val body: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.padding(contentPadding), content = content)
    }
    val shape = SistaTheme.shapes.large
    val subtleBorder = if (accentTone != null && accentTone != StatusTone.Neutral) {
        BorderStroke(0.75.dp, accentTone.colors().content.copy(alpha = 0.22f))
    } else {
        BorderStroke(0.5.dp, SistaTheme.colors.outlineVariant.copy(alpha = 0.65f))
    }
    when (variant) {
        CardVariant.Outlined -> {
            val colors = CardDefaults.outlinedCardColors(
                containerColor = SistaTheme.colors.surfaceContainerLowest,
                contentColor = SistaTheme.colors.onSurface,
            )
            val border = if (accentTone != null && accentTone != StatusTone.Neutral) {
                BorderStroke(0.75.dp, accentTone.colors().content.copy(alpha = 0.24f))
            } else {
                BorderStroke(0.5.dp, SistaTheme.colors.outlineVariant)
            }
            if (onClick != null) OutlinedCard(onClick, modifier, shape = shape, colors = colors, border = border, content = body)
            else OutlinedCard(modifier, shape = shape, colors = colors, border = border, content = body)
        }
        CardVariant.Highlighted -> {
            val colors = CardDefaults.cardColors(
                containerColor = SistaTheme.colors.primaryContainer,
                contentColor = SistaTheme.colors.onPrimaryContainer,
            )
            val border = BorderStroke(0.5.dp, SistaTheme.colors.primary.copy(alpha = 0.18f))
            if (onClick != null) OutlinedCard(onClick, modifier, shape = shape, colors = colors, border = border, content = body)
            else OutlinedCard(modifier, shape = shape, colors = colors, border = border, content = body)
        }
        CardVariant.Filled -> {
            val colors = CardDefaults.cardColors(
                containerColor = SistaTheme.colors.surfaceContainerLowest,
                contentColor = SistaTheme.colors.onSurface,
            )
            if (onClick != null) OutlinedCard(onClick, modifier, shape = shape, colors = colors, border = subtleBorder, content = body)
            else OutlinedCard(modifier, shape = shape, colors = colors, border = subtleBorder, content = body)
        }
    }
}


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
 * Content container. Flat by design (no drop shadows or decorative accent bars):
 * hierarchy comes from neutral surface tone and crisp 1dp hairline borders so it
 * stays calm and legible in both light and dark modes.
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
    val hairlineBorder = if (accentTone != null && accentTone != StatusTone.Neutral) {
        BorderStroke(1.dp, accentTone.colors().content.copy(alpha = 0.28f))
    } else {
        BorderStroke(1.dp, SistaTheme.colors.outlineVariant)
    }
    when (variant) {
        CardVariant.Outlined -> {
            val colors = CardDefaults.outlinedCardColors(containerColor = SistaTheme.colors.surface)
            if (onClick != null) OutlinedCard(onClick, modifier, shape = shape, colors = colors, border = hairlineBorder, content = body)
            else OutlinedCard(modifier, shape = shape, colors = colors, border = hairlineBorder, content = body)
        }
        CardVariant.Highlighted -> {
            val colors = CardDefaults.cardColors(
                containerColor = SistaTheme.colors.primaryContainer,
                contentColor = SistaTheme.colors.onPrimaryContainer,
            )
            val border = BorderStroke(1.dp, SistaTheme.colors.primary.copy(alpha = 0.24f))
            if (onClick != null) OutlinedCard(onClick, modifier, shape = shape, colors = colors, border = border, content = body)
            else OutlinedCard(modifier, shape = shape, colors = colors, border = border, content = body)
        }
        CardVariant.Filled -> {
            val colors = CardDefaults.cardColors(
                containerColor = SistaTheme.colors.surfaceContainerLowest,
                contentColor = SistaTheme.colors.onSurface,
            )
            if (onClick != null) OutlinedCard(onClick, modifier, shape = shape, colors = colors, border = hairlineBorder, content = body)
            else OutlinedCard(modifier, shape = shape, colors = colors, border = hairlineBorder, content = body)
        }
    }
}


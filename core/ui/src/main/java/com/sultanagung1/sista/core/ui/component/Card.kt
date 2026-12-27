package com.sultanagung1.sista.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
 * Content container. Flat by design (no drop shadows): hierarchy comes from
 * surface tone, hairline borders, and an optional 2dp top accent bar so it
 * stays crisp in both light and dark modes.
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
    val resolvedAccent = when {
        accentTone != null -> accentTone.colors().content
        variant == CardVariant.Highlighted -> SistaTheme.colors.primary
        else -> null
    }
    val body: @Composable ColumnScope.() -> Unit = {
        if (resolvedAccent != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(resolvedAccent),
            )
        }
        Column(Modifier.padding(contentPadding), content = content)
    }
    val shape = SistaTheme.shapes.large
    when (variant) {
        CardVariant.Outlined -> {
            val colors = CardDefaults.outlinedCardColors(containerColor = SistaTheme.colors.surface)
            val border = BorderStroke(1.dp, SistaTheme.colors.outlineVariant)
            if (onClick != null) OutlinedCard(onClick, modifier, shape = shape, colors = colors, border = border, content = body)
            else OutlinedCard(modifier, shape = shape, colors = colors, border = border, content = body)
        }
        CardVariant.Highlighted -> {
            val colors = CardDefaults.cardColors(
                containerColor = SistaTheme.colors.primaryContainer,
                contentColor = SistaTheme.colors.onPrimaryContainer,
            )
            val border = BorderStroke(1.dp, SistaTheme.colors.primary.copy(alpha = 0.28f))
            if (onClick != null) OutlinedCard(onClick, modifier, shape = shape, colors = colors, border = border, content = body)
            else OutlinedCard(modifier, shape = shape, colors = colors, border = border, content = body)
        }
        CardVariant.Filled -> {
            val colors = CardDefaults.cardColors(
                containerColor = SistaTheme.colors.surfaceContainerLowest,
                contentColor = SistaTheme.colors.onSurface,
            )
            val border = BorderStroke(1.dp, SistaTheme.colors.outlineVariant)
            if (onClick != null) OutlinedCard(onClick, modifier, shape = shape, colors = colors, border = border, content = body)
            else OutlinedCard(modifier, shape = shape, colors = colors, border = border, content = body)
        }
    }
}


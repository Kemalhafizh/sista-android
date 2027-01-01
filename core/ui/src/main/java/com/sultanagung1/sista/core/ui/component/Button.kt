package com.sultanagung1.sista.core.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.ui.R
import com.sultanagung1.sista.core.ui.theme.SistaMotion
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing

enum class ButtonVariant { Primary, Secondary, Outlined, Text, Danger }

enum class ButtonSize(val minHeight: Int, val horizontalPadding: Int) {
    Medium(44, 18),
    Large(50, 24),
}

/**
 * Apple HIG / iOS 27 button family:
 * - Full-width primary CTAs use continuous 14dp squircles (50dp height).
 * - Compact inline controls use iOS 27 capsule pills (CircleShape).
 * - Secondary mirrors SwiftUI `.buttonStyle(.bordered)` soft brand tint.
 * - Tactile fluid spring compression (0.97f) on press for native iOS feel.
 */
@Composable
fun SistaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Primary,
    size: ButtonSize = ButtonSize.Medium,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    fullWidth: Boolean = false,
) {
    val processing = stringResource(R.string.core_processing)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading) 0.97f else 1f,
        animationSpec = SistaMotion.pressSpring(),
        label = "sista_button_press_scale",
    )
    val sized = modifier
        .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
        .heightIn(min = size.minHeight.dp)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .semantics { if (loading) stateDescription = processing }
    val padding = PaddingValues(horizontal = size.horizontalPadding.dp)
    val click = { if (!loading) onClick() }
    val shape = if (fullWidth || size == ButtonSize.Large) RoundedCornerShape(14.dp) else CircleShape
    val flatElevation = ButtonDefaults.buttonElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        disabledElevation = 0.dp,
    )
    val label: @Composable () -> Unit = { ButtonLabel(text, leadingIcon, loading) }

    when (variant) {
        ButtonVariant.Primary -> Button(
            onClick = click,
            modifier = sized,
            enabled = enabled,
            shape = shape,
            elevation = flatElevation,
            interactionSource = interactionSource,
            colors = ButtonDefaults.buttonColors(
                containerColor = SistaTheme.colors.primary,
                contentColor = SistaTheme.colors.onPrimary,
                disabledContainerColor = SistaTheme.colors.surfaceContainerHigh,
                disabledContentColor = SistaTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
            ),
            contentPadding = padding,
        ) { label() }

        ButtonVariant.Secondary -> Button(
            onClick = click,
            modifier = sized,
            enabled = enabled,
            shape = shape,
            elevation = flatElevation,
            interactionSource = interactionSource,
            colors = ButtonDefaults.buttonColors(
                containerColor = SistaTheme.colors.primary.copy(alpha = 0.12f),
                contentColor = SistaTheme.colors.primary,
                disabledContainerColor = SistaTheme.colors.surfaceContainerHigh,
                disabledContentColor = SistaTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
            ),
            contentPadding = padding,
        ) { label() }

        ButtonVariant.Outlined -> OutlinedButton(
            onClick = click,
            modifier = sized,
            enabled = enabled,
            shape = shape,
            interactionSource = interactionSource,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = SistaTheme.colors.surfaceContainerLowest,
                contentColor = SistaTheme.colors.onSurface,
            ),
            border = BorderStroke(0.75.dp, if (enabled) SistaTheme.colors.outlineVariant else SistaTheme.colors.outlineVariant.copy(alpha = 0.5f)),
            contentPadding = padding,
        ) { label() }

        ButtonVariant.Text -> TextButton(
            onClick = click,
            modifier = sized,
            enabled = enabled,
            shape = shape,
            interactionSource = interactionSource,
            colors = ButtonDefaults.textButtonColors(contentColor = SistaTheme.colors.primary),
            contentPadding = padding,
        ) { label() }

        ButtonVariant.Danger -> Button(
            onClick = click,
            modifier = sized,
            enabled = enabled,
            shape = shape,
            elevation = flatElevation,
            interactionSource = interactionSource,
            contentPadding = padding,
            colors = ButtonDefaults.buttonColors(
                containerColor = SistaTheme.colors.error,
                contentColor = SistaTheme.colors.onError,
                disabledContainerColor = SistaTheme.colors.surfaceContainerHigh,
                disabledContentColor = SistaTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
            ),
        ) { label() }
    }
}

@Composable
private fun ButtonLabel(text: String, icon: ImageVector?, loading: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        when {
            loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = LocalContentColor.current,
                )
                Spacer(Modifier.width(Spacing.sm))
            }
            icon != null -> {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Spacing.sm))
            }
        }
        Text(text, style = SistaTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

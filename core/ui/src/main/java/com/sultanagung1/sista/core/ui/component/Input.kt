package com.sultanagung1.sista.core.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.ui.R
import com.sultanagung1.sista.core.ui.theme.SistaMotion
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing

/**
 * Cupertino filled rounded input field (zero Material border notch or underline).
 * Uses Apple tertiarySystemFill (#EFEFF4 light / #2C2C2E dark) in continuous 12dp
 * squircle geometry while preserving full label, helper/error, and semantics parity.
 */
@Composable
fun SistaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    helperText: String? = null,
    errorText: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    isPassword: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    minLines: Int = 1,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val isError = errorText != null
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (errorText != null) error(errorText) },
        enabled = enabled,
        label = { Text(label, style = SistaTheme.typography.labelMedium) },
        placeholder = placeholder?.let { { Text(it, style = SistaTheme.typography.bodyLarge) } },
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = stringResource(if (visible) R.string.core_password_hide else R.string.core_password_show),
                    )
                }
            }
        } else trailingIcon,
        supportingText = (errorText ?: helperText)?.let { { Text(it, style = SistaTheme.typography.bodySmall) } },
        isError = isError,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else minLines,
        visualTransformation = if (isPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = if (isPassword && keyboardOptions == KeyboardOptions.Default) {
            KeyboardOptions(keyboardType = KeyboardType.Password)
        } else keyboardOptions,
        keyboardActions = keyboardActions,
        shape = SistaTheme.shapes.small,
        textStyle = SistaTheme.typography.bodyLarge,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = SistaTheme.colors.surfaceContainerLowest,
            unfocusedContainerColor = SistaTheme.colors.surfaceContainerHigh.copy(alpha = 0.68f),
            disabledContainerColor = SistaTheme.colors.surfaceContainerLow,
            errorContainerColor = SistaTheme.colors.errorContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
            focusedLabelColor = SistaTheme.colors.primary,
            unfocusedLabelColor = SistaTheme.colors.onSurfaceVariant,
            errorLabelColor = SistaTheme.colors.error,
            focusedLeadingIconColor = SistaTheme.colors.primary,
            unfocusedLeadingIconColor = SistaTheme.colors.onSurfaceVariant,
            errorLeadingIconColor = SistaTheme.colors.error,
            focusedTrailingIconColor = SistaTheme.colors.onSurfaceVariant,
            unfocusedTrailingIconColor = SistaTheme.colors.onSurfaceVariant,
            errorTrailingIconColor = SistaTheme.colors.error,
            cursorColor = SistaTheme.colors.primary,
            errorCursorColor = SistaTheme.colors.error,
        ),
    )
}

/**
 * Single-choice filter:
 * - 2 to 4 options render as an authentic Apple UISegmentedControl with an elevated thumb.
 * - 5+ options fall back to a scrollable row of iOS 27 capsule pills.
 */
@Composable
fun <T> FilterChipRow(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = Spacing.screen),
) {
    if (options.size in 2..4) {
        val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(contentPadding),
            shape = RoundedCornerShape(11.dp),
            color = SistaTheme.colors.surfaceVariant,
            tonalElevation = 0.dp,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
            ) {
                val count = options.size.coerceAtLeast(1)
                val gap = 2.dp
                val segmentWidth = (maxWidth - gap * (count - 1)) / count
                val thumbOffset by animateDpAsState(
                    targetValue = (segmentWidth + gap) * selectedIndex,
                    animationSpec = SistaMotion.fluidSpring(),
                    label = "cupertino_segment_thumb_offset",
                )

                Surface(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .width(segmentWidth)
                        .height(34.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = SistaTheme.colors.surfaceBright,
                    shadowElevation = 1.dp,
                    tonalElevation = 0.dp,
                ) {}

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    options.forEach { option ->
                        val isSelected = option == selected
                        val labelColor by animateColorAsState(
                            targetValue = if (isSelected) SistaTheme.colors.onSurface else SistaTheme.colors.onSurfaceVariant,
                            animationSpec = SistaMotion.colorTween(180),
                            label = "cupertino_segment_label_color",
                        )
                        val interactionSource = remember(option) { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 34.dp)
                                .selectable(
                                    selected = isSelected,
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { onSelect(option) },
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label(option),
                                style = SistaTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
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
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            options.forEach { option ->
                SistaFilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    text = label(option),
                )
            }
        }
    }
}

/** Multi-line wrapping single-choice filter so capsule labels never clip at screen edges. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> FilterChipFlowRow(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = Spacing.screen),
) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        options.forEach { option ->
            SistaFilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                text = label(option),
            )
        }
    }
}

@Composable
private fun SistaFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    text: String,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = SistaMotion.pressSpring(),
        label = "sista_chip_press_scale",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) SistaTheme.colors.primary else SistaTheme.colors.surfaceContainerLowest,
        animationSpec = SistaMotion.colorTween(180),
        label = "sista_chip_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) SistaTheme.colors.onPrimary else SistaTheme.colors.onSurfaceVariant,
        animationSpec = SistaMotion.colorTween(180),
        label = "sista_chip_fg",
    )
    Surface(
        onClick = onClick,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = if (selected) null else BorderStroke(0.5.dp, SistaTheme.colors.outlineVariant),
        interactionSource = interactionSource,
        tonalElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = SistaTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

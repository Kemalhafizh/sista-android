package com.sultanagung1.sista.core.ui.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.res.stringResource
import com.sultanagung1.sista.core.ui.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing

/**
 * Text input with a persistent label, helper/error text below, and a
 * show/hide toggle for passwords. [errorText] non-null means invalid.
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
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (errorText != null) error(errorText) },
        enabled = enabled,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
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
        supportingText = (errorText ?: helperText)?.let { { Text(it) } },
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
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SistaTheme.colors.surfaceContainerLowest,
            unfocusedContainerColor = SistaTheme.colors.surfaceContainerLowest,
            disabledContainerColor = SistaTheme.colors.surfaceContainerLow,
            errorContainerColor = SistaTheme.colors.surfaceContainerLowest,
            unfocusedBorderColor = SistaTheme.colors.outlineVariant,
            focusedBorderColor = SistaTheme.colors.primary,
            errorBorderColor = SistaTheme.colors.error,
        ),
    )
}

/** Horizontal, scrollable single-choice filter ("Semua", "Hadir", "Izin"…). */
@Composable
fun <T> FilterChipRow(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = Spacing.screen),
) {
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

/** Multi-line wrapping single-choice filter so chip labels never clip at screen edges. */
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
        verticalArrangement = Arrangement.spacedBy(0.dp),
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
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text, style = SistaTheme.typography.labelLarge) },
        shape = RoundedCornerShape(8.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = SistaTheme.colors.surfaceContainerLowest,
            labelColor = SistaTheme.colors.onSurfaceVariant,
            selectedContainerColor = SistaTheme.colors.primaryContainer,
            selectedLabelColor = SistaTheme.colors.onPrimaryContainer,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = SistaTheme.colors.outlineVariant,
            selectedBorderColor = SistaTheme.colors.primary.copy(alpha = 0.45f),
            borderWidth = 1.dp,
            selectedBorderWidth = 1.dp,
        ),
    )
}

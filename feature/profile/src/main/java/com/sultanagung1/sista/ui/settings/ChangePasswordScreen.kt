package com.sultanagung1.sista.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import com.sultanagung1.sista.core.ui.component.ButtonSize
import com.sultanagung1.sista.core.ui.component.InlineBanner
import com.sultanagung1.sista.core.ui.component.SistaButton
import com.sultanagung1.sista.core.ui.component.SistaCard
import com.sultanagung1.sista.core.ui.component.SistaTextField
import com.sultanagung1.sista.core.ui.component.SistaTopBar
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.feature.profile.R

@Composable
fun ChangePasswordScreen(
    mandatory: Boolean,
    onNavigateBack: () -> Unit,
    onPasswordUpdated: () -> Unit,
    viewModel: ChangePasswordViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    BackHandler(enabled = mandatory) {
        // Mandatory password rotation cannot be dismissed without changing password.
    }

    LaunchedEffect(state.updated) {
        if (state.updated) {
            onPasswordUpdated()
        }
    }

    Scaffold(
        topBar = {
            SistaTopBar(
                title = stringResource(R.string.pw_title),
                onBack = if (mandatory) null else onNavigateBack,
            )
        },
        containerColor = SistaTheme.colors.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen, vertical = Spacing.lg)
                .testTag("change_password_root"),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            if (mandatory) {
                InlineBanner(
                    message = stringResource(R.string.pw_mandatory_banner),
                    tone = StatusTone.Warning,
                )
            } else {
                Text(
                    text = stringResource(R.string.pw_voluntary_hint),
                    style = SistaTheme.typography.bodyMedium,
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }

            state.errorMessage?.let { err ->
                InlineBanner(
                    message = err.asString(),
                    tone = StatusTone.Danger,
                )
            }

            SistaCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    SistaTextField(
                        value = state.currentPassword,
                        onValueChange = viewModel::onCurrentPasswordChange,
                        label = stringResource(R.string.pw_current_label),
                        leadingIcon = Icons.Outlined.Lock,
                        isPassword = true,
                        enabled = !state.isSaving,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier.testTag("change_pw_current_input"),
                    )
                    SistaTextField(
                        value = state.newPassword,
                        onValueChange = viewModel::onNewPasswordChange,
                        label = stringResource(R.string.pw_new_label),
                        leadingIcon = Icons.Outlined.Lock,
                        isPassword = true,
                        enabled = !state.isSaving,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier.testTag("change_pw_new_input"),
                    )
                    SistaTextField(
                        value = state.confirmPassword,
                        onValueChange = viewModel::onConfirmPasswordChange,
                        label = stringResource(R.string.pw_confirm_label),
                        leadingIcon = Icons.Outlined.Lock,
                        isPassword = true,
                        enabled = !state.isSaving,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        modifier = Modifier.testTag("change_pw_confirm_input"),
                    )
                    Spacer(Modifier.height(Spacing.xxs))
                    SistaButton(
                        text = stringResource(R.string.pw_submit),
                        onClick = viewModel::submit,
                        loading = state.isSaving,
                        fullWidth = true,
                        size = ButtonSize.Large,
                        modifier = Modifier.testTag("change_pw_submit_btn"),
                    )
                }
            }
        }
    }
}

package com.sultanagung1.sista.ui.auth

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
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Sms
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
import com.sultanagung1.sista.core.ui.component.ButtonVariant
import com.sultanagung1.sista.core.ui.component.InlineBanner
import com.sultanagung1.sista.core.ui.component.SistaButton
import com.sultanagung1.sista.core.ui.component.SistaCard
import com.sultanagung1.sista.core.ui.component.SistaTextField
import com.sultanagung1.sista.core.ui.component.SistaTopBar
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.feature.auth.R

@Composable
fun ForgotPasswordWhatsappScreen(
    onNavigateBack: () -> Unit,
    onResetSuccess: () -> Unit,
    viewModel: ForgotPasswordViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.resetSucceeded) {
        if (state.resetSucceeded) {
            onResetSuccess()
        }
    }

    Scaffold(
        topBar = {
            SistaTopBar(
                title = stringResource(R.string.forgot_pw_title),
                onBack = onNavigateBack,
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
                .testTag("forgot_pw_root"),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                text = stringResource(R.string.forgot_pw_subtitle),
                style = SistaTheme.typography.bodyMedium,
                color = SistaTheme.colors.onSurfaceVariant,
            )

            state.errorMessage?.let { err ->
                InlineBanner(
                    message = err.asString(),
                    tone = StatusTone.Danger,
                )
            }

            SistaCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    if (!state.otpRequested) {
                        SistaTextField(
                            value = state.identifier,
                            onValueChange = viewModel::onIdentifierChange,
                            label = stringResource(R.string.login_identifier_label),
                            leadingIcon = Icons.Outlined.Person,
                            enabled = !state.isLoading,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            modifier = Modifier.testTag("forgot_pw_identifier_input"),
                        )
                        SistaButton(
                            text = stringResource(R.string.forgot_pw_request_btn),
                            onClick = viewModel::requestOtp,
                            loading = state.isLoading,
                            fullWidth = true,
                            size = ButtonSize.Large,
                            modifier = Modifier.testTag("forgot_pw_request_btn"),
                        )
                    } else {
                        InlineBanner(
                            message = stringResource(
                                R.string.forgot_pw_sent_info,
                                state.phoneMasked ?: "-",
                                state.expiresInMinutes,
                            ),
                            tone = StatusTone.Success,
                        )
                        SistaTextField(
                            value = state.otp,
                            onValueChange = viewModel::onOtpChange,
                            label = stringResource(R.string.forgot_pw_otp_label),
                            leadingIcon = Icons.Outlined.Sms,
                            enabled = !state.isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next,
                            ),
                            modifier = Modifier.testTag("forgot_pw_otp_input"),
                        )
                        SistaTextField(
                            value = state.newPassword,
                            onValueChange = viewModel::onNewPasswordChange,
                            label = stringResource(R.string.forgot_pw_new_pw_label),
                            leadingIcon = Icons.Outlined.Lock,
                            isPassword = true,
                            enabled = !state.isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next,
                            ),
                            modifier = Modifier.testTag("forgot_pw_new_pw_input"),
                        )
                        SistaTextField(
                            value = state.confirmPassword,
                            onValueChange = viewModel::onConfirmPasswordChange,
                            label = stringResource(R.string.forgot_pw_confirm_pw_label),
                            leadingIcon = Icons.Outlined.Lock,
                            isPassword = true,
                            enabled = !state.isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            modifier = Modifier.testTag("forgot_pw_confirm_pw_input"),
                        )
                        Spacer(Modifier.height(Spacing.xxs))
                        SistaButton(
                            text = stringResource(R.string.forgot_pw_reset_btn),
                            onClick = viewModel::resetPassword,
                            loading = state.isLoading,
                            fullWidth = true,
                            size = ButtonSize.Large,
                            modifier = Modifier.testTag("forgot_pw_reset_btn"),
                        )
                        SistaButton(
                            text = stringResource(R.string.forgot_pw_change_identifier),
                            onClick = viewModel::backToStepOne,
                            variant = ButtonVariant.Text,
                            enabled = !state.isLoading,
                            fullWidth = true,
                        )
                    }
                }
            }
        }
    }
}

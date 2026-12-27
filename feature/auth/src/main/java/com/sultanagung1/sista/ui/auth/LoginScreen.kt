package com.sultanagung1.sista.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.sultanagung1.sista.core.designsystem.R as DesignR
import com.sultanagung1.sista.feature.auth.R
import com.sultanagung1.sista.core.haptics.rememberHapticFeedbackHelper
import com.sultanagung1.sista.core.security.BiometricVault
import com.sultanagung1.sista.core.ui.component.ButtonSize
import com.sultanagung1.sista.core.ui.component.ButtonVariant
import com.sultanagung1.sista.core.ui.component.CardVariant
import com.sultanagung1.sista.core.ui.component.InlineBanner
import com.sultanagung1.sista.core.ui.component.SistaButton
import com.sultanagung1.sista.core.ui.component.SistaCard
import com.sultanagung1.sista.core.ui.component.SistaTextField
import com.sultanagung1.sista.core.ui.theme.ShellTheme
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone

/**
 * One sign-in for everyone: students, teachers, parents and staff use the
 * same form. There is no role picker - the server knows the account's role
 * and the app builds its menus from what the server says the account may
 * use (me/capabilities), so choosing a "role" here would decide nothing.
 */
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoginSuccess: () -> Unit,
    onForgotPassword: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptics = rememberHapticFeedbackHelper()
    val fingerprintTitle = stringResource(R.string.login_with_fingerprint)
    val fingerprintHint = stringResource(R.string.login_fingerprint_hint)
    val usePassword = stringResource(R.string.login_use_password)

    var identifier by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var totpCode by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(uiState.rememberedIdentifier) {
        val remembered = uiState.rememberedIdentifier
        if (!remembered.isNullOrBlank() && identifier.isBlank()) identifier = remembered
    }

    LaunchedEffect(uiState.requiresTwoFactor) {
        if (!uiState.requiresTwoFactor) {
            totpCode = ""
        }
    }

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            haptics.success()
            onLoginSuccess()
        }
    }

    val submit = {
        focusManager.clearFocus()
        haptics.tapHeavy()
        viewModel.login(
            identifier = identifier.trim(),
            pass = password,
            totpCode = if (uiState.requiresTwoFactor) totpCode.trim() else null,
        )
    }

    // Offered only once this device has a key registered for a remembered
    // account (see LoginViewModel.loginWithBiometric); the prompt unlocks a
    // Keystore signing key, never a stored password.
    val activity = context as? FragmentActivity
    val onBiometric: (() -> Unit)? =
        if (activity != null && uiState.isBiometricEnabled && !uiState.rememberedUserId.isNullOrBlank() && !uiState.requiresTwoFactor) {
            {
                focusManager.clearFocus()
                BiometricVault.authenticate(
                    activity = activity,
                    title = fingerprintTitle,
                    subtitle = fingerprintHint,
                    negativeButtonText = usePassword,
                    onSuccess = {
                        haptics.success()
                        viewModel.loginWithBiometric()
                    },
                    onError = { haptics.errorWarning() },
                )
            }
        } else {
            null
        }

    LoginContent(
        identifier = identifier,
        onIdentifierChange = { identifier = it },
        password = password,
        onPasswordChange = { password = it },
        loading = uiState.isLoading,
        errorMessage = uiState.errorMessage?.asString(),
        onDismissError = viewModel::clearError,
        onSubmit = submit,
        onBiometric = onBiometric,
        onForgotPassword = onForgotPassword,
        requiresTwoFactor = uiState.requiresTwoFactor,
        totpCode = totpCode,
        onTotpCodeChange = { totpCode = it },
        onCancelTwoFactor = {
            totpCode = ""
            viewModel.cancelTwoFactor()
        },
    )
}

/** The sign-in form without any state of its own, so it can be previewed and screenshot-tested. */
@Composable
fun LoginContent(
    identifier: String,
    onIdentifierChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    loading: Boolean,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onSubmit: () -> Unit,
    onBiometric: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onForgotPassword: () -> Unit = {},
    requiresTwoFactor: Boolean = false,
    totpCode: String = "",
    onTotpCodeChange: (String) -> Unit = {},
    onCancelTwoFactor: () -> Unit = {},
) {
    ShellTheme {
        Surface(modifier = modifier.fillMaxSize(), color = SistaTheme.colors.background) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding(),
                contentAlignment = Alignment.Center,
            ) {
                val isWide = maxWidth >= 600.dp
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = Spacing.xxl, vertical = Spacing.xl),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xxl),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SistaCard(
                            variant = CardVariant.Highlighted,
                            modifier = Modifier.weight(0.95f),
                            contentPadding = PaddingValues(Spacing.xxl),
                        ) {
                            SchoolHeader()
                            Spacer(Modifier.height(Spacing.xl))
                            Text(
                                stringResource(R.string.login_title),
                                style = SistaTheme.typography.headlineSmall,
                                color = SistaTheme.colors.onPrimaryContainer,
                                modifier = Modifier.semantics { heading() },
                            )
                            Spacer(Modifier.height(Spacing.sm))
                            Text(
                                stringResource(R.string.login_intro),
                                style = SistaTheme.typography.bodyMedium,
                                color = SistaTheme.colors.onPrimaryContainer,
                            )
                        }
                        LoginFormCard(
                            showHeading = false,
                            identifier = identifier,
                            onIdentifierChange = onIdentifierChange,
                            password = password,
                            onPasswordChange = onPasswordChange,
                            loading = loading,
                            errorMessage = errorMessage,
                            onDismissError = onDismissError,
                            onSubmit = onSubmit,
                            onBiometric = onBiometric,
                            onForgotPassword = onForgotPassword,
                            requiresTwoFactor = requiresTwoFactor,
                            totpCode = totpCode,
                            onTotpCodeChange = onTotpCodeChange,
                            onCancelTwoFactor = onCancelTwoFactor,
                            modifier = Modifier.weight(1.05f),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 440.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = Spacing.xl, vertical = Spacing.xl),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xl),
                    ) {
                        SchoolHeader()
                        LoginFormCard(
                            showHeading = true,
                            identifier = identifier,
                            onIdentifierChange = onIdentifierChange,
                            password = password,
                            onPasswordChange = onPasswordChange,
                            loading = loading,
                            errorMessage = errorMessage,
                            onDismissError = onDismissError,
                            onSubmit = onSubmit,
                            onBiometric = onBiometric,
                            onForgotPassword = onForgotPassword,
                            requiresTwoFactor = requiresTwoFactor,
                            totpCode = totpCode,
                            onTotpCodeChange = onTotpCodeChange,
                            onCancelTwoFactor = onCancelTwoFactor,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginFormCard(
    showHeading: Boolean,
    identifier: String,
    onIdentifierChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    loading: Boolean,
    errorMessage: String?,
    onDismissError: () -> Unit,
    onSubmit: () -> Unit,
    onBiometric: (() -> Unit)?,
    onForgotPassword: () -> Unit,
    requiresTwoFactor: Boolean,
    totpCode: String,
    onTotpCodeChange: (String) -> Unit,
    onCancelTwoFactor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SistaCard(
        modifier = modifier,
        accentTone = StatusTone.Brand,
        contentPadding = PaddingValues(Spacing.xl),
    ) {
        if (showHeading) {
            Text(
                stringResource(R.string.login_title),
                style = SistaTheme.typography.headlineSmall,
                color = SistaTheme.colors.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                stringResource(R.string.login_intro),
                style = SistaTheme.typography.bodyMedium,
                color = SistaTheme.colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.xl))
        }

        if (errorMessage != null) {
            InlineBanner(
                message = errorMessage,
                tone = StatusTone.Danger,
                title = stringResource(R.string.login_error_title),
                onDismiss = onDismissError,
                modifier = Modifier.testTag("login_error"),
            )
            Spacer(Modifier.height(Spacing.lg))
        }

        if (requiresTwoFactor) {
            InlineBanner(
                message = stringResource(R.string.login_two_factor_intro),
                tone = StatusTone.Info,
                title = stringResource(R.string.login_two_factor_title),
                modifier = Modifier.testTag("login_two_factor_banner"),
            )
            Spacer(Modifier.height(Spacing.lg))
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            SistaTextField(
                value = identifier,
                onValueChange = onIdentifierChange,
                label = stringResource(R.string.login_identifier_label),
                leadingIcon = Icons.Outlined.Person,
                enabled = !loading && !requiresTwoFactor,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                modifier = Modifier.testTag("login_identifier_input"),
            )
            SistaTextField(
                value = password,
                onValueChange = onPasswordChange,
                label = stringResource(R.string.login_password_label),
                leadingIcon = Icons.Outlined.Lock,
                isPassword = true,
                enabled = !loading && !requiresTwoFactor,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = if (requiresTwoFactor) ImeAction.Next else ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                modifier = Modifier.testTag("login_password_input"),
            )
            if (requiresTwoFactor) {
                SistaTextField(
                    value = totpCode,
                    onValueChange = onTotpCodeChange,
                    label = stringResource(R.string.login_two_factor_code_label),
                    leadingIcon = Icons.Outlined.VerifiedUser,
                    enabled = !loading,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                    modifier = Modifier.testTag("login_totp_input"),
                )
            }
        }
        Spacer(Modifier.height(Spacing.xl))

        SistaButton(
            text = stringResource(
                if (requiresTwoFactor) R.string.login_two_factor_submit else R.string.login_submit
            ),
            onClick = onSubmit,
            size = ButtonSize.Large,
            fullWidth = true,
            loading = loading,
            enabled = if (requiresTwoFactor) {
                totpCode.isNotBlank()
            } else {
                identifier.isNotBlank() && password.isNotEmpty()
            },
            modifier = Modifier.testTag("login_submit_button"),
        )

        if (requiresTwoFactor) {
            Spacer(Modifier.height(Spacing.sm))
            SistaButton(
                text = stringResource(R.string.login_two_factor_cancel),
                onClick = onCancelTwoFactor,
                variant = ButtonVariant.Text,
                fullWidth = true,
                enabled = !loading,
                modifier = Modifier.testTag("login_two_factor_cancel_button"),
            )
        } else if (onBiometric != null) {
            OrDivider()
            SistaButton(
                text = stringResource(R.string.login_with_fingerprint),
                onClick = onBiometric,
                variant = ButtonVariant.Secondary,
                size = ButtonSize.Large,
                leadingIcon = Icons.Outlined.Fingerprint,
                fullWidth = true,
                enabled = !loading,
                modifier = Modifier.testTag("login_biometric_button"),
            )
        }

        if (!requiresTwoFactor) {
            Spacer(Modifier.height(Spacing.md))
            SistaButton(
                text = stringResource(R.string.login_forgot_password),
                onClick = onForgotPassword,
                variant = ButtonVariant.Text,
                fullWidth = true,
                enabled = !loading,
                modifier = Modifier.testTag("login_forgot_password_button"),
            )
        }
    }
}

@Composable
private fun SchoolHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(SistaTheme.shapes.large)
                .background(SistaTheme.colors.surfaceContainerLowest)
                .border(1.dp, SistaTheme.colors.outlineVariant, SistaTheme.shapes.large)
                .padding(Spacing.sm),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(DesignR.drawable.logo_kotak),
                contentDescription = stringResource(R.string.login_school_logo),
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.size(Spacing.md))
        Column {
            Text(stringResource(R.string.login_app_name), style = SistaTheme.typography.titleLarge, color = SistaTheme.colors.onSurface)
            Text(
                stringResource(R.string.login_school_name),
                style = SistaTheme.typography.bodyMedium,
                color = SistaTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OrDivider() {
    Row(
        modifier = Modifier.padding(vertical = Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HorizontalDivider(Modifier.weight(1f), color = SistaTheme.colors.outlineVariant)
        Text(
            stringResource(R.string.login_or),
            style = SistaTheme.typography.labelMedium,
            color = SistaTheme.colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.md),
        )
        HorizontalDivider(Modifier.weight(1f), color = SistaTheme.colors.outlineVariant)
    }
}

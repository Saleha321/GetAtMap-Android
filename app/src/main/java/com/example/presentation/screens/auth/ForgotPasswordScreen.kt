package com.example.presentation.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.PasswordResetStage
import com.example.presentation.components.DevEnvironmentNotice
import com.example.presentation.components.GetAtMapTopBar
import com.example.presentation.components.PasswordTextField
import com.example.presentation.components.PrimaryActionButton
import com.example.presentation.components.ValidatedTextField
import com.example.ui.theme.MapEmerald
import com.example.ui.theme.MapErrorRed
import com.example.ui.theme.MapNavyPrimary

@Composable
fun ForgotPasswordScreen(
    viewModel: ForgotPasswordViewModel,
    onNavigateBack: () -> Unit,
    onBackToLogin: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            GetAtMapTopBar(
                title = "Reset Password",
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                if (state.generalError != null) {
                    Surface(
                        color = MapErrorRed.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = state.generalError!!,
                            color = MapErrorRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                when (state.stage) {
                    PasswordResetStage.ENTER_IDENTIFIER -> {
                        Text(
                            text = "Forgot Your Password?",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MapNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Enter your registered email address or phone number to receive a 6-digit verification code.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        ValidatedTextField(
                            value = state.identifier,
                            onValueChange = viewModel::onIdentifierChange,
                            label = "Email or Phone Number",
                            placeholder = "customer@getatmap.demo",
                            errorMessage = state.identifierError,
                            leadingIcon = Icons.Default.AlternateEmail,
                            keyboardType = KeyboardType.Email,
                            testTag = "forgot_identifier_input"
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        PrimaryActionButton(
                            text = "Send Verification Code",
                            onClick = viewModel::requestResetOtp,
                            isLoading = state.isLoading,
                            testTag = "forgot_request_otp_button"
                        )
                    }

                    PasswordResetStage.VERIFY_OTP -> {
                        Text(
                            text = "Verify Security Code",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MapNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Enter the 6-digit code sent to ${state.maskedDestination}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (state.isDemoMode) {
                            Spacer(modifier = Modifier.height(12.dp))
                            DevEnvironmentNotice(
                                message = "OTP gateway not connected. Use development verification code: 123456"
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        ValidatedTextField(
                            value = state.otpCode,
                            onValueChange = viewModel::onOtpChange,
                            label = "6-Digit Verification Code",
                            placeholder = "123456",
                            errorMessage = state.otpError,
                            leadingIcon = Icons.Default.Pin,
                            keyboardType = KeyboardType.Number,
                            testTag = "forgot_otp_input"
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        PrimaryActionButton(
                            text = "Verify Code",
                            onClick = viewModel::verifyOtp,
                            isLoading = state.isLoading,
                            testTag = "forgot_verify_otp_button"
                        )

                        TextButton(
                            onClick = viewModel::requestResetOtp,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Resend Code")
                        }
                    }

                    PasswordResetStage.SET_NEW_PASSWORD -> {
                        Text(
                            text = "Create New Password",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MapNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Choose a strong new password (8+ chars, uppercase, lowercase, and a number).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        PasswordTextField(
                            value = state.newPassword,
                            onValueChange = viewModel::onNewPasswordChange,
                            label = "New Password",
                            errorMessage = state.newPasswordError,
                            leadingIcon = Icons.Default.Lock,
                            imeAction = ImeAction.Next,
                            testTag = "forgot_new_password_input"
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        PasswordTextField(
                            value = state.confirmPassword,
                            onValueChange = viewModel::onConfirmPasswordChange,
                            label = "Confirm New Password",
                            errorMessage = state.confirmPasswordError,
                            leadingIcon = Icons.Default.Lock,
                            imeAction = ImeAction.Done,
                            testTag = "forgot_confirm_password_input"
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        PrimaryActionButton(
                            text = "Update Password",
                            onClick = viewModel::submitNewPassword,
                            isLoading = state.isLoading,
                            testTag = "forgot_reset_submit_button"
                        )
                    }

                    PasswordResetStage.SUCCESS -> {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Password reset successful",
                                    tint = MapEmerald,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Password Updated!",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "You can now sign in with your new GetAtMap password.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                PrimaryActionButton(
                                    text = "Back to Login",
                                    onClick = onBackToLogin,
                                    containerColor = MapEmerald,
                                    testTag = "forgot_back_to_login_button"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

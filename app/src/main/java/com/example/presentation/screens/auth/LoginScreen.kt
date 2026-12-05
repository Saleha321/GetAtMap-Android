package com.example.presentation.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ApplicationStatus
import com.example.domain.model.ProviderProfile
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.presentation.components.GetAtMapBrandLogo
import com.example.presentation.components.GetAtMapTopBar
import com.example.presentation.components.PasswordTextField
import com.example.presentation.components.PrimaryActionButton
import com.example.presentation.components.ValidatedTextField
import com.example.ui.theme.MapBlueAccent
import com.example.ui.theme.MapEmerald
import com.example.ui.theme.MapErrorRed
import com.example.ui.theme.MapNavyPrimary
import com.example.ui.theme.MapWarningAmber

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    isDevelopmentMode: Boolean,
    onNavigateBack: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onCustomerSignupClick: () -> Unit,
    onProviderSignupClick: () -> Unit,
    onViewProviderApplicationStatus: (applicationId: String) -> Unit,
    onLoginSuccess: (User, ProviderProfile?) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var showDemoAccounts by remember { mutableStateOf(false) }

    LaunchedEffect(state.authenticatedUser) {
        val user = state.authenticatedUser
        if (user != null) {
            val profile = state.authenticatedProviderProfile
            viewModel.clearNavigationEvent()
            onLoginSuccess(user, profile)
        }
    }

    Scaffold(
        topBar = {
            GetAtMapTopBar(
                title = "Sign In",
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
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                GetAtMapBrandLogo(size = 72.dp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Welcome Back",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MapNavyPrimary
                )
                Text(
                    text = "Sign in as a Customer or Approved Service Provider",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Provider Pending or Rejected Status Gate Banner
                if (state.blockedApplication != null && state.blockedStatusMessage != null) {
                    val isRejected = state.blockedApplication!!.status == ApplicationStatus.REJECTED
                    val accent = if (isRejected) MapErrorRed else MapWarningAmber
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.1f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .padding(bottom = 14.dp)
                            .testTag("login_blocked_status_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = accent
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = state.blockedStatusTitle ?: "Verification Required",
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = state.blockedStatusMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { onViewProviderApplicationStatus(state.blockedApplication!!.id) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                modifier = Modifier.testTag("login_view_status_button")
                            ) {
                                Text("View Verification Status")
                            }
                        }
                    }
                }

                // General credential error
                if (state.generalError != null) {
                    Surface(
                        color = MapErrorRed.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                    ) {
                        Text(
                            text = state.generalError!!,
                            color = MapErrorRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                ValidatedTextField(
                    value = state.identifier,
                    onValueChange = viewModel::onIdentifierChange,
                    label = "Email or Phone Number",
                    placeholder = "name@example.com or +1555...",
                    errorMessage = state.identifierError,
                    leadingIcon = Icons.Default.AlternateEmail,
                    keyboardType = KeyboardType.Email,
                    testTag = "login_identifier_input"
                )

                Spacer(modifier = Modifier.height(12.dp))

                PasswordTextField(
                    value = state.password,
                    onValueChange = viewModel::onPasswordChange,
                    label = "Password",
                    errorMessage = state.passwordError,
                    leadingIcon = Icons.Default.Lock,
                    imeAction = ImeAction.Done,
                    testTag = "login_password_input",
                    toggleTestTag = "login_password_toggle"
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.rememberMe,
                            onCheckedChange = viewModel::onRememberMeChange,
                            modifier = Modifier.testTag("login_remember_me_checkbox")
                        )
                        Text("Remember me", fontSize = 13.sp)
                    }

                    TextButton(
                        onClick = onForgotPasswordClick,
                        modifier = Modifier.testTag("login_forgot_password_button")
                    ) {
                        Text("Forgot Password?", fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                PrimaryActionButton(
                    text = "Log In",
                    onClick = viewModel::submitLogin,
                    isLoading = state.isLoading,
                    containerColor = MapNavyPrimary,
                    testTag = "login_submit_button"
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onCustomerSignupClick,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("login_to_customer_signup_button")
                    ) {
                        Text("Customer Sign Up", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onProviderSignupClick,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("login_to_provider_signup_button")
                    ) {
                        Text("Provider Sign Up", fontSize = 12.sp)
                    }
                }

                if (isDevelopmentMode) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Development Demo Accounts",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MapNavyPrimary
                                )
                                TextButton(onClick = { showDemoAccounts = !showDemoAccounts }) {
                                    Text(if (showDemoAccounts) "Hide" else "Autofill")
                                    Icon(
                                        imageVector = if (showDemoAccounts) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null
                                    )
                                }
                            }
                            AnimatedVisibility(visible = showDemoAccounts) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    DemoAccountRow(
                                        label = "Customer (Active)",
                                        email = "customer@getatmap.demo",
                                        accent = MapBlueAccent,
                                        onSelect = { viewModel.fillDemoCredentials("customer@getatmap.demo", "GetAtMap@123") }
                                    )
                                    DemoAccountRow(
                                        label = "Provider (Approved)",
                                        email = "approved.provider@getatmap.demo",
                                        accent = MapEmerald,
                                        onSelect = { viewModel.fillDemoCredentials("approved.provider@getatmap.demo", "GetAtMap@123") }
                                    )
                                    DemoAccountRow(
                                        label = "Provider (Pending Approval)",
                                        email = "pending.provider@getatmap.demo",
                                        accent = MapWarningAmber,
                                        onSelect = { viewModel.fillDemoCredentials("pending.provider@getatmap.demo", "GetAtMap@123") }
                                    )
                                    DemoAccountRow(
                                        label = "Provider (Rejected)",
                                        email = "rejected.provider@getatmap.demo",
                                        accent = MapErrorRed,
                                        onSelect = { viewModel.fillDemoCredentials("rejected.provider@getatmap.demo", "GetAtMap@123") }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoAccountRow(
    label: String,
    email: String,
    accent: androidx.compose.ui.graphics.Color,
    onSelect: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent)
            Text(email, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onSelect) {
            Text("Use", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

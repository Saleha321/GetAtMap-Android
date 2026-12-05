package com.example.presentation.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.LocationData
import com.example.domain.model.User
import com.example.presentation.components.GetAtMapTopBar
import com.example.presentation.components.PasswordTextField
import com.example.presentation.components.PrimaryActionButton
import com.example.presentation.components.StatusBadge
import com.example.presentation.components.ValidatedTextField
import com.example.ui.screens.PrivacyPolicyDialog
import com.example.ui.theme.MapBlueAccent
import com.example.ui.theme.MapEmerald
import com.example.ui.theme.MapErrorRed
import com.example.ui.theme.MapNavyPrimary

@Composable
fun CustomerSignupScreen(
    viewModel: CustomerSignupViewModel,
    currentLocation: LocationData,
    onNavigateBack: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onRegistrationSuccess: (User) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var showTermsDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            GetAtMapTopBar(
                title = "Customer Sign Up",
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
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                if (state.registeredUser != null) {
                    val user = state.registeredUser!!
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
                                contentDescription = "Registration successful",
                                tint = MapEmerald,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Welcome to GetAtMap, ${user.fullName}!",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Your free Customer account is now active in ${user.city}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            PrimaryActionButton(
                                text = "Continue to My Account",
                                onClick = { onRegistrationSuccess(user) },
                                containerColor = MapEmerald,
                                testTag = "customer_signup_continue_button"
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Create Free Account",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MapNavyPrimary
                            )
                            Text(
                                text = "Free customer plan — no paid subscription required.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge(label = "Free Plan", color = MapEmerald)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (state.submissionError != null) {
                        Surface(
                            color = MapErrorRed.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = state.submissionError!!,
                                color = MapErrorRed,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    ValidatedTextField(
                        value = state.fullName,
                        onValueChange = viewModel::onFullNameChange,
                        label = "Full Name",
                        placeholder = "e.g. Ayesha Khan",
                        errorMessage = state.fullNameError,
                        leadingIcon = Icons.Default.Person,
                        testTag = "customer_fullname_input"
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    ValidatedTextField(
                        value = state.email,
                        onValueChange = viewModel::onEmailChange,
                        label = "Email Address",
                        placeholder = "name@example.com",
                        errorMessage = state.emailError,
                        leadingIcon = Icons.Default.Email,
                        keyboardType = KeyboardType.Email,
                        testTag = "customer_email_input"
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    ValidatedTextField(
                        value = state.phoneNumber,
                        onValueChange = viewModel::onPhoneChange,
                        label = "Phone Number",
                        placeholder = "+1 555 010 1234",
                        errorMessage = state.phoneError,
                        leadingIcon = Icons.Default.Phone,
                        keyboardType = KeyboardType.Phone,
                        testTag = "customer_phone_input"
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    ValidatedTextField(
                        value = state.city,
                        onValueChange = viewModel::onCityChange,
                        label = "City / Location",
                        placeholder = "e.g. Austin, TX",
                        errorMessage = state.cityError,
                        leadingIcon = Icons.Default.LocationCity,
                        testTag = "customer_city_input"
                    )

                    if (currentLocation.hasCoordinates) {
                        AssistChip(
                            onClick = {
                                val coordText = "Lat ${"%.3f".format(currentLocation.latitude)}, Lng ${"%.3f".format(currentLocation.longitude)}"
                                viewModel.onCityChange(coordText)
                            },
                            label = { Text("Fill from GPS coordinates") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    PasswordTextField(
                        value = state.password,
                        onValueChange = viewModel::onPasswordChange,
                        label = "Password",
                        errorMessage = state.passwordError,
                        leadingIcon = Icons.Default.Lock,
                        imeAction = ImeAction.Next,
                        testTag = "customer_password_input",
                        toggleTestTag = "customer_password_toggle"
                    )
                    Text(
                        text = "Minimum 8 characters with uppercase, lowercase, and a number.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    PasswordTextField(
                        value = state.confirmPassword,
                        onValueChange = viewModel::onConfirmPasswordChange,
                        label = "Confirm Password",
                        errorMessage = state.confirmPasswordError,
                        leadingIcon = Icons.Default.Lock,
                        imeAction = ImeAction.Done,
                        testTag = "customer_confirm_password_input",
                        toggleTestTag = "customer_confirm_password_toggle"
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = state.acceptedTerms,
                            onCheckedChange = viewModel::onTermsCheckedChange,
                            modifier = Modifier.testTag("customer_terms_checkbox")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "I agree to the ",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Terms & Privacy Policy",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MapBlueAccent
                                    ),
                                    modifier = Modifier.clickable { showTermsDialog = true }
                                )
                            }
                        }
                    }

                    if (state.termsError != null) {
                        Text(
                            text = state.termsError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    PrimaryActionButton(
                        text = "Create Free Customer Account",
                        onClick = viewModel::submit,
                        isLoading = state.isSubmitting,
                        containerColor = MapNavyPrimary,
                        testTag = "customer_signup_submit_button"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("Already have an account?", fontSize = 13.sp)
                        TextButton(onClick = onNavigateToLogin) {
                            Text("Log In", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showTermsDialog) {
        PrivacyPolicyDialog(onDismiss = { showTermsDialog = false })
    }
}

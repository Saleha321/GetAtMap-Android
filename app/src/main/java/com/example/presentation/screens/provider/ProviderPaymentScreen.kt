package com.example.presentation.screens.provider

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.PaymentMethodType
import com.example.presentation.components.DevEnvironmentNotice
import com.example.presentation.components.GetAtMapTopBar
import com.example.presentation.components.PrimaryActionButton
import com.example.ui.theme.MapBlueAccent
import com.example.ui.theme.MapEmerald
import com.example.ui.theme.MapErrorRed
import com.example.ui.theme.MapNavyPrimary

@Composable
fun ProviderPaymentScreen(
    viewModel: ProviderOnboardingViewModel,
    isDevelopmentMode: Boolean,
    onNavigateBack: () -> Unit,
    onApplicationSubmitted: (applicationId: String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val selectedPackage = state.selectedPackage

    Scaffold(
        topBar = {
            GetAtMapTopBar(
                title = "Subscription Payment",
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
                    .widthIn(max = 580.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "Step 3 of 4 • Payment & Submission",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MapBlueAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Review Order & Payment Method",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MapNavyPrimary
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Important Transparency Notice: Never fake payment success
                DevEnvironmentNotice(
                    message = if (isDevelopmentMode) {
                        "Payment gateway credentials are not connected in this build. Submitting places your payment in Pending Backend Verification (no real charge) and awaits admin approval."
                    } else {
                        "Payments are verified exclusively by the backend payment webhook before provider login is unlocked."
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Order Summary Card
                if (selectedPackage != null) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Subscription Order Summary",
                                fontWeight = FontWeight.Bold,
                                color = MapNavyPrimary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            SummaryRow("Business", state.businessName.ifBlank { "Pending Entry" })
                            SummaryRow("Applicant", state.fullName.ifBlank { "Pending Entry" })
                            SummaryRow("Plan", selectedPackage.name)
                            SummaryRow("Duration", selectedPackage.durationLabel)
                            SummaryRow("Documents Attached", "${state.documents.size} file(s)")
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Total Due", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(
                                    text = selectedPackage.priceDisplay,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    color = MapEmerald
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Select Payment Method",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MapNavyPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                PaymentMethodType.entries.forEach { method ->
                    val isSelected = state.selectedPaymentMethod == method
                    val icon: ImageVector = when (method) {
                        PaymentMethodType.CARD_GATEWAY -> Icons.Default.CreditCard
                        PaymentMethodType.BANK_TRANSFER -> Icons.Default.AccountBalance
                        PaymentMethodType.MOBILE_WALLET -> Icons.Default.Payments
                        PaymentMethodType.DEMO_SANDBOX -> Icons.Default.Science
                    }

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MapBlueAccent.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MapBlueAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { viewModel.selectPaymentMethod(method) }
                            .testTag("payment_method_${method.name}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { viewModel.selectPaymentMethod(method) }
                            )
                            Icon(imageVector = icon, contentDescription = null, tint = MapNavyPrimary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(method.displayName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    method.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (state.submissionError != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = MapErrorRed.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.submissionError!!,
                            color = MapErrorRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = MapEmerald
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Your application will enter Admin Verification once submitted. Active login unlocks only after payment & document approval.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                PrimaryActionButton(
                    text = "Submit Application & Initiate Verification",
                    onClick = { viewModel.submitApplicationAndPayment(onApplicationSubmitted) },
                    isLoading = state.isSubmitting,
                    containerColor = MapNavyPrimary,
                    testTag = "submit_provider_payment_button"
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

package com.example.presentation.screens.provider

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ApplicationStatus
import com.example.domain.model.PaymentStatus
import com.example.domain.model.ProviderApplication
import com.example.presentation.components.EmptyStateView
import com.example.presentation.components.GetAtMapTopBar
import com.example.presentation.components.StatusBadge
import com.example.presentation.components.ValidatedTextField
import com.example.ui.theme.MapBlueAccent
import com.example.ui.theme.MapEmerald
import com.example.ui.theme.MapErrorRed
import com.example.ui.theme.MapNavyPrimary
import com.example.ui.theme.MapWarningAmber

@Composable
fun AdminVerificationStatusScreen(
    applicationId: String?,
    viewModel: ProviderOnboardingViewModel,
    onNavigateBack: () -> Unit,
    onGoToLogin: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(applicationId) {
        if (!applicationId.isNullOrBlank()) {
            viewModel.loadApplicationStatus(applicationId)
        }
    }

    val displayedApp = state.viewedApplication ?: state.submittedApplication

    Scaffold(
        topBar = {
            GetAtMapTopBar(
                title = "Verification Status",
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
                // Lookup bar so returning providers can check status by ID, email, or phone
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Track Provider Application",
                            fontWeight = FontWeight.Bold,
                            color = MapNavyPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ValidatedTextField(
                            value = state.lookupQuery,
                            onValueChange = viewModel::onLookupQueryChange,
                            label = "Application ID, Email, or Phone",
                            placeholder = "e.g. APP-2026-1002 or pending.provider@getatmap.demo",
                            errorMessage = state.lookupError,
                            leadingIcon = Icons.Default.Search,
                            testTag = "status_lookup_input"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = viewModel::lookupApplicationByQuery,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MapNavyPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("status_lookup_button")
                        ) {
                            Text("Check Status", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (state.isLookingUpStatus) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp)
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (displayedApp == null) {
                    EmptyStateView(
                        icon = Icons.Default.HourglassTop,
                        title = "Enter Application Details",
                        subtitle = "Look up your submitted provider application using your Application ID (e.g. APP-2026-1002) or registered email."
                    )
                } else {
                    VerificationTrackerCard(
                        app = displayedApp,
                        onRefresh = { viewModel.loadApplicationStatus(displayedApp.id) },
                        onGoToLogin = onGoToLogin
                    )
                }
            }
        }
    }
}

@Composable
private fun VerificationTrackerCard(
    app: ProviderApplication,
    onRefresh: () -> Unit,
    onGoToLogin: () -> Unit
) {
    val overallColor = when (app.status) {
        ApplicationStatus.APPROVED -> MapEmerald
        ApplicationStatus.REJECTED -> MapErrorRed
        else -> MapWarningAmber
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verification_status_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.businessName,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MapNavyPrimary
                    )
                    Text(
                        text = "ID: ${app.id} • ${app.selectedPackage.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(label = app.status.displayName, color = overallColor)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Milestone 1: Application Submitted
            VerificationStepRow(
                title = "1. Application Submitted",
                subtitle = "Submitted on ${app.submittedAtIso.take(10)} with ${app.documents.size} document(s).",
                stepState = StepVisualState.DONE
            )

            // Milestone 2: Payment Verification
            val pay = app.paymentRecord
            val payVisualState = when (pay?.status) {
                PaymentStatus.VERIFIED -> StepVisualState.DONE
                PaymentStatus.FAILED, PaymentStatus.CANCELLED -> StepVisualState.FAILED
                else -> StepVisualState.PENDING
            }
            val paySubtitle = when {
                pay == null -> "Awaiting subscription payment initiation."
                pay.isDemoMode && pay.status == PaymentStatus.PENDING_BACKEND_VERIFICATION ->
                    "Sandbox/Demo ref ${pay.transactionReference} — Pending backend verification (not a live charge)."
                pay.status == PaymentStatus.VERIFIED ->
                    "Verified (${pay.method.displayName}, Ref: ${pay.transactionReference})."
                pay.status == PaymentStatus.FAILED ->
                    "Payment failed (${pay.transactionReference}). Please contact support."
                else ->
                    "Payment (${pay.method.displayName}) pending backend webhook verification."
            }
            VerificationStepRow(
                title = "2. Payment Verification",
                subtitle = paySubtitle,
                stepState = payVisualState
            )

            // Milestone 3: Admin Review
            val reviewState = when (app.status) {
                ApplicationStatus.APPROVED -> StepVisualState.DONE
                ApplicationStatus.REJECTED -> StepVisualState.FAILED
                else -> StepVisualState.PENDING
            }
            VerificationStepRow(
                title = "3. Admin Document & Profile Review",
                subtitle = when (app.status) {
                    ApplicationStatus.APPROVED -> "Business credentials and identity documents verified."
                    ApplicationStatus.REJECTED -> "Review completed — action required."
                    else -> "Compliance team reviews submitted license & ID after payment confirmation."
                },
                stepState = reviewState
            )

            // Milestone 4: Approval / Rejection Status
            VerificationStepRow(
                title = "4. Approval / Rejection Status",
                subtitle = when (app.status) {
                    ApplicationStatus.APPROVED -> "Approved! You may now sign in to your Provider Dashboard."
                    ApplicationStatus.REJECTED -> "Application rejected. See reviewer feedback below."
                    else -> "Pending Approval. Provider login remains restricted until approved."
                },
                stepState = reviewState
            )

            if (!app.adminNotes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = overallColor.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, overallColor.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Verification Notes",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = overallColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = app.adminNotes,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onRefresh,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("verification_refresh_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Refresh")
                }

                Button(
                    onClick = onGoToLogin,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (app.status == ApplicationStatus.APPROVED) MapEmerald else MapNavyPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("verification_go_to_login_button")
                ) {
                    Text("Go to Login", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private enum class StepVisualState {
    DONE, PENDING, FAILED
}

@Composable
private fun VerificationStepRow(
    title: String,
    subtitle: String,
    stepState: StepVisualState
) {
    val color: Color
    val icon = when (stepState) {
        StepVisualState.DONE -> {
            color = MapEmerald
            Icons.Default.CheckCircle
        }
        StepVisualState.PENDING -> {
            color = MapWarningAmber
            Icons.Default.HourglassTop
        }
        StepVisualState.FAILED -> {
            color = MapErrorRed
            Icons.Default.Cancel
        }
    }

    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .background(color.copy(alpha = 0.14f), CircleShape)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

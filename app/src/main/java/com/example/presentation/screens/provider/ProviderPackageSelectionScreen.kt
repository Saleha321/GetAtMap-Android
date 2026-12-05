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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.SubscriptionPackage
import com.example.presentation.components.EmptyStateView
import com.example.presentation.components.GetAtMapTopBar
import com.example.presentation.components.PrimaryActionButton
import com.example.presentation.components.StatusBadge
import com.example.ui.theme.MapBlueAccent
import com.example.ui.theme.MapEmerald
import com.example.ui.theme.MapNavyPrimary

@Composable
fun ProviderPackageSelectionScreen(
    viewModel: ProviderOnboardingViewModel,
    onNavigateBack: () -> Unit,
    onContinueWithPackage: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            GetAtMapTopBar(
                title = "Provider Subscriptions",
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
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "Step 1 of 4 • Choose Your Plan",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MapBlueAccent
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Provider Subscription Packages",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MapNavyPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Service providers require an active verified subscription and admin approval before receiving customer bookings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                when {
                    state.isLoadingPackages -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp)
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    state.packagesError != null -> {
                        EmptyStateView(
                            icon = Icons.Default.WorkspacePremium,
                            title = "Packages Unavailable",
                            subtitle = state.packagesError!!,
                            actionLabel = "Retry",
                            onAction = viewModel::loadPackages
                        )
                    }

                    state.packages.isEmpty() -> {
                        EmptyStateView(
                            icon = Icons.Default.WorkspacePremium,
                            title = "No Subscription Plans",
                            subtitle = "No provider subscription packages are currently published."
                        )
                    }

                    else -> {
                        state.packages.forEach { pkg ->
                            val isSelected = state.selectedPackage?.id == pkg.id
                            SubscriptionPackageCard(
                                pkg = pkg,
                                isSelected = isSelected,
                                onSelect = { viewModel.selectPackage(pkg) },
                                onViewDetails = { viewModel.inspectPackage(pkg) }
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        PrimaryActionButton(
                            text = if (state.selectedPackage != null) {
                                "Continue with ${state.selectedPackage!!.name}"
                            } else {
                                "Select a Package to Continue"
                            },
                            enabled = state.selectedPackage != null,
                            onClick = onContinueWithPackage,
                            containerColor = MapNavyPrimary,
                            testTag = "package_continue_button"
                        )
                    }
                }
            }
        }
    }

    // Package Details Dialog showing Name, Price, Duration, Features, and Subscription Benefits
    state.inspectedPackage?.let { pkg ->
        AlertDialog(
            onDismissRequest = { viewModel.inspectPackage(null) },
            title = {
                Column {
                    Text(pkg.name, fontWeight = FontWeight.Bold, color = MapNavyPrimary)
                    Text(
                        text = "${pkg.priceDisplay} • ${pkg.durationLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MapEmerald
                    )
                }
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = pkg.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Included Features", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    pkg.features.forEach { feature ->
                        FeatureBulletRow(text = feature, tint = MapBlueAccent)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Subscription Benefits", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    pkg.benefits.forEach { benefit ->
                        FeatureBulletRow(text = benefit, tint = MapEmerald)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.selectPackage(pkg) },
                    colors = ButtonDefaults.buttonColors(containerColor = MapNavyPrimary),
                    modifier = Modifier.testTag("dialog_select_package_button")
                ) {
                    Text("Select Package")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.inspectPackage(null) }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun SubscriptionPackageCard(
    pkg: SubscriptionPackage,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onViewDetails: () -> Unit
) {
    val borderColor = when {
        isSelected -> MapNavyPrimary
        pkg.isRecommended -> MapEmerald.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MapBlueAccent.copy(alpha = 0.05f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .testTag("package_card_${pkg.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pkg.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MapNavyPrimary
                    )
                    Text(
                        text = pkg.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (pkg.isRecommended) {
                    StatusBadge(label = "Recommended", color = MapEmerald)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = pkg.priceDisplay,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Duration: ${pkg.durationLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MapBlueAccent,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(10.dp))

            pkg.features.take(3).forEach { feature ->
                FeatureBulletRow(text = feature, tint = MapBlueAccent)
            }

            if (pkg.benefits.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = MapEmerald,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = pkg.benefits.first(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MapEmerald,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onViewDetails,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("package_details_${pkg.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Details")
                }

                Button(
                    onClick = onSelect,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) MapEmerald else MapNavyPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("package_select_${pkg.id}")
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Selected", fontWeight = FontWeight.Bold)
                    } else {
                        Text("Select", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureBulletRow(text: String, tint: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

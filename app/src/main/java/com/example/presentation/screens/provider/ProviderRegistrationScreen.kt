package com.example.presentation.screens.provider

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.DocumentType
import com.example.presentation.components.GetAtMapTopBar
import com.example.presentation.components.PasswordTextField
import com.example.presentation.components.PrimaryActionButton
import com.example.presentation.components.StatusBadge
import com.example.presentation.components.ValidatedTextField
import com.example.ui.theme.MapBlueAccent
import com.example.ui.theme.MapEmerald
import com.example.ui.theme.MapErrorRed
import com.example.ui.theme.MapNavyPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderRegistrationScreen(
    viewModel: ProviderOnboardingViewModel,
    onNavigateBack: () -> Unit,
    onChangePackage: () -> Unit,
    onProceedToPayment: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var categoryExpanded by remember { mutableStateOf(false) }
    var pendingDocType by remember { mutableStateOf(DocumentType.GOVERNMENT_ID) }

    // Zero-permission Storage Access Framework document picker
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            var displayName = uri.lastPathSegment ?: "document"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
                }
            }
            viewModel.attachDocument(
                type = pendingDocType,
                fileName = displayName,
                mimeType = mimeType,
                uriString = uri.toString()
            )
        }
    }

    Scaffold(
        topBar = {
            GetAtMapTopBar(
                title = "Provider Details",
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
                    text = "Step 2 of 4 • Business & Verification Info",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MapBlueAccent
                )
                Spacer(modifier = Modifier.height(6.dp))

                // Selected Subscription Summary Banner
                state.selectedPackage?.let { pkg ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MapNavyPrimary.copy(alpha = 0.06f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MapNavyPrimary.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Selected Plan: ${pkg.name}", fontWeight = FontWeight.Bold, color = MapNavyPrimary)
                                Text("${pkg.priceDisplay} • ${pkg.durationLabel}", fontSize = 12.sp, color = MapEmerald)
                            }
                            TextButton(onClick = onChangePackage) {
                                Text("Change")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                ValidatedTextField(
                    value = state.fullName,
                    onValueChange = viewModel::onFullNameChange,
                    label = "Full Name (Owner / Representative)",
                    placeholder = "e.g. Marcus Vance",
                    errorMessage = state.fullNameError,
                    leadingIcon = Icons.Default.Person,
                    testTag = "provider_fullname_input"
                )
                Spacer(modifier = Modifier.height(12.dp))

                ValidatedTextField(
                    value = state.businessName,
                    onValueChange = viewModel::onBusinessNameChange,
                    label = "Business Name",
                    placeholder = "e.g. Vance Rapid Home & Auto Care",
                    errorMessage = state.businessNameError,
                    leadingIcon = Icons.Default.Business,
                    testTag = "provider_business_name_input"
                )
                Spacer(modifier = Modifier.height(12.dp))

                ValidatedTextField(
                    value = state.email,
                    onValueChange = viewModel::onEmailChange,
                    label = "Business Email Address",
                    placeholder = "contact@yourbusiness.com",
                    errorMessage = state.emailError,
                    leadingIcon = Icons.Default.Email,
                    keyboardType = KeyboardType.Email,
                    testTag = "provider_email_input"
                )
                Spacer(modifier = Modifier.height(12.dp))

                ValidatedTextField(
                    value = state.phoneNumber,
                    onValueChange = viewModel::onPhoneChange,
                    label = "Phone Number",
                    placeholder = "+1 555 010 2001",
                    errorMessage = state.phoneError,
                    leadingIcon = Icons.Default.Phone,
                    keyboardType = KeyboardType.Phone,
                    testTag = "provider_phone_input"
                )
                Spacer(modifier = Modifier.height(12.dp))

                ValidatedTextField(
                    value = state.businessAddress,
                    onValueChange = viewModel::onAddressChange,
                    label = "Business Street Address & City",
                    placeholder = "412 Congress Ave, Austin, TX",
                    errorMessage = state.businessAddressError,
                    leadingIcon = Icons.Default.LocationOn,
                    testTag = "provider_address_input"
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Service Category Dropdown
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = !categoryExpanded }
                ) {
                    OutlinedTextField(
                        value = state.serviceCategory,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Service Category") },
                        placeholder = { Text("Select primary category") },
                        leadingIcon = { Icon(Icons.Default.Category, contentDescription = null) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        isError = state.serviceCategoryError != null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("provider_category_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        viewModel.serviceCategories.forEach { category ->
                            DropdownMenuItem(
                                text = { Text(category) },
                                onClick = {
                                    viewModel.onCategoryChange(category)
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }
                if (state.serviceCategoryError != null) {
                    Text(
                        text = state.serviceCategoryError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 12.dp, top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                ValidatedTextField(
                    value = state.businessDescription,
                    onValueChange = viewModel::onDescriptionChange,
                    label = "Business Description",
                    placeholder = "Describe your services, service radius, and experience...",
                    errorMessage = state.businessDescriptionError,
                    leadingIcon = Icons.Default.Description,
                    singleLine = false,
                    minLines = 3,
                    maxLines = 5,
                    testTag = "provider_description_input"
                )
                Spacer(modifier = Modifier.height(12.dp))

                PasswordTextField(
                    value = state.password,
                    onValueChange = viewModel::onPasswordChange,
                    label = "Account Password",
                    errorMessage = state.passwordError,
                    leadingIcon = Icons.Default.Lock,
                    imeAction = ImeAction.Next,
                    testTag = "provider_password_input"
                )
                Spacer(modifier = Modifier.height(12.dp))

                PasswordTextField(
                    value = state.confirmPassword,
                    onValueChange = viewModel::onConfirmPasswordChange,
                    label = "Confirm Account Password",
                    errorMessage = state.confirmPasswordError,
                    leadingIcon = Icons.Default.Lock,
                    imeAction = ImeAction.Done,
                    testTag = "provider_confirm_password_input"
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Required Verification Documents Section
                Text(
                    text = "Required Verification Documents",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MapNavyPrimary
                )
                Text(
                    text = "Attach clear PDF or image copies for admin verification.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                DocumentType.entries.forEach { docType ->
                    val attached = state.documents.firstOrNull { it.type == docType }
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = docType.label,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (docType.isRequired) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        StatusBadge(label = "Required", color = MapBlueAccent)
                                    }
                                }
                                if (attached != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = MapEmerald,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = attached.fileName,
                                            fontSize = 12.sp,
                                            color = MapEmerald,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                            if (attached != null) {
                                IconButton(onClick = { viewModel.removeDocument(attached.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Remove document",
                                        tint = MapErrorRed
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        pendingDocType = docType
                                        documentPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("attach_doc_${docType.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AttachFile,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Attach", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                if (state.documentsError != null) {
                    Text(
                        text = state.documentsError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = state.acceptedTerms,
                        onCheckedChange = viewModel::onTermsChange,
                        modifier = Modifier.testTag("provider_terms_checkbox")
                    )
                    Text(
                        text = "I confirm all business details and documents are accurate and agree to GetAtMap Provider Terms.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (state.termsError != null) {
                    Text(
                        text = state.termsError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                PrimaryActionButton(
                    text = "Continue to Subscription Payment",
                    onClick = {
                        if (viewModel.validateRegistrationForm()) {
                            onProceedToPayment()
                        }
                    },
                    containerColor = MapNavyPrimary,
                    testTag = "provider_proceed_to_payment_button"
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

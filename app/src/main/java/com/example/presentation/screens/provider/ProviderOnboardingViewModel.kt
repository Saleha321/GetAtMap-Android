package com.example.presentation.screens.provider

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.DocumentType
import com.example.domain.model.DocumentVerificationState
import com.example.domain.model.PaymentMethodType
import com.example.domain.model.PaymentRecord
import com.example.domain.model.ProviderApplication
import com.example.domain.model.ProviderRegistrationInput
import com.example.domain.model.SubscriptionPackage
import com.example.domain.model.VerificationDocument
import com.example.domain.repository.ProviderOnboardingRepository
import com.example.domain.usecase.GetSubscriptionPackagesUseCase
import com.example.domain.usecase.SubmitProviderOnboardingUseCase
import com.example.domain.validation.AuthValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ProviderOnboardingUiState(
    // Package Selection
    val packages: List<SubscriptionPackage> = emptyList(),
    val isLoadingPackages: Boolean = false,
    val packagesError: String? = null,
    val selectedPackage: SubscriptionPackage? = null,
    val inspectedPackage: SubscriptionPackage? = null,

    // Provider Registration Form
    val fullName: String = "",
    val businessName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val businessAddress: String = "",
    val serviceCategory: String = "",
    val businessDescription: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val documents: List<VerificationDocument> = emptyList(),
    val acceptedTerms: Boolean = false,

    // Form Validation Errors
    val fullNameError: String? = null,
    val businessNameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val businessAddressError: String? = null,
    val serviceCategoryError: String? = null,
    val businessDescriptionError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val documentsError: String? = null,
    val termsError: String? = null,

    // Payment & Submission
    val selectedPaymentMethod: PaymentMethodType = PaymentMethodType.DEMO_SANDBOX,
    val isSubmitting: Boolean = false,
    val submissionError: String? = null,
    val submittedApplication: ProviderApplication? = null,
    val paymentRecord: PaymentRecord? = null,

    // Status Lookup / Admin Verification Screen
    val lookupQuery: String = "",
    val lookupError: String? = null,
    val isLookingUpStatus: Boolean = false,
    val viewedApplication: ProviderApplication? = null
)

class ProviderOnboardingViewModel(
    private val getPackagesUseCase: GetSubscriptionPackagesUseCase,
    private val submitOnboardingUseCase: SubmitProviderOnboardingUseCase,
    private val repository: ProviderOnboardingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProviderOnboardingUiState())
    val uiState: StateFlow<ProviderOnboardingUiState> = _uiState.asStateFlow()

    val serviceCategories = listOf(
        "Home Repair & Maintenance",
        "Automotive Services",
        "Electronics & IT Repair",
        "Real Estate & Property",
        "Cleaning & Pest Control",
        "Health & Personal Care",
        "Logistics & Moving",
        "Other Local Services"
    )

    init {
        loadPackages()
    }

    fun loadPackages() {
        _uiState.update { it.copy(isLoadingPackages = true, packagesError = null) }
        viewModelScope.launch {
            getPackagesUseCase().fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            isLoadingPackages = false,
                            packages = list,
                            selectedPackage = it.selectedPackage ?: list.firstOrNull { pkg -> pkg.isRecommended }
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingPackages = false,
                            packagesError = err.message ?: "Unable to load subscription packages."
                        )
                    }
                }
            )
        }
    }

    fun inspectPackage(pkg: SubscriptionPackage?) {
        _uiState.update { it.copy(inspectedPackage = pkg) }
    }

    fun selectPackage(pkg: SubscriptionPackage) {
        _uiState.update { it.copy(selectedPackage = pkg, inspectedPackage = null) }
    }

    fun onFullNameChange(v: String) = _uiState.update { it.copy(fullName = v, fullNameError = null) }
    fun onBusinessNameChange(v: String) = _uiState.update { it.copy(businessName = v, businessNameError = null) }
    fun onEmailChange(v: String) = _uiState.update { it.copy(email = v, emailError = null) }
    fun onPhoneChange(v: String) = _uiState.update { it.copy(phoneNumber = v, phoneError = null) }
    fun onAddressChange(v: String) = _uiState.update { it.copy(businessAddress = v, businessAddressError = null) }
    fun onCategoryChange(v: String) = _uiState.update { it.copy(serviceCategory = v, serviceCategoryError = null) }
    fun onDescriptionChange(v: String) = _uiState.update { it.copy(businessDescription = v, businessDescriptionError = null) }
    fun onPasswordChange(v: String) = _uiState.update { it.copy(password = v, passwordError = null) }
    fun onConfirmPasswordChange(v: String) = _uiState.update { it.copy(confirmPassword = v, confirmPasswordError = null) }
    fun onTermsChange(checked: Boolean) = _uiState.update { it.copy(acceptedTerms = checked, termsError = null) }

    fun attachDocument(type: DocumentType, fileName: String, mimeType: String, uriString: String) {
        val doc = VerificationDocument(
            id = "doc_${UUID.randomUUID().toString().take(8)}",
            type = type,
            fileName = fileName,
            mimeType = mimeType,
            uriString = uriString,
            uploadedAtIso = "2026-12-05T12:00:00Z",
            verificationState = DocumentVerificationState.ATTACHED_LOCAL
        )
        _uiState.update { state ->
            val updated = state.documents.filterNot { it.type == type } + doc
            state.copy(documents = updated, documentsError = null)
        }
    }

    fun removeDocument(docId: String) {
        _uiState.update { state ->
            state.copy(documents = state.documents.filterNot { it.id == docId })
        }
    }

    fun validateRegistrationForm(): Boolean {
        val s = _uiState.value
        val nameRes = AuthValidator.validateFullName(s.fullName)
        val bizRes = AuthValidator.validateRequiredText(s.businessName, "Business Name", 2)
        val emailRes = AuthValidator.validateEmail(s.email)
        val phoneRes = AuthValidator.validatePhone(s.phoneNumber)
        val addrRes = AuthValidator.validateRequiredText(s.businessAddress, "Business Address", 5)
        val catRes = AuthValidator.validateRequiredText(s.serviceCategory, "Service Category", 2)
        val descRes = AuthValidator.validateRequiredText(s.businessDescription, "Business Description", 15)
        val passRes = AuthValidator.validatePassword(s.password)
        val confirmRes = AuthValidator.validateConfirmPassword(s.password, s.confirmPassword)

        val hasGovId = s.documents.any { it.type == DocumentType.GOVERNMENT_ID }
        val hasBizLicense = s.documents.any { it.type == DocumentType.BUSINESS_LICENSE }
        val docError = when {
            !hasGovId && !hasBizLicense -> "Attach both Government ID and Business License documents."
            !hasGovId -> "Government ID document is required."
            !hasBizLicense -> "Business License / Registration document is required."
            else -> null
        }

        val termsErr = if (!s.acceptedTerms) "Please accept the Provider Onboarding Terms." else null

        val allValid = nameRes.isValid && bizRes.isValid && emailRes.isValid && phoneRes.isValid &&
            addrRes.isValid && catRes.isValid && descRes.isValid && passRes.isValid &&
            confirmRes.isValid && docError == null && termsErr == null

        if (!allValid) {
            _uiState.update {
                it.copy(
                    fullNameError = nameRes.errorMessage,
                    businessNameError = bizRes.errorMessage,
                    emailError = emailRes.errorMessage,
                    phoneError = phoneRes.errorMessage,
                    businessAddressError = addrRes.errorMessage,
                    serviceCategoryError = catRes.errorMessage,
                    businessDescriptionError = descRes.errorMessage,
                    passwordError = passRes.errorMessage,
                    confirmPasswordError = confirmRes.errorMessage,
                    documentsError = docError,
                    termsError = termsErr
                )
            }
        }
        return allValid
    }

    fun selectPaymentMethod(method: PaymentMethodType) {
        _uiState.update { it.copy(selectedPaymentMethod = method, submissionError = null) }
    }

    fun submitApplicationAndPayment(onSubmitted: (applicationId: String) -> Unit) {
        val current = _uiState.value
        if (current.isSubmitting) return
        val pkg = current.selectedPackage ?: run {
            _uiState.update { it.copy(submissionError = "Please select a subscription package first.") }
            return
        }

        _uiState.update { it.copy(isSubmitting = true, submissionError = null) }

        viewModelScope.launch {
            val passwordChars = current.password.toCharArray()
            val appResult = submitOnboardingUseCase.submitApplication(
                ProviderRegistrationInput(
                    fullName = current.fullName,
                    businessName = current.businessName,
                    email = current.email,
                    phoneNumber = current.phoneNumber,
                    passwordChars = passwordChars,
                    businessAddress = current.businessAddress,
                    serviceCategory = current.serviceCategory,
                    businessDescription = current.businessDescription,
                    selectedPackage = pkg,
                    documents = current.documents
                )
            )

            appResult.fold(
                onSuccess = { app ->
                    val payResult = submitOnboardingUseCase.initiatePayment(
                        applicationId = app.id,
                        packageId = pkg.id,
                        method = current.selectedPaymentMethod
                    )
                    val refreshedApp = submitOnboardingUseCase.getApplication(app.id).getOrNull() ?: app
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            password = "",
                            confirmPassword = "",
                            submittedApplication = refreshedApp,
                            viewedApplication = refreshedApp,
                            paymentRecord = payResult.getOrNull(),
                            submissionError = payResult.exceptionOrNull()?.message
                        )
                    }
                    onSubmitted(refreshedApp.id)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submissionError = err.message ?: "Failed to submit provider application."
                        )
                    }
                }
            )
        }
    }

    fun loadApplicationStatus(applicationId: String) {
        if (applicationId.isBlank()) return
        _uiState.update { it.copy(isLookingUpStatus = true, lookupError = null) }
        viewModelScope.launch {
            submitOnboardingUseCase.getApplication(applicationId).fold(
                onSuccess = { app ->
                    _uiState.update {
                        it.copy(
                            isLookingUpStatus = false,
                            viewedApplication = app,
                            lookupError = if (app == null) "No application found for ID $applicationId." else null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLookingUpStatus = false,
                            lookupError = err.message ?: "Unable to fetch application status."
                        )
                    }
                }
            )
        }
    }

    fun onLookupQueryChange(query: String) {
        _uiState.update { it.copy(lookupQuery = query, lookupError = null) }
    }

    fun lookupApplicationByQuery() {
        val query = _uiState.value.lookupQuery.trim()
        if (query.isEmpty()) {
            _uiState.update { it.copy(lookupError = "Enter an Application ID, email, or phone number.") }
            return
        }
        _uiState.update { it.copy(isLookingUpStatus = true, lookupError = null) }
        viewModelScope.launch {
            repository.getApplicationByEmailOrPhone(query).fold(
                onSuccess = { app ->
                    _uiState.update {
                        it.copy(
                            isLookingUpStatus = false,
                            viewedApplication = app,
                            lookupError = if (app == null) "No provider application matches \"$query\"." else null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLookingUpStatus = false,
                            lookupError = err.message ?: "Lookup failed."
                        )
                    }
                }
            )
        }
    }

    fun resetOnboardingDraft() {
        _uiState.update {
            ProviderOnboardingUiState(
                packages = it.packages,
                selectedPackage = it.packages.firstOrNull { p -> p.isRecommended }
            )
        }
    }
}

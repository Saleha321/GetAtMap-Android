package com.example.domain.model

enum class AppEnvironmentMode {
    DEVELOPMENT_MOCK,
    PRODUCTION_API
}

enum class UserRole(val displayName: String) {
    CUSTOMER("Customer"),
    PROVIDER("Service Provider"),
    ADMIN("Administrator")
}

enum class AccountStatus(val displayName: String) {
    ACTIVE("Active"),
    PENDING_VERIFICATION("Pending Verification"),
    SUSPENDED("Suspended"),
    REJECTED("Rejected")
}

data class User(
    val id: String,
    val fullName: String,
    val email: String,
    val phoneNumber: String,
    val city: String,
    val role: UserRole,
    val accountStatus: AccountStatus,
    val createdAtIso: String
)

data class SubscriptionPackage(
    val id: String,
    val name: String,
    val tagline: String,
    val priceDisplay: String,
    val priceAmount: Double,
    val currency: String,
    val durationDays: Int,
    val durationLabel: String,
    val features: List<String>,
    val benefits: List<String>,
    val isRecommended: Boolean = false
)

enum class SubscriptionStatus(val displayName: String) {
    PENDING_PAYMENT("Pending Payment"),
    PENDING_VERIFICATION("Pending Verification"),
    ACTIVE("Active"),
    EXPIRED("Expired"),
    CANCELLED("Cancelled")
}

data class ProviderSubscription(
    val id: String,
    val providerId: String,
    val packageId: String,
    val packageName: String,
    val status: SubscriptionStatus,
    val startedAtIso: String?,
    val expiresAtIso: String?
)

data class ProviderProfile(
    val id: String,
    val userId: String,
    val businessName: String,
    val businessAddress: String,
    val serviceCategory: String,
    val businessDescription: String,
    val city: String,
    val activeSubscription: ProviderSubscription?,
    val isVerified: Boolean
)

enum class DocumentType(val label: String, val isRequired: Boolean) {
    GOVERNMENT_ID("Government-Issued ID / CNIC / Passport", true),
    BUSINESS_LICENSE("Business Registration / Trade License", true),
    TAX_CERTIFICATE("Tax / NTN / EIN Certificate (Optional)", false),
    INSURANCE_CERTIFICATE("Liability Insurance / Trade Permit (Optional)", false)
}

enum class DocumentVerificationState(val label: String) {
    ATTACHED_LOCAL("Attached (Pending Upload)"),
    SUBMITTED("Submitted for Review"),
    VERIFIED("Verified"),
    REJECTED("Needs Resubmission")
}

data class VerificationDocument(
    val id: String,
    val type: DocumentType,
    val fileName: String,
    val mimeType: String,
    val uriString: String,
    val uploadedAtIso: String,
    val verificationState: DocumentVerificationState = DocumentVerificationState.ATTACHED_LOCAL
)

enum class PaymentMethodType(val displayName: String, val subtitle: String) {
    CARD_GATEWAY("Credit / Debit Card (Gateway)", "Processed via external PCI-compliant checkout"),
    BANK_TRANSFER("Verified Bank Transfer", "Requires backend reconciliation & receipt check"),
    MOBILE_WALLET("Mobile Wallet", "External wallet authorization"),
    DEMO_SANDBOX("Development Sandbox (Test Only)", "Not a real financial transaction; enters verification queue")
}

enum class PaymentStatus(val displayName: String) {
    NOT_STARTED("Not Started"),
    INITIATED("Payment Initiated"),
    PENDING_BACKEND_VERIFICATION("Pending Backend Verification"),
    VERIFIED("Payment Verified"),
    FAILED("Payment Failed"),
    CANCELLED("Cancelled")
}

data class PaymentRecord(
    val id: String,
    val applicationId: String,
    val packageId: String,
    val amount: Double,
    val currency: String,
    val method: PaymentMethodType,
    val transactionReference: String,
    val status: PaymentStatus,
    val isDemoMode: Boolean,
    val initiatedAtIso: String
)

enum class ApplicationStatus(val displayName: String) {
    DRAFT("Draft"),
    PENDING_PAYMENT_VERIFICATION("Pending Payment Verification"),
    PENDING_ADMIN_REVIEW("Pending Approval"),
    APPROVED("Approved"),
    REJECTED("Rejected")
}

data class ProviderApplication(
    val id: String,
    val fullName: String,
    val businessName: String,
    val email: String,
    val phoneNumber: String,
    val businessAddress: String,
    val serviceCategory: String,
    val businessDescription: String,
    val selectedPackage: SubscriptionPackage,
    val documents: List<VerificationDocument>,
    val paymentRecord: PaymentRecord?,
    val status: ApplicationStatus,
    val adminNotes: String?,
    val submittedAtIso: String,
    val updatedAtIso: String
)

enum class BookingStatus(val displayName: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    REJECTED("Rejected"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled")
}

data class Booking(
    val id: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val providerId: String,
    val serviceName: String,
    val bookingDate: String,
    val bookingTime: String,
    val locationAddress: String,
    val notes: String,
    val priceDisplay: String,
    val status: BookingStatus,
    val rejectionReason: String? = null,
    val updatedAtIso: String
)

enum class PasswordResetStage {
    ENTER_IDENTIFIER,
    VERIFY_OTP,
    SET_NEW_PASSWORD,
    SUCCESS
}

data class PasswordResetRequest(
    val requestId: String,
    val identifier: String,
    val maskedDestination: String,
    val expiresInSeconds: Int,
    val otpVerified: Boolean,
    val stage: PasswordResetStage,
    val isDemoMode: Boolean = true
)

data class CustomerRegistrationInput(
    val fullName: String,
    val email: String,
    val phoneNumber: String,
    val passwordChars: CharArray,
    val city: String,
    val acceptedTerms: Boolean
)

data class ProviderRegistrationInput(
    val fullName: String,
    val businessName: String,
    val email: String,
    val phoneNumber: String,
    val passwordChars: CharArray,
    val businessAddress: String,
    val serviceCategory: String,
    val businessDescription: String,
    val selectedPackage: SubscriptionPackage,
    val documents: List<VerificationDocument>
)

sealed class LoginOutcome {
    data class Authenticated(
        val user: User,
        val providerProfile: ProviderProfile? = null
    ) : LoginOutcome()

    data class ProviderPendingApproval(
        val application: ProviderApplication,
        val message: String
    ) : LoginOutcome()

    data class ProviderRejected(
        val application: ProviderApplication,
        val message: String
    ) : LoginOutcome()

    data class AccountRestricted(
        val status: AccountStatus,
        val message: String
    ) : LoginOutcome()

    data class InvalidCredentials(
        val message: String
    ) : LoginOutcome()
}

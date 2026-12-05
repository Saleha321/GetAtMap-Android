package com.example.data.remote

import com.example.domain.model.ApplicationStatus
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.model.PaymentMethodType
import com.example.domain.model.PaymentStatus
import com.example.domain.model.ProviderApplication
import com.example.domain.model.SubscriptionPackage
import com.example.domain.model.User

/**
 * Exception raised when production repositories are invoked without a configured
 * backend base URL or payment gateway credential set.
 */
class BackendNotConfiguredException(
    message: String = "Backend API base URL and payment gateway credentials are not yet configured."
) : IllegalStateException(message)

/**
 * Configuration holder for future production backend wiring.
 * Base URL and gateway public keys must be injected via BuildConfig / Secrets Manager,
 * never hardcoded in source code.
 */
data class BackendConfiguration(
    val apiBaseUrl: String = "",
    val paymentGatewayPublicKey: String = "",
    val isProductionConfigured: Boolean = apiBaseUrl.isNotBlank()
)

// --- API Request / Response Contracts (Ready for Retrofit / Ktor) ---

data class CustomerRegisterApiRequest(
    val fullName: String,
    val email: String,
    val phoneNumber: String,
    val password: String,
    val city: String,
    val acceptedTermsVersion: String
)

data class LoginApiRequest(
    val identifier: String,
    val password: String
)

data class LoginApiResponse(
    val accessToken: String,
    val refreshToken: String,
    val user: User,
    val providerApplication: ProviderApplication? = null
)

data class PasswordResetRequestApiBody(
    val identifier: String
)

data class PasswordResetVerifyOtpApiBody(
    val requestId: String,
    val otpCode: String
)

data class PasswordResetConfirmApiBody(
    val requestId: String,
    val newPassword: String
)

data class ProviderApplicationApiRequest(
    val fullName: String,
    val businessName: String,
    val email: String,
    val phoneNumber: String,
    val password: String,
    val businessAddress: String,
    val serviceCategory: String,
    val businessDescription: String,
    val packageId: String,
    val documentReferences: List<String>
)

data class PaymentIntentApiRequest(
    val applicationId: String,
    val packageId: String,
    val paymentMethod: PaymentMethodType
)

data class PaymentIntentApiResponse(
    val paymentId: String,
    val clientSecretOrCheckoutUrl: String?,
    val transactionReference: String,
    val status: PaymentStatus
)

data class UpdateBookingStatusApiRequest(
    val status: BookingStatus,
    val reason: String? = null
)

/**
 * Production REST API Contract for GetAtMap Backend.
 *
 * Required Endpoints to implement on server:
 * 1.  POST /api/v1/auth/register/customer          -> Register free customer account
 * 2.  POST /api/v1/auth/login                      -> Authenticate user & return role/status/JWT
 * 3.  POST /api/v1/auth/logout                     -> Revoke refresh token
 * 4.  POST /api/v1/auth/password-reset/request     -> Issue time-limited OTP via SMS/Email
 * 5.  POST /api/v1/auth/password-reset/verify      -> Verify OTP & issue reset session token
 * 6.  POST /api/v1/auth/password-reset/confirm     -> Update password hash
 * 7.  GET  /api/v1/subscriptions/packages          -> Fetch active provider subscription plans
 * 8.  POST /api/v1/providers/applications          -> Submit provider onboarding + document URLs
 * 9.  POST /api/v1/providers/documents/presign     -> Request pre-signed S3/GCS upload URLs
 * 10. GET  /api/v1/providers/applications/{id}     -> Fetch current verification & admin review status
 * 11. POST /api/v1/payments/subscription-intent    -> Create payment intent (Stripe/PayFast/etc.)
 * 12. GET  /api/v1/payments/{id}/status            -> Poll server-verified payment status (webhook backed)
 * 13. GET  /api/v1/providers/{id}/bookings         -> Fetch provider bookings (filterable by status)
 * 14. GET  /api/v1/bookings/{id}                   -> Fetch single booking detail
 * 15. PATCH /api/v1/bookings/{id}/status           -> Authorized status transition (Accept/Reject/Complete)
 */
interface GetAtMapApiService {
    suspend fun registerCustomer(request: CustomerRegisterApiRequest): User
    suspend fun login(request: LoginApiRequest): LoginApiResponse
    suspend fun logout()
    suspend fun requestPasswordReset(body: PasswordResetRequestApiBody): String
    suspend fun verifyPasswordResetOtp(body: PasswordResetVerifyOtpApiBody): Boolean
    suspend fun confirmPasswordReset(body: PasswordResetConfirmApiBody)
    suspend fun getSubscriptionPackages(): List<SubscriptionPackage>
    suspend fun submitProviderApplication(request: ProviderApplicationApiRequest): ProviderApplication
    suspend fun getProviderApplication(applicationId: String): ProviderApplication?
    suspend fun getProviderApplicationByIdentifier(identifier: String): ProviderApplication?
    suspend fun createSubscriptionPaymentIntent(request: PaymentIntentApiRequest): PaymentIntentApiResponse
    suspend fun getProviderBookings(providerId: String): List<Booking>
    suspend fun getBookingById(bookingId: String): Booking?
    suspend fun updateBookingStatus(bookingId: String, body: UpdateBookingStatusApiRequest): Booking
}

/**
 * Payment Gateway SDK / Checkout Adapter Interface.
 * Real implementations must launch an external PCI-compliant SDK sheet or server checkout URL
 * and rely exclusively on backend webhook verification before updating subscription status.
 */
interface PaymentGatewayClient {
    suspend fun launchGatewayCheckout(
        paymentId: String,
        checkoutTokenOrUrl: String
    ): PaymentStatus
}

data class ApplicationStatusSummaryDto(
    val applicationId: String,
    val status: ApplicationStatus,
    val paymentStatus: PaymentStatus,
    val adminNotes: String?
)

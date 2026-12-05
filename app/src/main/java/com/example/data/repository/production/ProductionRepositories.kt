package com.example.data.repository.production

import com.example.data.remote.BackendConfiguration
import com.example.data.remote.BackendNotConfiguredException
import com.example.data.remote.CustomerRegisterApiRequest
import com.example.data.remote.GetAtMapApiService
import com.example.data.remote.LoginApiRequest
import com.example.data.remote.PasswordResetConfirmApiBody
import com.example.data.remote.PasswordResetRequestApiBody
import com.example.data.remote.PasswordResetVerifyOtpApiBody
import com.example.data.remote.PaymentIntentApiRequest
import com.example.data.remote.PaymentGatewayClient
import com.example.data.remote.ProviderApplicationApiRequest
import com.example.data.remote.UpdateBookingStatusApiRequest
import com.example.domain.model.AccountStatus
import com.example.domain.model.ApplicationStatus
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.model.CustomerRegistrationInput
import com.example.domain.model.LoginOutcome
import com.example.domain.model.PasswordResetRequest
import com.example.domain.model.PasswordResetStage
import com.example.domain.model.PaymentMethodType
import com.example.domain.model.PaymentRecord
import com.example.domain.model.ProviderApplication
import com.example.domain.model.ProviderProfile
import com.example.domain.model.ProviderRegistrationInput
import com.example.domain.model.SubscriptionPackage
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.BookingRepository
import com.example.domain.repository.ProviderOnboardingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow

/**
 * Production-ready repository implementations separated cleanly from Mock repositories.
 * Requires a live [GetAtMapApiService] implementation (e.g. Retrofit) and [BackendConfiguration].
 */
class ProductionAuthRepository(
    private val apiService: GetAtMapApiService?,
    private val config: BackendConfiguration
) : AuthRepository {

    private val _currentUser = MutableStateFlow<User?>(null)
    override val currentUser: StateFlow<User?> = _currentUser.asStateFlow()
    private var remembered: String? = null

    private fun requireApi(): GetAtMapApiService {
        if (!config.isProductionConfigured || apiService == null) {
            throw BackendNotConfiguredException()
        }
        return apiService
    }

    override suspend fun registerCustomer(input: CustomerRegistrationInput): Result<User> {
        return try {
            val api = requireApi()
            val password = String(input.passwordChars)
            input.passwordChars.fill('\u0000')
            val user = api.registerCustomer(
                CustomerRegisterApiRequest(
                    fullName = input.fullName.trim(),
                    email = input.email.trim(),
                    phoneNumber = input.phoneNumber.trim(),
                    password = password,
                    city = input.city.trim(),
                    acceptedTermsVersion = "2026-10"
                )
            )
            _currentUser.value = user
            Result.success(user)
        } catch (e: Exception) {
            input.passwordChars.fill('\u0000')
            Result.failure(e)
        }
    }

    override suspend fun login(
        identifier: String,
        passwordChars: CharArray,
        rememberMe: Boolean
    ): Result<LoginOutcome> {
        return try {
            val api = requireApi()
            val password = String(passwordChars)
            passwordChars.fill('\u0000')
            val response = api.login(LoginApiRequest(identifier.trim(), password))
            if (rememberMe) remembered = identifier.trim()

            val user = response.user
            val app = response.providerApplication
            if (user.role == UserRole.PROVIDER && app != null && app.status != ApplicationStatus.APPROVED) {
                return when (app.status) {
                    ApplicationStatus.REJECTED -> Result.success(
                        LoginOutcome.ProviderRejected(app, app.adminNotes ?: "Provider application rejected.")
                    )
                    else -> Result.success(
                        LoginOutcome.ProviderPendingApproval(app, "Provider application is pending approval.")
                    )
                }
            }
            if (user.accountStatus != AccountStatus.ACTIVE) {
                return Result.success(
                    LoginOutcome.AccountRestricted(user.accountStatus, "Account is ${user.accountStatus.displayName}")
                )
            }
            _currentUser.value = user
            Result.success(LoginOutcome.Authenticated(user))
        } catch (e: Exception) {
            passwordChars.fill('\u0000')
            Result.failure(e)
        }
    }

    override suspend fun logout() {
        runCatching { apiService?.logout() }
        _currentUser.value = null
    }

    override suspend fun requestPasswordReset(identifier: String): Result<PasswordResetRequest> {
        return runCatching {
            val api = requireApi()
            val requestId = api.requestPasswordReset(PasswordResetRequestApiBody(identifier.trim()))
            PasswordResetRequest(
                requestId = requestId,
                identifier = identifier.trim(),
                maskedDestination = identifier.trim(),
                expiresInSeconds = 300,
                otpVerified = false,
                stage = PasswordResetStage.VERIFY_OTP,
                isDemoMode = false
            )
        }
    }

    override suspend fun verifyResetOtp(requestId: String, otp: String): Result<PasswordResetRequest> {
        return runCatching {
            val api = requireApi()
            val valid = api.verifyPasswordResetOtp(PasswordResetVerifyOtpApiBody(requestId, otp.trim()))
            if (!valid) throw IllegalArgumentException("Invalid verification code.")
            PasswordResetRequest(
                requestId = requestId,
                identifier = "",
                maskedDestination = "",
                expiresInSeconds = 300,
                otpVerified = true,
                stage = PasswordResetStage.SET_NEW_PASSWORD,
                isDemoMode = false
            )
        }
    }

    override suspend fun completePasswordReset(requestId: String, newPasswordChars: CharArray): Result<Unit> {
        return try {
            val api = requireApi()
            val pw = String(newPasswordChars)
            newPasswordChars.fill('\u0000')
            api.confirmPasswordReset(PasswordResetConfirmApiBody(requestId, pw))
            Result.success(Unit)
        } catch (e: Exception) {
            newPasswordChars.fill('\u0000')
            Result.failure(e)
        }
    }

    override fun getRememberedIdentifier(): String? = remembered
}

class ProductionProviderOnboardingRepository(
    private val apiService: GetAtMapApiService?,
    private val paymentGatewayClient: PaymentGatewayClient?,
    private val config: BackendConfiguration
) : ProviderOnboardingRepository {

    private fun requireApi(): GetAtMapApiService {
        if (!config.isProductionConfigured || apiService == null) {
            throw BackendNotConfiguredException()
        }
        return apiService
    }

    override suspend fun getSubscriptionPackages(): Result<List<SubscriptionPackage>> =
        runCatching { requireApi().getSubscriptionPackages() }

    override suspend fun submitProviderApplication(input: ProviderRegistrationInput): Result<ProviderApplication> {
        return try {
            val api = requireApi()
            val password = String(input.passwordChars)
            input.passwordChars.fill('\u0000')
            val app = api.submitProviderApplication(
                ProviderApplicationApiRequest(
                    fullName = input.fullName.trim(),
                    businessName = input.businessName.trim(),
                    email = input.email.trim(),
                    phoneNumber = input.phoneNumber.trim(),
                    password = password,
                    businessAddress = input.businessAddress.trim(),
                    serviceCategory = input.serviceCategory.trim(),
                    businessDescription = input.businessDescription.trim(),
                    packageId = input.selectedPackage.id,
                    documentReferences = input.documents.map { it.uriString }
                )
            )
            Result.success(app)
        } catch (e: Exception) {
            input.passwordChars.fill('\u0000')
            Result.failure(e)
        }
    }

    override suspend fun initiateSubscriptionPayment(
        applicationId: String,
        packageId: String,
        method: PaymentMethodType
    ): Result<PaymentRecord> = runCatching {
        val api = requireApi()
        val gateway = paymentGatewayClient
            ?: throw BackendNotConfiguredException("Payment gateway client is not configured.")
        val intent = api.createSubscriptionPaymentIntent(
            PaymentIntentApiRequest(applicationId, packageId, method)
        )
        val status = gateway.launchGatewayCheckout(
            paymentId = intent.paymentId,
            checkoutTokenOrUrl = intent.clientSecretOrCheckoutUrl.orEmpty()
        )
        PaymentRecord(
            id = intent.paymentId,
            applicationId = applicationId,
            packageId = packageId,
            amount = 0.0,
            currency = "USD",
            method = method,
            transactionReference = intent.transactionReference,
            status = status,
            isDemoMode = false,
            initiatedAtIso = ""
        )
    }

    override suspend fun getApplicationById(applicationId: String): Result<ProviderApplication?> =
        runCatching { requireApi().getProviderApplication(applicationId) }

    override suspend fun getApplicationByEmailOrPhone(identifier: String): Result<ProviderApplication?> =
        runCatching { requireApi().getProviderApplicationByIdentifier(identifier) }

    override fun observeApplication(applicationId: String): Flow<ProviderApplication?> = flow {
        emit(requireApi().getProviderApplication(applicationId))
    }

    override suspend fun getProviderProfileForUser(userId: String): Result<ProviderProfile?> =
        Result.failure(BackendNotConfiguredException())
}

class ProductionBookingRepository(
    private val apiService: GetAtMapApiService?,
    private val config: BackendConfiguration
) : BookingRepository {

    private fun requireApi(): GetAtMapApiService {
        if (!config.isProductionConfigured || apiService == null) {
            throw BackendNotConfiguredException()
        }
        return apiService
    }

    override fun observeProviderBookings(providerId: String): Flow<List<Booking>> = flow {
        emit(requireApi().getProviderBookings(providerId))
    }

    override suspend fun getBookingById(bookingId: String): Result<Booking?> =
        runCatching { requireApi().getBookingById(bookingId) }

    override suspend fun updateBookingStatus(
        bookingId: String,
        providerId: String,
        newStatus: BookingStatus,
        reason: String?
    ): Result<Booking> = runCatching {
        requireApi().updateBookingStatus(
            bookingId = bookingId,
            body = UpdateBookingStatusApiRequest(newStatus, reason)
        )
    }
}

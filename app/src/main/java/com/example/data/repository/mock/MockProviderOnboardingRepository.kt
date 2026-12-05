package com.example.data.repository.mock

import com.example.data.security.PasswordHasher
import com.example.domain.model.AccountStatus
import com.example.domain.model.ApplicationStatus
import com.example.domain.model.DocumentVerificationState
import com.example.domain.model.PaymentMethodType
import com.example.domain.model.PaymentRecord
import com.example.domain.model.PaymentStatus
import com.example.domain.model.ProviderApplication
import com.example.domain.model.ProviderProfile
import com.example.domain.model.ProviderRegistrationInput
import com.example.domain.model.SubscriptionPackage
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.ProviderOnboardingRepository
import com.example.domain.validation.AuthValidator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * Development-only implementation of [ProviderOnboardingRepository].
 *
 * Important safeguards:
 * - NEVER fakes payment success (payment enters [PaymentStatus.PENDING_BACKEND_VERIFICATION]).
 * - NEVER auto-approves providers (application enters [ApplicationStatus.PENDING_PAYMENT_VERIFICATION]
 *   or [ApplicationStatus.PENDING_ADMIN_REVIEW]).
 */
class MockProviderOnboardingRepository(
    private val store: InMemoryDevDataStore,
    private val simulatedDelayMs: Long = 200L
) : ProviderOnboardingRepository {

    override suspend fun getSubscriptionPackages(): Result<List<SubscriptionPackage>> {
        if (simulatedDelayMs > 0) delay(simulatedDelayMs)
        return Result.success(store.packages)
    }

    override suspend fun submitProviderApplication(input: ProviderRegistrationInput): Result<ProviderApplication> {
        if (simulatedDelayMs > 0) delay(simulatedDelayMs)
        val trimmedEmail = input.email.trim().lowercase()
        val normalizedPhone = AuthValidator.normalizePhone(input.phoneNumber)

        val duplicateUser = store.usersById.values.any {
            it.user.email.equals(trimmedEmail, ignoreCase = true) ||
                AuthValidator.normalizePhone(it.user.phoneNumber) == normalizedPhone
        }
        val duplicateApp = store.applicationsFlow.value.values.any {
            it.email.equals(trimmedEmail, ignoreCase = true) ||
                AuthValidator.normalizePhone(it.phoneNumber) == normalizedPhone
        }

        if (duplicateUser || duplicateApp) {
            input.passwordChars.fill('\u0000')
            return Result.failure(
                IllegalStateException("An account or provider application with this email or phone already exists.")
            )
        }

        val userId = "usr_${UUID.randomUUID().toString().take(8)}"
        val salt = PasswordHasher.generateSaltHex()
        val hash = PasswordHasher.hashPassword(input.passwordChars, salt)
        input.passwordChars.fill('\u0000')

        val pendingUser = User(
            id = userId,
            fullName = input.fullName.trim(),
            email = trimmedEmail,
            phoneNumber = normalizedPhone,
            city = input.businessAddress.trim(),
            role = UserRole.PROVIDER,
            accountStatus = AccountStatus.PENDING_VERIFICATION,
            createdAtIso = "2026-12-05T12:00:00Z"
        )
        store.usersById[userId] = DevCredentialRecord(
            user = pendingUser,
            saltHex = salt,
            passwordHashHex = hash
        )

        val appId = "APP-2026-${(1004..9999).random()}"
        val submittedDocs = input.documents.map {
            it.copy(verificationState = DocumentVerificationState.SUBMITTED)
        }

        val application = ProviderApplication(
            id = appId,
            fullName = input.fullName.trim(),
            businessName = input.businessName.trim(),
            email = trimmedEmail,
            phoneNumber = normalizedPhone,
            businessAddress = input.businessAddress.trim(),
            serviceCategory = input.serviceCategory.trim(),
            businessDescription = input.businessDescription.trim(),
            selectedPackage = input.selectedPackage,
            documents = submittedDocs,
            paymentRecord = null,
            status = ApplicationStatus.PENDING_PAYMENT_VERIFICATION,
            adminNotes = "Application submitted. Complete or verify subscription payment before admin review begins.",
            submittedAtIso = "2026-12-05T12:00:00Z",
            updatedAtIso = "2026-12-05T12:00:00Z"
        )

        store.applicationsFlow.value = store.applicationsFlow.value + (appId to application)
        return Result.success(application)
    }

    override suspend fun initiateSubscriptionPayment(
        applicationId: String,
        packageId: String,
        method: PaymentMethodType
    ): Result<PaymentRecord> {
        if (simulatedDelayMs > 0) delay(simulatedDelayMs)
        val existingApp = store.applicationsFlow.value[applicationId]
            ?: return Result.failure(IllegalArgumentException("Provider application $applicationId not found."))

        val pkg = store.packages.firstOrNull { it.id == packageId }
            ?: existingApp.selectedPackage

        // Never fake payment verification or auto-approve!
        // Gateway/Bank/Sandbox submissions enter PENDING_BACKEND_VERIFICATION until server webhook confirms.
        val isDemo = method == PaymentMethodType.DEMO_SANDBOX
        val paymentRecord = PaymentRecord(
            id = "pay_${UUID.randomUUID().toString().take(8)}",
            applicationId = applicationId,
            packageId = pkg.id,
            amount = pkg.priceAmount,
            currency = pkg.currency,
            method = method,
            transactionReference = if (isDemo) {
                "SANDBOX-REF-${UUID.randomUUID().toString().take(6).uppercase()}"
            } else {
                "PENDING-GW-${UUID.randomUUID().toString().take(6).uppercase()}"
            },
            status = PaymentStatus.PENDING_BACKEND_VERIFICATION,
            isDemoMode = true,
            initiatedAtIso = "2026-12-05T12:02:00Z"
        )

        val updatedApp = existingApp.copy(
            paymentRecord = paymentRecord,
            status = ApplicationStatus.PENDING_PAYMENT_VERIFICATION,
            adminNotes = if (isDemo) {
                "Development sandbox payment recorded (no real charge). Pending backend payment verification and admin review."
            } else {
                "Payment intent created (${method.displayName}). Awaiting payment gateway webhook verification and admin approval."
            },
            updatedAtIso = "2026-12-05T12:02:00Z"
        )

        store.applicationsFlow.value = store.applicationsFlow.value + (applicationId to updatedApp)
        return Result.success(paymentRecord)
    }

    override suspend fun getApplicationById(applicationId: String): Result<ProviderApplication?> {
        if (simulatedDelayMs > 0) delay(simulatedDelayMs)
        return Result.success(store.applicationsFlow.value[applicationId])
    }

    override suspend fun getApplicationByEmailOrPhone(identifier: String): Result<ProviderApplication?> {
        if (simulatedDelayMs > 0) delay(simulatedDelayMs)
        return Result.success(store.findApplicationByIdentifier(identifier))
    }

    override fun observeApplication(applicationId: String): Flow<ProviderApplication?> {
        return store.applicationsFlow.map { it[applicationId] }
    }

    override suspend fun getProviderProfileForUser(userId: String): Result<ProviderProfile?> {
        return Result.success(store.providerProfilesByUserId[userId])
    }
}

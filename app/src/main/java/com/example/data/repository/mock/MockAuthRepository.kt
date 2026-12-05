package com.example.data.repository.mock

import com.example.data.security.PasswordHasher
import com.example.domain.model.AccountStatus
import com.example.domain.model.ApplicationStatus
import com.example.domain.model.CustomerRegistrationInput
import com.example.domain.model.LoginOutcome
import com.example.domain.model.PasswordResetRequest
import com.example.domain.model.PasswordResetStage
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.repository.AuthRepository
import com.example.domain.validation.AuthValidator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

/**
 * Development-only in-memory implementation of [AuthRepository].
 * Enforces real validation, duplicate prevention, salted credential hashing,
 * and role/approval gates for Providers.
 */
class MockAuthRepository(
    private val store: InMemoryDevDataStore,
    private val simulatedDelayMs: Long = 200L
) : AuthRepository {

    override val currentUser: StateFlow<User?> = store.currentUserFlow

    override suspend fun registerCustomer(input: CustomerRegistrationInput): Result<User> {
        if (simulatedDelayMs > 0) delay(simulatedDelayMs)
        val trimmedEmail = input.email.trim().lowercase()
        val normalizedPhone = AuthValidator.normalizePhone(input.phoneNumber)

        val duplicateEmail = store.usersById.values.any {
            it.user.email.equals(trimmedEmail, ignoreCase = true)
        }
        if (duplicateEmail) {
            input.passwordChars.fill('\u0000')
            return Result.failure(IllegalStateException("An account with this email address already exists."))
        }

        val duplicatePhone = store.usersById.values.any {
            AuthValidator.normalizePhone(it.user.phoneNumber) == normalizedPhone
        }
        if (duplicatePhone) {
            input.passwordChars.fill('\u0000')
            return Result.failure(IllegalStateException("An account with this phone number already exists."))
        }

        val userId = "usr_${UUID.randomUUID().toString().take(8)}"
        val salt = PasswordHasher.generateSaltHex()
        val hash = PasswordHasher.hashPassword(input.passwordChars, salt)
        input.passwordChars.fill('\u0000')

        val newUser = User(
            id = userId,
            fullName = input.fullName.trim(),
            email = trimmedEmail,
            phoneNumber = normalizedPhone,
            city = input.city.trim(),
            role = UserRole.CUSTOMER,
            accountStatus = AccountStatus.ACTIVE,
            createdAtIso = "2026-12-05T12:00:00Z"
        )

        store.usersById[userId] = DevCredentialRecord(
            user = newUser,
            saltHex = salt,
            passwordHashHex = hash
        )
        store.currentUserFlow.value = newUser
        return Result.success(newUser)
    }

    override suspend fun login(
        identifier: String,
        passwordChars: CharArray,
        rememberMe: Boolean
    ): Result<LoginOutcome> {
        if (simulatedDelayMs > 0) delay(simulatedDelayMs)
        val record = store.findUserRecordByIdentifier(identifier)
        if (record == null) {
            passwordChars.fill('\u0000')
            return Result.success(
                LoginOutcome.InvalidCredentials("No account found matching that email or phone number.")
            )
        }

        val passwordValid = PasswordHasher.verifyPassword(
            passwordChars = passwordChars,
            saltHex = record.saltHex,
            expectedHashHex = record.passwordHashHex
        )
        passwordChars.fill('\u0000')

        if (!passwordValid) {
            return Result.success(
                LoginOutcome.InvalidCredentials("Incorrect password. Please try again or reset your password.")
            )
        }

        if (rememberMe) {
            store.rememberedIdentifier = identifier.trim()
        } else {
            store.rememberedIdentifier = null
        }

        val user = record.user
        if (user.role == UserRole.PROVIDER) {
            val application = store.findApplicationByIdentifier(user.email)
            if (application != null && application.status != ApplicationStatus.APPROVED) {
                return when (application.status) {
                    ApplicationStatus.REJECTED -> Result.success(
                        LoginOutcome.ProviderRejected(
                            application = application,
                            message = application.adminNotes
                                ?: "Your provider application was not approved. Review the feedback for details."
                        )
                    )
                    ApplicationStatus.PENDING_PAYMENT_VERIFICATION -> Result.success(
                        LoginOutcome.ProviderPendingApproval(
                            application = application,
                            message = "Your subscription payment is pending backend verification. Provider access unlocks after payment verification and admin approval."
                        )
                    )
                    ApplicationStatus.PENDING_ADMIN_REVIEW, ApplicationStatus.DRAFT -> Result.success(
                        LoginOutcome.ProviderPendingApproval(
                            application = application,
                            message = "Your provider application (${application.id}) is under admin review. You will be able to log in once approved."
                        )
                    )
                    ApplicationStatus.APPROVED -> {
                        val profile = store.providerProfilesByUserId[user.id]
                        store.currentUserFlow.value = user
                        Result.success(LoginOutcome.Authenticated(user, profile))
                    }
                }
            }

            if (user.accountStatus != AccountStatus.ACTIVE) {
                return Result.success(
                    LoginOutcome.AccountRestricted(
                        status = user.accountStatus,
                        message = "Your provider account is currently ${user.accountStatus.displayName}."
                    )
                )
            }

            val profile = store.providerProfilesByUserId[user.id]
            store.currentUserFlow.value = user
            return Result.success(LoginOutcome.Authenticated(user, profile))
        }

        if (user.accountStatus != AccountStatus.ACTIVE) {
            return Result.success(
                LoginOutcome.AccountRestricted(
                    status = user.accountStatus,
                    message = "Your account status is ${user.accountStatus.displayName}."
                )
            )
        }

        store.currentUserFlow.value = user
        return Result.success(LoginOutcome.Authenticated(user))
    }

    override suspend fun logout() {
        store.currentUserFlow.value = null
    }

    override suspend fun requestPasswordReset(identifier: String): Result<PasswordResetRequest> {
        if (simulatedDelayMs > 0) delay(simulatedDelayMs)
        val record = store.findUserRecordByIdentifier(identifier)
            ?: return Result.failure(IllegalArgumentException("No account registered with that email or phone number."))

        val requestId = "rst_${UUID.randomUUID().toString().take(8)}"
        val masked = maskDestination(identifier.trim())
        // Development-mode test OTP code: 123456 (no real SMS/Email gateway connected)
        val devOtpCode = "123456"

        store.resetRequests[requestId] = DevPasswordResetEntry(
            requestId = requestId,
            userId = record.user.id,
            identifier = identifier.trim(),
            maskedDestination = masked,
            otpCode = devOtpCode,
            otpVerified = false
        )

        return Result.success(
            PasswordResetRequest(
                requestId = requestId,
                identifier = identifier.trim(),
                maskedDestination = masked,
                expiresInSeconds = 300,
                otpVerified = false,
                stage = PasswordResetStage.VERIFY_OTP,
                isDemoMode = true
            )
        )
    }

    override suspend fun verifyResetOtp(requestId: String, otp: String): Result<PasswordResetRequest> {
        if (simulatedDelayMs > 0) delay(simulatedDelayMs)
        val entry = store.resetRequests[requestId]
            ?: return Result.failure(IllegalStateException("Reset session expired. Please request a new code."))

        if (otp.trim() != entry.otpCode) {
            return Result.failure(IllegalArgumentException("Invalid verification code. (Development test code: 123456)"))
        }

        entry.otpVerified = true
        return Result.success(
            PasswordResetRequest(
                requestId = entry.requestId,
                identifier = entry.identifier,
                maskedDestination = entry.maskedDestination,
                expiresInSeconds = 300,
                otpVerified = true,
                stage = PasswordResetStage.SET_NEW_PASSWORD,
                isDemoMode = true
            )
        )
    }

    override suspend fun completePasswordReset(
        requestId: String,
        newPasswordChars: CharArray
    ): Result<Unit> {
        if (simulatedDelayMs > 0) delay(simulatedDelayMs)
        val entry = store.resetRequests[requestId]
        if (entry == null || !entry.otpVerified) {
            newPasswordChars.fill('\u0000')
            return Result.failure(IllegalStateException("OTP verification is required before updating your password."))
        }

        val record = store.usersById[entry.userId]
        if (record == null) {
            newPasswordChars.fill('\u0000')
            return Result.failure(IllegalStateException("Account record could not be located."))
        }

        val newSalt = PasswordHasher.generateSaltHex()
        val newHash = PasswordHasher.hashPassword(newPasswordChars, newSalt)
        newPasswordChars.fill('\u0000')

        store.usersById[entry.userId] = record.copy(
            saltHex = newSalt,
            passwordHashHex = newHash
        )
        store.resetRequests.remove(requestId)
        return Result.success(Unit)
    }

    override fun getRememberedIdentifier(): String? = store.rememberedIdentifier

    private fun maskDestination(identifier: String): String {
        return if (identifier.contains("@")) {
            val parts = identifier.split("@")
            val name = parts.firstOrNull().orEmpty()
            val domain = parts.getOrNull(1).orEmpty()
            val prefix = name.take(2)
            "$prefix***@$domain"
        } else {
            val tail = identifier.takeLast(4)
            "***-***-$tail"
        }
    }
}

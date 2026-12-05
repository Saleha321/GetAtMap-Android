package com.example.domain.usecase

import com.example.domain.model.CustomerRegistrationInput
import com.example.domain.model.LoginOutcome
import com.example.domain.model.PasswordResetRequest
import com.example.domain.model.User
import com.example.domain.repository.AuthRepository

class RegisterCustomerUseCase(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(input: CustomerRegistrationInput): Result<User> {
        return authRepository.registerCustomer(input)
    }
}

class LoginUseCase(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        identifier: String,
        passwordChars: CharArray,
        rememberMe: Boolean
    ): Result<LoginOutcome> {
        return authRepository.login(identifier, passwordChars, rememberMe)
    }
}

class PasswordResetUseCase(
    private val authRepository: AuthRepository
) {
    suspend fun requestOtp(identifier: String): Result<PasswordResetRequest> {
        return authRepository.requestPasswordReset(identifier)
    }

    suspend fun verifyOtp(requestId: String, otp: String): Result<PasswordResetRequest> {
        return authRepository.verifyResetOtp(requestId, otp)
    }

    suspend fun resetPassword(requestId: String, newPasswordChars: CharArray): Result<Unit> {
        return authRepository.completePasswordReset(requestId, newPasswordChars)
    }
}

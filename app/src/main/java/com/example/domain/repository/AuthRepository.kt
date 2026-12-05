package com.example.domain.repository

import com.example.domain.model.CustomerRegistrationInput
import com.example.domain.model.LoginOutcome
import com.example.domain.model.PasswordResetRequest
import com.example.domain.model.User
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val currentUser: StateFlow<User?>

    suspend fun registerCustomer(input: CustomerRegistrationInput): Result<User>

    suspend fun login(
        identifier: String,
        passwordChars: CharArray,
        rememberMe: Boolean
    ): Result<LoginOutcome>

    suspend fun logout()

    suspend fun requestPasswordReset(identifier: String): Result<PasswordResetRequest>

    suspend fun verifyResetOtp(requestId: String, otp: String): Result<PasswordResetRequest>

    suspend fun completePasswordReset(requestId: String, newPasswordChars: CharArray): Result<Unit>

    fun getRememberedIdentifier(): String?
}

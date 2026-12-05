package com.example.domain.repository

import com.example.domain.model.PaymentMethodType
import com.example.domain.model.PaymentRecord
import com.example.domain.model.ProviderApplication
import com.example.domain.model.ProviderProfile
import com.example.domain.model.ProviderRegistrationInput
import com.example.domain.model.SubscriptionPackage
import kotlinx.coroutines.flow.Flow

interface ProviderOnboardingRepository {
    suspend fun getSubscriptionPackages(): Result<List<SubscriptionPackage>>

    suspend fun submitProviderApplication(input: ProviderRegistrationInput): Result<ProviderApplication>

    suspend fun initiateSubscriptionPayment(
        applicationId: String,
        packageId: String,
        method: PaymentMethodType
    ): Result<PaymentRecord>

    suspend fun getApplicationById(applicationId: String): Result<ProviderApplication?>

    suspend fun getApplicationByEmailOrPhone(identifier: String): Result<ProviderApplication?>

    fun observeApplication(applicationId: String): Flow<ProviderApplication?>

    suspend fun getProviderProfileForUser(userId: String): Result<ProviderProfile?>
}

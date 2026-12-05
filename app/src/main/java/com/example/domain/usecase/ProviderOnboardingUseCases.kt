package com.example.domain.usecase

import com.example.domain.model.PaymentMethodType
import com.example.domain.model.PaymentRecord
import com.example.domain.model.ProviderApplication
import com.example.domain.model.ProviderProfile
import com.example.domain.model.ProviderRegistrationInput
import com.example.domain.model.SubscriptionPackage
import com.example.domain.repository.ProviderOnboardingRepository
import kotlinx.coroutines.flow.Flow

class GetSubscriptionPackagesUseCase(
    private val repository: ProviderOnboardingRepository
) {
    suspend operator fun invoke(): Result<List<SubscriptionPackage>> {
        return repository.getSubscriptionPackages()
    }
}

class SubmitProviderOnboardingUseCase(
    private val repository: ProviderOnboardingRepository
) {
    suspend fun submitApplication(input: ProviderRegistrationInput): Result<ProviderApplication> {
        return repository.submitProviderApplication(input)
    }

    suspend fun initiatePayment(
        applicationId: String,
        packageId: String,
        method: PaymentMethodType
    ): Result<PaymentRecord> {
        return repository.initiateSubscriptionPayment(applicationId, packageId, method)
    }

    suspend fun getApplication(applicationId: String): Result<ProviderApplication?> {
        return repository.getApplicationById(applicationId)
    }

    fun observeApplication(applicationId: String): Flow<ProviderApplication?> {
        return repository.observeApplication(applicationId)
    }

    suspend fun getProviderProfile(userId: String): Result<ProviderProfile?> {
        return repository.getProviderProfileForUser(userId)
    }
}

package com.example.di

import com.example.data.LocationStateManager
import com.example.data.NetworkMonitor
import com.example.data.remote.BackendConfiguration
import com.example.data.repository.mock.InMemoryDevDataStore
import com.example.data.repository.mock.MockAuthRepository
import com.example.data.repository.mock.MockBookingRepository
import com.example.data.repository.mock.MockProviderOnboardingRepository
import com.example.data.repository.production.ProductionAuthRepository
import com.example.data.repository.production.ProductionBookingRepository
import com.example.data.repository.production.ProductionProviderOnboardingRepository
import com.example.domain.model.AppEnvironmentMode
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.BookingRepository
import com.example.domain.repository.ProviderOnboardingRepository
import com.example.domain.usecase.GetSubscriptionPackagesUseCase
import com.example.domain.usecase.LoginUseCase
import com.example.domain.usecase.ManageBookingUseCase
import com.example.domain.usecase.PasswordResetUseCase
import com.example.domain.usecase.RegisterCustomerUseCase
import com.example.domain.usecase.SubmitProviderOnboardingUseCase

/**
 * Dependency injection container using clean constructor injection.
 * Switches cleanly between [AppEnvironmentMode.DEVELOPMENT_MOCK] and [AppEnvironmentMode.PRODUCTION_API].
 */
class AppContainer(
    val locationStateManager: LocationStateManager,
    val networkMonitor: NetworkMonitor,
    val environmentMode: AppEnvironmentMode = AppEnvironmentMode.DEVELOPMENT_MOCK,
    backendConfig: BackendConfiguration = BackendConfiguration(),
    private val simulatedDelayMs: Long = 200L
) {
    private val devStore: InMemoryDevDataStore by lazy { InMemoryDevDataStore() }

    val authRepository: AuthRepository by lazy {
        when (environmentMode) {
            AppEnvironmentMode.DEVELOPMENT_MOCK -> MockAuthRepository(devStore, simulatedDelayMs)
            AppEnvironmentMode.PRODUCTION_API -> ProductionAuthRepository(null, backendConfig)
        }
    }

    val providerOnboardingRepository: ProviderOnboardingRepository by lazy {
        when (environmentMode) {
            AppEnvironmentMode.DEVELOPMENT_MOCK -> MockProviderOnboardingRepository(devStore, simulatedDelayMs)
            AppEnvironmentMode.PRODUCTION_API -> ProductionProviderOnboardingRepository(null, null, backendConfig)
        }
    }

    val bookingRepository: BookingRepository by lazy {
        when (environmentMode) {
            AppEnvironmentMode.DEVELOPMENT_MOCK -> MockBookingRepository(devStore, simulatedDelayMs)
            AppEnvironmentMode.PRODUCTION_API -> ProductionBookingRepository(null, backendConfig)
        }
    }

    // Domain Use Cases
    val registerCustomerUseCase by lazy { RegisterCustomerUseCase(authRepository) }
    val loginUseCase by lazy { LoginUseCase(authRepository) }
    val passwordResetUseCase by lazy { PasswordResetUseCase(authRepository) }
    val getSubscriptionPackagesUseCase by lazy { GetSubscriptionPackagesUseCase(providerOnboardingRepository) }
    val submitProviderOnboardingUseCase by lazy { SubmitProviderOnboardingUseCase(providerOnboardingRepository) }
    val manageBookingUseCase by lazy { ManageBookingUseCase(bookingRepository) }
}

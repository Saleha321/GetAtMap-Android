package com.example.presentation.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.LoginOutcome
import com.example.domain.model.ProviderApplication
import com.example.domain.model.ProviderProfile
import com.example.domain.model.User
import com.example.domain.repository.AuthRepository
import com.example.domain.usecase.LoginUseCase
import com.example.domain.validation.AuthValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val identifier: String = "",
    val password: String = "",
    val rememberMe: Boolean = false,
    val identifierError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null,
    val blockedApplication: ProviderApplication? = null,
    val blockedStatusTitle: String? = null,
    val blockedStatusMessage: String? = null,
    val isLoading: Boolean = false,
    val authenticatedUser: User? = null,
    val authenticatedProviderProfile: ProviderProfile? = null
)

class LoginViewModel(
    private val loginUseCase: LoginUseCase,
    authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LoginUiState(
            identifier = authRepository.getRememberedIdentifier().orEmpty(),
            rememberMe = authRepository.getRememberedIdentifier() != null
        )
    )
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onIdentifierChange(value: String) {
        _uiState.update {
            it.copy(
                identifier = value,
                identifierError = null,
                generalError = null,
                blockedApplication = null,
                blockedStatusMessage = null
            )
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                passwordError = null,
                generalError = null
            )
        }
    }

    fun onRememberMeChange(checked: Boolean) {
        _uiState.update { it.copy(rememberMe = checked) }
    }

    fun fillDemoCredentials(email: String, password: String) {
        _uiState.update {
            it.copy(
                identifier = email,
                password = password,
                identifierError = null,
                passwordError = null,
                generalError = null,
                blockedApplication = null,
                blockedStatusMessage = null
            )
        }
    }

    fun clearNavigationEvent() {
        _uiState.update { it.copy(authenticatedUser = null, authenticatedProviderProfile = null) }
    }

    fun submitLogin() {
        val current = _uiState.value
        if (current.isLoading) return

        val idRes = AuthValidator.validateEmailOrPhone(current.identifier)
        val pwRes = AuthValidator.validateLoginPassword(current.password)

        if (!idRes.isValid || !pwRes.isValid) {
            _uiState.update {
                it.copy(
                    identifierError = idRes.errorMessage,
                    passwordError = pwRes.errorMessage
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                generalError = null,
                blockedApplication = null,
                blockedStatusMessage = null
            )
        }

        viewModelScope.launch {
            val passwordChars = current.password.toCharArray()
            val result = loginUseCase(
                identifier = current.identifier,
                passwordChars = passwordChars,
                rememberMe = current.rememberMe
            )

            result.fold(
                onSuccess = { outcome ->
                    when (outcome) {
                        is LoginOutcome.Authenticated -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    password = "",
                                    authenticatedUser = outcome.user,
                                    authenticatedProviderProfile = outcome.providerProfile
                                )
                            }
                        }
                        is LoginOutcome.ProviderPendingApproval -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    blockedApplication = outcome.application,
                                    blockedStatusTitle = "Application Pending Approval",
                                    blockedStatusMessage = outcome.message
                                )
                            }
                        }
                        is LoginOutcome.ProviderRejected -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    blockedApplication = outcome.application,
                                    blockedStatusTitle = "Application Rejected",
                                    blockedStatusMessage = outcome.message
                                )
                            }
                        }
                        is LoginOutcome.AccountRestricted -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    generalError = outcome.message
                                )
                            }
                        }
                        is LoginOutcome.InvalidCredentials -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    generalError = outcome.message
                                )
                            }
                        }
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = err.message ?: "Unable to sign in right now."
                        )
                    }
                }
            )
        }
    }
}

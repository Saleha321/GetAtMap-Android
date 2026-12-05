package com.example.presentation.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.PasswordResetStage
import com.example.domain.usecase.PasswordResetUseCase
import com.example.domain.validation.AuthValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ForgotPasswordUiState(
    val stage: PasswordResetStage = PasswordResetStage.ENTER_IDENTIFIER,
    val identifier: String = "",
    val identifierError: String? = null,
    val requestId: String? = null,
    val maskedDestination: String = "",
    val otpCode: String = "",
    val otpError: String? = null,
    val newPassword: String = "",
    val newPasswordError: String? = null,
    val confirmPassword: String = "",
    val confirmPasswordError: String? = null,
    val isDemoMode: Boolean = true,
    val generalError: String? = null,
    val isLoading: Boolean = false
)

class ForgotPasswordViewModel(
    private val passwordResetUseCase: PasswordResetUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    fun onIdentifierChange(value: String) {
        _uiState.update { it.copy(identifier = value, identifierError = null, generalError = null) }
    }

    fun onOtpChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(otpCode = filtered, otpError = null, generalError = null) }
    }

    fun onNewPasswordChange(value: String) {
        _uiState.update { it.copy(newPassword = value, newPasswordError = null, generalError = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, confirmPasswordError = null, generalError = null) }
    }

    fun requestResetOtp() {
        val current = _uiState.value
        if (current.isLoading) return
        val idRes = AuthValidator.validateEmailOrPhone(current.identifier)
        if (!idRes.isValid) {
            _uiState.update { it.copy(identifierError = idRes.errorMessage) }
            return
        }

        _uiState.update { it.copy(isLoading = true, generalError = null) }
        viewModelScope.launch {
            passwordResetUseCase.requestOtp(current.identifier).fold(
                onSuccess = { req ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            requestId = req.requestId,
                            maskedDestination = req.maskedDestination,
                            isDemoMode = req.isDemoMode,
                            stage = PasswordResetStage.VERIFY_OTP
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = err.message ?: "Unable to request verification code."
                        )
                    }
                }
            )
        }
    }

    fun verifyOtp() {
        val current = _uiState.value
        if (current.isLoading) return
        val otpRes = AuthValidator.validateOtp(current.otpCode)
        if (!otpRes.isValid) {
            _uiState.update { it.copy(otpError = otpRes.errorMessage) }
            return
        }
        val requestId = current.requestId ?: return

        _uiState.update { it.copy(isLoading = true, generalError = null) }
        viewModelScope.launch {
            passwordResetUseCase.verifyOtp(requestId, current.otpCode).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            stage = PasswordResetStage.SET_NEW_PASSWORD
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            otpError = err.message ?: "Verification code invalid."
                        )
                    }
                }
            )
        }
    }

    fun submitNewPassword() {
        val current = _uiState.value
        if (current.isLoading) return
        val passRes = AuthValidator.validatePassword(current.newPassword)
        val confirmRes = AuthValidator.validateConfirmPassword(current.newPassword, current.confirmPassword)

        if (!passRes.isValid || !confirmRes.isValid) {
            _uiState.update {
                it.copy(
                    newPasswordError = passRes.errorMessage,
                    confirmPasswordError = confirmRes.errorMessage
                )
            }
            return
        }
        val requestId = current.requestId ?: return

        _uiState.update { it.copy(isLoading = true, generalError = null) }
        viewModelScope.launch {
            val chars = current.newPassword.toCharArray()
            passwordResetUseCase.resetPassword(requestId, chars).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            newPassword = "",
                            confirmPassword = "",
                            stage = PasswordResetStage.SUCCESS
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = err.message ?: "Could not update password."
                        )
                    }
                }
            )
        }
    }
}

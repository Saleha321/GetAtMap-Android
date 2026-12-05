package com.example.presentation.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.CustomerRegistrationInput
import com.example.domain.model.User
import com.example.domain.usecase.RegisterCustomerUseCase
import com.example.domain.validation.AuthValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomerSignupUiState(
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val city: String = "",
    val acceptedTerms: Boolean = false,
    val fullNameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val cityError: String? = null,
    val termsError: String? = null,
    val submissionError: String? = null,
    val isSubmitting: Boolean = false,
    val registeredUser: User? = null
)

class CustomerSignupViewModel(
    private val registerCustomerUseCase: RegisterCustomerUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerSignupUiState())
    val uiState: StateFlow<CustomerSignupUiState> = _uiState.asStateFlow()

    fun onFullNameChange(value: String) {
        _uiState.update { it.copy(fullName = value, fullNameError = null, submissionError = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, submissionError = null) }
    }

    fun onPhoneChange(value: String) {
        _uiState.update { it.copy(phoneNumber = value, phoneError = null, submissionError = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, submissionError = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, confirmPasswordError = null, submissionError = null) }
    }

    fun onCityChange(value: String) {
        _uiState.update { it.copy(city = value, cityError = null, submissionError = null) }
    }

    fun onTermsCheckedChange(checked: Boolean) {
        _uiState.update { it.copy(acceptedTerms = checked, termsError = null, submissionError = null) }
    }

    fun submit() {
        val current = _uiState.value
        if (current.isSubmitting) return // Prevent duplicate submissions

        val nameRes = AuthValidator.validateFullName(current.fullName)
        val emailRes = AuthValidator.validateEmail(current.email)
        val phoneRes = AuthValidator.validatePhone(current.phoneNumber)
        val passRes = AuthValidator.validatePassword(current.password)
        val confirmRes = AuthValidator.validateConfirmPassword(current.password, current.confirmPassword)
        val cityRes = AuthValidator.validateCity(current.city)
        val termsValid = current.acceptedTerms

        val allValid = nameRes.isValid && emailRes.isValid && phoneRes.isValid &&
            passRes.isValid && confirmRes.isValid && cityRes.isValid && termsValid

        if (!allValid) {
            _uiState.update {
                it.copy(
                    fullNameError = nameRes.errorMessage,
                    emailError = emailRes.errorMessage,
                    phoneError = phoneRes.errorMessage,
                    passwordError = passRes.errorMessage,
                    confirmPasswordError = confirmRes.errorMessage,
                    cityError = cityRes.errorMessage,
                    termsError = if (!termsValid) "You must accept the Terms & Conditions to register." else null
                )
            }
            return
        }

        _uiState.update { it.copy(isSubmitting = true, submissionError = null) }

        viewModelScope.launch {
            val pwChars = current.password.toCharArray()
            val result = registerCustomerUseCase(
                CustomerRegistrationInput(
                    fullName = current.fullName,
                    email = current.email,
                    phoneNumber = current.phoneNumber,
                    passwordChars = pwChars,
                    city = current.city,
                    acceptedTerms = current.acceptedTerms
                )
            )

            result.fold(
                onSuccess = { user ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            password = "",
                            confirmPassword = "",
                            registeredUser = user
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submissionError = error.message ?: "Unable to complete registration."
                        )
                    }
                }
            )
        }
    }
}

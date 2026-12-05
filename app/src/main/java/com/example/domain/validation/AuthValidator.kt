package com.example.domain.validation

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

object AuthValidator {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val PHONE_DIGITS_REGEX = Regex("^\\+?[0-9\\s\\-()]{7,18}$")

    fun validateFullName(name: String): ValidationResult {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "Full name is required.")
            trimmed.length < 2 -> ValidationResult(false, "Full name must be at least 2 characters.")
            trimmed.length > 80 -> ValidationResult(false, "Full name must be 80 characters or fewer.")
            else -> ValidationResult(true)
        }
    }

    fun validateEmail(email: String): ValidationResult {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "Email address is required.")
            !EMAIL_REGEX.matches(trimmed) -> ValidationResult(false, "Enter a valid email address (e.g. name@domain.com).")
            else -> ValidationResult(true)
        }
    }

    fun validatePhone(phone: String): ValidationResult {
        val trimmed = phone.trim()
        val digitsCount = trimmed.count { it.isDigit() }
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "Phone number is required.")
            !PHONE_DIGITS_REGEX.matches(trimmed) || digitsCount < 7 || digitsCount > 15 ->
                ValidationResult(false, "Enter a valid phone number (7 to 15 digits).")
            else -> ValidationResult(true)
        }
    }

    fun validateEmailOrPhone(input: String): ValidationResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(false, "Email or phone number is required.")
        }
        return if (trimmed.contains("@")) {
            validateEmail(trimmed)
        } else {
            validatePhone(trimmed)
        }
    }

    fun validatePassword(password: String): ValidationResult {
        return when {
            password.isEmpty() -> ValidationResult(false, "Password is required.")
            password.length < 8 -> ValidationResult(false, "Password must be at least 8 characters.")
            !password.any { it.isUpperCase() } -> ValidationResult(false, "Include at least one uppercase letter.")
            !password.any { it.isLowerCase() } -> ValidationResult(false, "Include at least one lowercase letter.")
            !password.any { it.isDigit() } -> ValidationResult(false, "Include at least one number.")
            else -> ValidationResult(true)
        }
    }

    fun validateLoginPassword(password: String): ValidationResult {
        return if (password.isEmpty()) {
            ValidationResult(false, "Password is required.")
        } else {
            ValidationResult(true)
        }
    }

    fun validateConfirmPassword(password: String, confirmPassword: String): ValidationResult {
        return when {
            confirmPassword.isEmpty() -> ValidationResult(false, "Please confirm your password.")
            password != confirmPassword -> ValidationResult(false, "Passwords do not match.")
            else -> ValidationResult(true)
        }
    }

    fun validateCity(city: String): ValidationResult {
        val trimmed = city.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "City / Location is required.")
            trimmed.length < 2 -> ValidationResult(false, "Enter a valid city or neighborhood.")
            else -> ValidationResult(true)
        }
    }

    fun validateRequiredText(value: String, fieldLabel: String, minLength: Int = 2): ValidationResult {
        val trimmed = value.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "$fieldLabel is required.")
            trimmed.length < minLength -> ValidationResult(false, "$fieldLabel must be at least $minLength characters.")
            else -> ValidationResult(true)
        }
    }

    fun validateOtp(otp: String): ValidationResult {
        val trimmed = otp.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult(false, "Verification code is required.")
            trimmed.length != 6 || !trimmed.all { it.isDigit() } ->
                ValidationResult(false, "Enter the 6-digit verification code.")
            else -> ValidationResult(true)
        }
    }

    fun normalizePhone(phone: String): String {
        val trimmed = phone.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        return if (hasPlus) "+$digits" else digits
    }
}

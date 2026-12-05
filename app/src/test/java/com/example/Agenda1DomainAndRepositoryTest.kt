package com.example

import com.example.data.remote.BackendConfiguration
import com.example.data.remote.BackendNotConfiguredException
import com.example.data.repository.mock.InMemoryDevDataStore
import com.example.data.repository.mock.MockAuthRepository
import com.example.data.repository.mock.MockBookingRepository
import com.example.data.repository.mock.MockProviderOnboardingRepository
import com.example.data.repository.production.ProductionAuthRepository
import com.example.domain.model.ApplicationStatus
import com.example.domain.model.BookingStatus
import com.example.domain.model.CustomerRegistrationInput
import com.example.domain.model.DocumentType
import com.example.domain.model.LoginOutcome
import com.example.domain.model.PaymentMethodType
import com.example.domain.model.PaymentStatus
import com.example.domain.model.ProviderRegistrationInput
import com.example.domain.model.UserRole
import com.example.domain.model.VerificationDocument
import com.example.domain.validation.AuthValidator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Agenda1DomainAndRepositoryTest {

    @Test
    fun validatorRejectsInvalidEmailPhoneAndWeakPassword() {
        assertFalse(AuthValidator.validateEmail("bad-email").isValid)
        assertTrue(AuthValidator.validateEmail("user@getatmap.com").isValid)

        assertFalse(AuthValidator.validatePhone("123").isValid)
        assertTrue(AuthValidator.validatePhone("+1 555 010 1234").isValid)

        assertFalse(AuthValidator.validatePassword("weak").isValid)
        assertFalse(AuthValidator.validatePassword("lowercase123").isValid)
        assertTrue(AuthValidator.validatePassword("StrongPass1").isValid)

        assertFalse(AuthValidator.validateConfirmPassword("StrongPass1", "Different1").isValid)
        assertTrue(AuthValidator.validateConfirmPassword("StrongPass1", "StrongPass1").isValid)
    }

    @Test
    fun customerSignupSucceedsAndPreventsDuplicates() = runTest {
        val store = InMemoryDevDataStore()
        val authRepo = MockAuthRepository(store)

        val first = authRepo.registerCustomer(
            CustomerRegistrationInput(
                fullName = "Zara Ali",
                email = "zara@example.com",
                phoneNumber = "+15551234567",
                passwordChars = "SecurePass1".toCharArray(),
                city = "Austin, TX",
                acceptedTerms = true
            )
        )
        assertTrue(first.isSuccess)
        assertEquals(UserRole.CUSTOMER, first.getOrThrow().role)

        val duplicate = authRepo.registerCustomer(
            CustomerRegistrationInput(
                fullName = "Zara Clone",
                email = "zara@example.com",
                phoneNumber = "+15559999999",
                passwordChars = "SecurePass1".toCharArray(),
                city = "Dallas, TX",
                acceptedTerms = true
            )
        )
        assertTrue(duplicate.isFailure)
    }

    @Test
    fun loginEnforcesProviderApprovalStates() = runTest {
        val store = InMemoryDevDataStore()
        val authRepo = MockAuthRepository(store)

        val customerLogin = authRepo.login("customer@getatmap.demo", "GetAtMap@123".toCharArray(), true)
        assertTrue(customerLogin.getOrThrow() is LoginOutcome.Authenticated)

        val approvedLogin = authRepo.login("approved.provider@getatmap.demo", "GetAtMap@123".toCharArray(), false)
        val approved = approvedLogin.getOrThrow() as LoginOutcome.Authenticated
        assertNotNull(approved.providerProfile)

        val pendingLogin = authRepo.login("pending.provider@getatmap.demo", "GetAtMap@123".toCharArray(), false)
        assertTrue(pendingLogin.getOrThrow() is LoginOutcome.ProviderPendingApproval)

        val rejectedLogin = authRepo.login("rejected.provider@getatmap.demo", "GetAtMap@123".toCharArray(), false)
        assertTrue(rejectedLogin.getOrThrow() is LoginOutcome.ProviderRejected)

        val wrongPw = authRepo.login("customer@getatmap.demo", "WrongPass99".toCharArray(), false)
        assertTrue(wrongPw.getOrThrow() is LoginOutcome.InvalidCredentials)
    }

    @Test
    fun providerOnboardingNeverAutoApprovesOrFakesPaymentSuccess() = runTest {
        val store = InMemoryDevDataStore()
        val onboardingRepo = MockProviderOnboardingRepository(store)
        val authRepo = MockAuthRepository(store)

        val packages = onboardingRepo.getSubscriptionPackages().getOrThrow()
        assertEquals(3, packages.size)

        val appResult = onboardingRepo.submitProviderApplication(
            ProviderRegistrationInput(
                fullName = "New Vendor",
                businessName = "Apex Plumbing",
                email = "apex@example.com",
                phoneNumber = "+15552223333",
                passwordChars = "VendorPass1".toCharArray(),
                businessAddress = "100 Main St, Austin, TX",
                serviceCategory = "Home Repair & Maintenance",
                businessDescription = "Full residential plumbing repairs and inspections.",
                selectedPackage = packages.first(),
                documents = listOf(
                    VerificationDocument(
                        id = "d1",
                        type = DocumentType.GOVERNMENT_ID,
                        fileName = "id.pdf",
                        mimeType = "application/pdf",
                        uriString = "content://test/id.pdf",
                        uploadedAtIso = "2026-12-05T00:00:00Z"
                    )
                )
            )
        )
        val app = appResult.getOrThrow()
        assertEquals(ApplicationStatus.PENDING_PAYMENT_VERIFICATION, app.status)

        val payment = onboardingRepo.initiateSubscriptionPayment(
            applicationId = app.id,
            packageId = packages.first().id,
            method = PaymentMethodType.DEMO_SANDBOX
        ).getOrThrow()
        assertEquals(PaymentStatus.PENDING_BACKEND_VERIFICATION, payment.status)
        assertTrue(payment.isDemoMode)

        val loginAttempt = authRepo.login("apex@example.com", "VendorPass1".toCharArray(), false).getOrThrow()
        assertTrue(loginAttempt is LoginOutcome.ProviderPendingApproval)
    }

    @Test
    fun forgotPasswordFlowUpdatesCredentials() = runTest {
        val store = InMemoryDevDataStore()
        val authRepo = MockAuthRepository(store)

        val req = authRepo.requestPasswordReset("customer@getatmap.demo").getOrThrow()
        val wrongOtp = authRepo.verifyResetOtp(req.requestId, "000000")
        assertTrue(wrongOtp.isFailure)

        val verified = authRepo.verifyResetOtp(req.requestId, "123456")
        assertTrue(verified.isSuccess)

        val completed = authRepo.completePasswordReset(req.requestId, "NewPass999".toCharArray())
        assertTrue(completed.isSuccess)

        val loginNew = authRepo.login("customer@getatmap.demo", "NewPass999".toCharArray(), false).getOrThrow()
        assertTrue(loginNew is LoginOutcome.Authenticated)
    }

    @Test
    fun bookingManagementEnforcesAuthorizedTransitionsAndOwnership() = runTest {
        val store = InMemoryDevDataStore()
        val bookingRepo = MockBookingRepository(store)

        val bookings = bookingRepo.observeProviderBookings("prov_demo_approved").first()
        assertTrue(bookings.any { it.status == BookingStatus.PENDING })

        val pendingId = bookings.first { it.status == BookingStatus.PENDING }.id
        val accepted = bookingRepo.updateBookingStatus(pendingId, "prov_demo_approved", BookingStatus.ACCEPTED).getOrThrow()
        assertEquals(BookingStatus.ACCEPTED, accepted.status)

        val completed = bookingRepo.updateBookingStatus(pendingId, "prov_demo_approved", BookingStatus.COMPLETED).getOrThrow()
        assertEquals(BookingStatus.COMPLETED, completed.status)

        // Cannot reject an already completed booking
        val illegalTransition = bookingRepo.updateBookingStatus(pendingId, "prov_demo_approved", BookingStatus.REJECTED)
        assertTrue(illegalTransition.isFailure)

        // Cannot modify another provider's booking
        val wrongOwner = bookingRepo.updateBookingStatus("BK-9042", "other_provider", BookingStatus.ACCEPTED)
        assertTrue(wrongOwner.isFailure)
    }

    @Test
    fun productionRepositoryFailsExplicitlyWhenUnconfigured() = runTest {
        val prodAuth = ProductionAuthRepository(null, BackendConfiguration())
        val result = prodAuth.login("customer@getatmap.demo", "GetAtMap@123".toCharArray(), false)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is BackendNotConfiguredException)
    }
}

package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.LocationStateManager
import com.example.data.NetworkMonitor
import com.example.di.AppContainer
import com.example.presentation.navigation.GetAtMapNavHost
import com.example.ui.theme.MyApplicationTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Agenda1NavigationRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun launchAppNavHost() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(
            locationStateManager = LocationStateManager(context),
            networkMonitor = NetworkMonitor(context),
            simulatedDelayMs = 0L
        )
        composeRule.setContent {
            MyApplicationTheme {
                GetAtMapNavHost(
                    appContainer = container,
                    initialDeepLinkUrl = null,
                    onRequestLocationPermission = {},
                    onFileChooserRequested = { false }
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun welcomeNavigatesToCustomerSignupValidatesAndCreatesAccount() {
        launchAppNavHost()

        composeRule.onNodeWithTag("welcome_customer_signup_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Submit empty form to trigger validation errors
        composeRule.onNodeWithTag("customer_signup_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Full name is required.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Email address is required.").performScrollTo().assertIsDisplayed()

        // Fill valid customer registration details
        composeRule.onNodeWithTag("customer_fullname_input").performScrollTo().performTextInput("Sara Ahmed")
        composeRule.onNodeWithTag("customer_email_input").performScrollTo().performTextInput("sara@getatmap.test")
        composeRule.onNodeWithTag("customer_phone_input").performScrollTo().performTextInput("+15551112233")
        composeRule.onNodeWithTag("customer_city_input").performScrollTo().performTextInput("Austin, TX")
        composeRule.onNodeWithTag("customer_password_input").performScrollTo().performTextInput("StrongPass1")
        composeRule.onNodeWithTag("customer_confirm_password_input").performScrollTo().performTextInput("StrongPass1")
        composeRule.onNodeWithTag("customer_terms_checkbox").performScrollTo().performClick()
        composeRule.onNodeWithTag("customer_signup_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("customer_signup_continue_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("customer_explore_map_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun providerPackageSelectionDisplaysPlansAndNavigatesToRegistration() {
        launchAppNavHost()

        composeRule.onNodeWithTag("welcome_provider_signup_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Starter Local").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Growth Pro").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("package_select_pkg_starter").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("package_continue_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("provider_fullname_input").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun loginPendingAndRejectedProvidersShowVerificationGateAndStatus() {
        launchAppNavHost()

        composeRule.onNodeWithTag("welcome_login_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("login_identifier_input").performTextInput("pending.provider@getatmap.demo")
        composeRule.onNodeWithTag("login_password_input").performTextInput("GetAtMap@123")
        composeRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("login_blocked_status_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("login_view_status_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("verification_status_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Metro Mobile Detailing").assertIsDisplayed()

        // Navigate back to login and verify rejected provider state
        composeRule.onNodeWithTag("verification_go_to_login_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("login_identifier_input").performTextInput("rejected.provider@getatmap.demo")
        composeRule.onNodeWithTag("login_password_input").performTextInput("GetAtMap@123")
        composeRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Application Rejected").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun loginApprovedProviderOpensDashboardAndManagesBookings() {
        launchAppNavHost()

        composeRule.onNodeWithTag("welcome_login_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("login_identifier_input").performTextInput("approved.provider@getatmap.demo")
        composeRule.onNodeWithTag("login_password_input").performTextInput("GetAtMap@123")
        composeRule.onNodeWithTag("login_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("provider_dashboard_bookings_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("booking_filter_PENDING").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("booking_card_BK-9041").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("details_accept_booking_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("details_complete_booking_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun loginNavigatesThroughCompleteForgotPasswordFlow() {
        launchAppNavHost()

        composeRule.onNodeWithTag("welcome_login_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("login_forgot_password_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("forgot_identifier_input").performTextInput("customer@getatmap.demo")
        composeRule.onNodeWithTag("forgot_request_otp_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("forgot_otp_input").performScrollTo().performTextInput("123456")
        composeRule.onNodeWithTag("forgot_verify_otp_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("forgot_new_password_input").performScrollTo().performTextInput("UpdatedPass1")
        composeRule.onNodeWithTag("forgot_confirm_password_input").performScrollTo().performTextInput("UpdatedPass1")
        composeRule.onNodeWithTag("forgot_reset_submit_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("forgot_back_to_login_button").performScrollTo().assertIsDisplayed()
    }
}

package com.example.presentation.navigation

import android.net.Uri
import android.webkit.ValueCallback
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.di.AppContainer
import com.example.domain.model.AppEnvironmentMode
import com.example.domain.model.ProviderProfile
import com.example.domain.model.UserRole
import com.example.presentation.screens.auth.CustomerSignupScreen
import com.example.presentation.screens.auth.CustomerSignupViewModel
import com.example.presentation.screens.auth.ForgotPasswordScreen
import com.example.presentation.screens.auth.ForgotPasswordViewModel
import com.example.presentation.screens.auth.LoginScreen
import com.example.presentation.screens.auth.LoginViewModel
import com.example.presentation.screens.booking.BookingDetailsScreen
import com.example.presentation.screens.booking.BookingManagementViewModel
import com.example.presentation.screens.booking.ProviderBookingsScreen
import com.example.presentation.screens.customer.CustomerAccountScreen
import com.example.presentation.screens.provider.AdminVerificationStatusScreen
import com.example.presentation.screens.provider.ProviderDashboardScreen
import com.example.presentation.screens.provider.ProviderOnboardingViewModel
import com.example.presentation.screens.provider.ProviderPackageSelectionScreen
import com.example.presentation.screens.provider.ProviderPaymentScreen
import com.example.presentation.screens.provider.ProviderRegistrationScreen
import com.example.presentation.screens.welcome.WelcomeScreen
import com.example.ui.MainScreen
import kotlinx.coroutines.launch

object AppRoutes {
    const val WELCOME = "welcome"
    const val CUSTOMER_SIGNUP = "customer_signup"
    const val CUSTOMER_ACCOUNT = "customer_account"
    const val PROVIDER_PACKAGES = "provider_packages"
    const val PROVIDER_REGISTRATION = "provider_registration"
    const val PROVIDER_PAYMENT = "provider_payment"
    const val ADMIN_VERIFICATION = "admin_verification?applicationId={applicationId}"
    const val LOGIN = "login"
    const val FORGOT_PASSWORD = "forgot_password"
    const val PROVIDER_DASHBOARD = "provider_dashboard"
    const val PROVIDER_BOOKINGS = "provider_bookings"
    const val BOOKING_DETAILS = "booking_details/{bookingId}"
    const val EXPLORE_MAP = "explore_map"

    fun adminVerification(applicationId: String? = null): String {
        return if (applicationId.isNullOrBlank()) {
            "admin_verification"
        } else {
            "admin_verification?applicationId=${Uri.encode(applicationId)}"
        }
    }

    fun bookingDetails(bookingId: String): String {
        return "booking_details/${Uri.encode(bookingId)}"
    }
}

@Composable
fun GetAtMapNavHost(
    appContainer: AppContainer,
    initialDeepLinkUrl: String?,
    onRequestLocationPermission: () -> Unit,
    onFileChooserRequested: (ValueCallback<Array<Uri>>?) -> Boolean,
    navController: NavHostController = rememberNavController()
) {
    val coroutineScope = rememberCoroutineScope()
    val isGpsEnabled by appContainer.locationStateManager.isGpsEnabled.collectAsState()
    val hasLocationPermission by appContainer.locationStateManager.hasPermission.collectAsState()
    val currentLocation by appContainer.locationStateManager.currentLocation.collectAsState()
    val isOnline by appContainer.networkMonitor.isOnline.collectAsState()
    val currentUser by appContainer.authRepository.currentUser.collectAsState()

    val isDevelopmentMode = appContainer.environmentMode == AppEnvironmentMode.DEVELOPMENT_MOCK

    // Shared ViewModels scoped cleanly to the NavHost session
    val onboardingViewModel = remember {
        ProviderOnboardingViewModel(
            getPackagesUseCase = appContainer.getSubscriptionPackagesUseCase,
            submitOnboardingUseCase = appContainer.submitProviderOnboardingUseCase,
            repository = appContainer.providerOnboardingRepository
        )
    }
    val bookingViewModel = remember {
        BookingManagementViewModel(appContainer.manageBookingUseCase)
    }

    var activeProviderProfile by remember { mutableStateOf<ProviderProfile?>(null) }

    // If a deep link arrives targeting getatmap.com, navigate to ExploreMap
    LaunchedEffect(initialDeepLinkUrl) {
        if (!initialDeepLinkUrl.isNullOrBlank()) {
            navController.navigate(AppRoutes.EXPLORE_MAP) {
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppRoutes.WELCOME
    ) {
        composable(AppRoutes.WELCOME) {
            WelcomeScreen(
                isGpsEnabled = isGpsEnabled,
                hasLocationPermission = hasLocationPermission,
                isOnline = isOnline,
                isDevelopmentMode = isDevelopmentMode,
                onLoginClick = { navController.navigate(AppRoutes.LOGIN) },
                onCustomerSignupClick = { navController.navigate(AppRoutes.CUSTOMER_SIGNUP) },
                onProviderRegistrationClick = {
                    onboardingViewModel.resetOnboardingDraft()
                    navController.navigate(AppRoutes.PROVIDER_PACKAGES)
                },
                onCheckApplicationStatusClick = {
                    navController.navigate(AppRoutes.adminVerification())
                },
                onExploreMapClick = { navController.navigate(AppRoutes.EXPLORE_MAP) }
            )
        }

        composable(AppRoutes.CUSTOMER_SIGNUP) {
            val signupViewModel = remember {
                CustomerSignupViewModel(appContainer.registerCustomerUseCase)
            }
            CustomerSignupScreen(
                viewModel = signupViewModel,
                currentLocation = currentLocation,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToLogin = {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.WELCOME)
                    }
                },
                onRegistrationSuccess = {
                    navController.navigate(AppRoutes.CUSTOMER_ACCOUNT) {
                        popUpTo(AppRoutes.WELCOME) { inclusive = true }
                    }
                }
            )
        }

        composable(AppRoutes.CUSTOMER_ACCOUNT) {
            CustomerAccountScreen(
                user = currentUser,
                isGpsEnabled = isGpsEnabled,
                hasLocationPermission = hasLocationPermission,
                isOnline = isOnline,
                onExploreMapClick = { navController.navigate(AppRoutes.EXPLORE_MAP) },
                onLogout = {
                    coroutineScope.launch {
                        appContainer.authRepository.logout()
                        activeProviderProfile = null
                        navController.navigate(AppRoutes.WELCOME) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(AppRoutes.PROVIDER_PACKAGES) {
            ProviderPackageSelectionScreen(
                viewModel = onboardingViewModel,
                onNavigateBack = { navController.popBackStack() },
                onContinueWithPackage = { navController.navigate(AppRoutes.PROVIDER_REGISTRATION) }
            )
        }

        composable(AppRoutes.PROVIDER_REGISTRATION) {
            ProviderRegistrationScreen(
                viewModel = onboardingViewModel,
                onNavigateBack = { navController.popBackStack() },
                onChangePackage = { navController.popBackStack() },
                onProceedToPayment = { navController.navigate(AppRoutes.PROVIDER_PAYMENT) }
            )
        }

        composable(AppRoutes.PROVIDER_PAYMENT) {
            ProviderPaymentScreen(
                viewModel = onboardingViewModel,
                isDevelopmentMode = isDevelopmentMode,
                onNavigateBack = { navController.popBackStack() },
                onApplicationSubmitted = { applicationId ->
                    navController.navigate(AppRoutes.adminVerification(applicationId)) {
                        popUpTo(AppRoutes.WELCOME)
                    }
                }
            )
        }

        composable(
            route = AppRoutes.ADMIN_VERIFICATION,
            arguments = listOf(
                navArgument("applicationId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val appId = backStackEntry.arguments?.getString("applicationId")
            AdminVerificationStatusScreen(
                applicationId = appId,
                viewModel = onboardingViewModel,
                onNavigateBack = { navController.popBackStack() },
                onGoToLogin = {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.WELCOME)
                    }
                }
            )
        }

        composable(AppRoutes.LOGIN) {
            val loginViewModel = remember {
                LoginViewModel(
                    loginUseCase = appContainer.loginUseCase,
                    authRepository = appContainer.authRepository
                )
            }
            LoginScreen(
                viewModel = loginViewModel,
                isDevelopmentMode = isDevelopmentMode,
                onNavigateBack = { navController.popBackStack() },
                onForgotPasswordClick = { navController.navigate(AppRoutes.FORGOT_PASSWORD) },
                onCustomerSignupClick = { navController.navigate(AppRoutes.CUSTOMER_SIGNUP) },
                onProviderSignupClick = {
                    onboardingViewModel.resetOnboardingDraft()
                    navController.navigate(AppRoutes.PROVIDER_PACKAGES)
                },
                onViewProviderApplicationStatus = { appId ->
                    navController.navigate(AppRoutes.adminVerification(appId))
                },
                onLoginSuccess = { user, profile ->
                    activeProviderProfile = profile
                    when (user.role) {
                        UserRole.PROVIDER -> {
                            val provId = profile?.id ?: ""
                            if (provId.isNotBlank()) {
                                bookingViewModel.loadBookingsForProvider(provId)
                            }
                            navController.navigate(AppRoutes.PROVIDER_DASHBOARD) {
                                popUpTo(AppRoutes.WELCOME) { inclusive = true }
                            }
                        }
                        UserRole.CUSTOMER, UserRole.ADMIN -> {
                            navController.navigate(AppRoutes.CUSTOMER_ACCOUNT) {
                                popUpTo(AppRoutes.WELCOME) { inclusive = true }
                            }
                        }
                    }
                }
            )
        }

        composable(AppRoutes.FORGOT_PASSWORD) {
            val forgotViewModel = remember {
                ForgotPasswordViewModel(appContainer.passwordResetUseCase)
            }
            ForgotPasswordScreen(
                viewModel = forgotViewModel,
                onNavigateBack = { navController.popBackStack() },
                onBackToLogin = {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(AppRoutes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(AppRoutes.PROVIDER_DASHBOARD) {
            val bookingsState by bookingViewModel.uiState.collectAsState()
            ProviderDashboardScreen(
                user = currentUser,
                providerProfile = activeProviderProfile,
                bookings = bookingsState.allBookings,
                isGpsEnabled = isGpsEnabled,
                hasLocationPermission = hasLocationPermission,
                isOnline = isOnline,
                onOpenBookings = { navController.navigate(AppRoutes.PROVIDER_BOOKINGS) },
                onOpenVerificationStatus = {
                    val identifier = currentUser?.email
                    if (!identifier.isNullOrBlank()) {
                        onboardingViewModel.onLookupQueryChange(identifier)
                        onboardingViewModel.lookupApplicationByQuery()
                    }
                    navController.navigate(AppRoutes.adminVerification())
                },
                onExploreMapClick = { navController.navigate(AppRoutes.EXPLORE_MAP) },
                onLogout = {
                    coroutineScope.launch {
                        appContainer.authRepository.logout()
                        activeProviderProfile = null
                        navController.navigate(AppRoutes.WELCOME) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(AppRoutes.PROVIDER_BOOKINGS) {
            ProviderBookingsScreen(
                viewModel = bookingViewModel,
                onNavigateBack = { navController.popBackStack() },
                onOpenBookingDetails = { bookingId ->
                    navController.navigate(AppRoutes.bookingDetails(bookingId))
                }
            )
        }

        composable(
            route = AppRoutes.BOOKING_DETAILS,
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
        ) { backStackEntry ->
            val bookingId = backStackEntry.arguments?.getString("bookingId").orEmpty()
            BookingDetailsScreen(
                bookingId = bookingId,
                viewModel = bookingViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // Preserved WebView + GPS Enforcement Experience for map exploration & deep links
        composable(AppRoutes.EXPLORE_MAP) {
            MainScreen(
                locationStateManager = appContainer.locationStateManager,
                networkMonitor = appContainer.networkMonitor,
                initialDeepLinkUrl = initialDeepLinkUrl,
                onRequestLocationPermission = onRequestLocationPermission,
                onFileChooserRequested = onFileChooserRequested,
                onNavigateBack = if (navController.previousBackStackEntry != null) {
                    { navController.popBackStack() }
                } else {
                    null
                }
            )
        }
    }
}

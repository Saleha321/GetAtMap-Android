# GetAtMap Android Application

Native **Kotlin + Jetpack Compose (Material 3)** Android application for the **GetAtMap** hyper-local services & marketplace platform, implementing **Agenda 1: Authentication & Provider Onboarding** alongside preserved GPS, network monitoring, deep-linking, and live map WebView capabilities.

## Architecture

- **Presentation Layer** (`com.example.presentation.*`): Jetpack Compose screens, ViewModels, StateFlow UI state, and centralized `GetAtMapNavHost` navigation.
- **Domain Layer** (`com.example.domain.*`): Immutable domain models, `AuthValidator`, repository interfaces, and business-rule use cases (`RegisterCustomerUseCase`, `LoginUseCase`, `PasswordResetUseCase`, `GetSubscriptionPackagesUseCase`, `SubmitProviderOnboardingUseCase`, `ManageBookingUseCase`).
- **Data Layer** (`com.example.data.*`):
  - `LocationStateManager` & `NetworkMonitor` (preserved native GPS and connectivity monitoring).
  - `ApiContract.kt` (`GetAtMapApiService` and `PaymentGatewayClient` contracts).
  - `data/repository/mock/`: Development-only in-memory repositories with salted SHA-256 credential hashing and pre-seeded accounts.
  - `data/repository/production/`: Production repository stubs cleanly separated from mock data, throwing `BackendNotConfiguredException` until wired to live endpoints.

## Required Backend API Endpoints (`ApiContract.kt`)

1. `POST /api/v1/auth/register/customer`
2. `POST /api/v1/auth/login`
3. `POST /api/v1/auth/logout`
4. `POST /api/v1/auth/password-reset/request`
5. `POST /api/v1/auth/password-reset/verify`
6. `POST /api/v1/auth/password-reset/confirm`
7. `GET /api/v1/subscriptions/packages`
8. `POST /api/v1/providers/applications`
9. `POST /api/v1/providers/documents/presign`
10. `GET /api/v1/providers/applications/{id}`
11. `POST /api/v1/payments/subscription-intent`
12. `GET /api/v1/payments/{id}/status`
13. `GET /api/v1/providers/{id}/bookings`
14. `GET /api/v1/bookings/{id}`
15. `PATCH /api/v1/bookings/{id}/status`

## Development Demo Accounts (`DEVELOPMENT_MOCK` mode)

All seeded demo accounts use password `GetAtMap@123` (and OTP `123456` for password reset):
- **Customer (Active):** `customer@getatmap.demo`
- **Provider (Approved):** `approved.provider@getatmap.demo`
- **Provider (Pending Approval):** `pending.provider@getatmap.demo`
- **Provider (Rejected):** `rejected.provider@getatmap.demo`

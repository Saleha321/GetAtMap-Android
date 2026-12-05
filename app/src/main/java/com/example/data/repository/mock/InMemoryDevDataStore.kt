package com.example.data.repository.mock

import com.example.data.security.PasswordHasher
import com.example.domain.model.AccountStatus
import com.example.domain.model.ApplicationStatus
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.model.DocumentType
import com.example.domain.model.DocumentVerificationState
import com.example.domain.model.PaymentMethodType
import com.example.domain.model.PaymentRecord
import com.example.domain.model.PaymentStatus
import com.example.domain.model.ProviderApplication
import com.example.domain.model.ProviderProfile
import com.example.domain.model.ProviderSubscription
import com.example.domain.model.SubscriptionPackage
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.User
import com.example.domain.model.UserRole
import com.example.domain.model.VerificationDocument
import com.example.domain.validation.AuthValidator
import kotlinx.coroutines.flow.MutableStateFlow

internal data class DevCredentialRecord(
    val user: User,
    val saltHex: String,
    val passwordHashHex: String
)

internal data class DevPasswordResetEntry(
    val requestId: String,
    val userId: String,
    val identifier: String,
    val maskedDestination: String,
    val otpCode: String,
    var otpVerified: Boolean = false
)

/**
 * Clearly isolated in-memory development store with pre-seeded sample accounts
 * for verifying Customer, Approved Provider, Pending Provider, and Rejected Provider flows.
 *
 * NOT for production use. Passwords are stored exclusively as salted SHA-256 hashes.
 */
class InMemoryDevDataStore {

    val packages: List<SubscriptionPackage> = listOf(
        SubscriptionPackage(
            id = "pkg_starter",
            name = "Starter Local",
            tagline = "Essential visibility for independent service professionals",
            priceDisplay = "$19 / month",
            priceAmount = 19.0,
            currency = "USD",
            durationDays = 30,
            durationLabel = "30 Days",
            features = listOf(
                "Verified Provider Badge on Map",
                "Up to 15 Active Service Listings",
                "Direct Booking Requests & Status Tracking",
                "10 km Hyper-Local Discovery Radius"
            ),
            benefits = listOf(
                "Appear in local map searches immediately after approval",
                "Customer phone & chat inquiry routing",
                "Monthly booking analytics summary"
            ),
            isRecommended = false
        ),
        SubscriptionPackage(
            id = "pkg_growth_pro",
            name = "Growth Pro",
            tagline = "Best value for growing local businesses & teams",
            priceDisplay = "$49 / 3 months",
            priceAmount = 49.0,
            currency = "USD",
            durationDays = 90,
            durationLabel = "90 Days (Save 15%)",
            features = listOf(
                "Priority Placement in Map Radar",
                "Unlimited Service & Product Listings",
                "Full Booking Management Console",
                "35 km Extended Discovery Radius",
                "Featured Category Pin Highlight"
            ),
            benefits = listOf(
                "2.5x higher customer discovery visibility",
                "Fast-track admin verification queue",
                "Dedicated business profile & gallery"
            ),
            isRecommended = true
        ),
        SubscriptionPackage(
            id = "pkg_enterprise",
            name = "Enterprise Fleet",
            tagline = "City-wide reach for multi-branch agencies & dealers",
            priceDisplay = "$149 / year",
            priceAmount = 149.0,
            currency = "USD",
            durationDays = 365,
            durationLabel = "365 Days (Save 35%)",
            features = listOf(
                "Top-Tier Sponsored Map Pin",
                "Multi-Location Branch Support",
                "Unlimited Listings & Team Dispatch",
                "City-Wide 100 km Discovery Radius",
                "Priority Account Support"
            ),
            benefits = listOf(
                "Maximum exposure across all GetAtMap categories",
                "Annual billing protection with locked pricing",
                "Verified Enterprise trust seal"
            ),
            isRecommended = false
        )
    )

    internal val usersById = mutableMapOf<String, DevCredentialRecord>()
    internal val applicationsFlow = MutableStateFlow<Map<String, ProviderApplication>>(emptyMap())
    internal val providerProfilesByUserId = mutableMapOf<String, ProviderProfile>()
    internal val bookingsFlow = MutableStateFlow<List<Booking>>(emptyList())
    internal val resetRequests = mutableMapOf<String, DevPasswordResetEntry>()
    internal var rememberedIdentifier: String? = null

    val currentUserFlow = MutableStateFlow<User?>(null)

    init {
        seedDemoAccounts()
        seedDemoBookings()
    }

    private fun registerSeedUser(
        id: String,
        fullName: String,
        email: String,
        phone: String,
        city: String,
        role: UserRole,
        status: AccountStatus,
        createdAt: String
    ) {
        val salt = PasswordHasher.generateSaltHex()
        val demoSecret = "GetAtMap@123".toCharArray()
        val hash = PasswordHasher.hashPassword(demoSecret, salt)
        demoSecret.fill('\u0000')
        usersById[id] = DevCredentialRecord(
            user = User(
                id = id,
                fullName = fullName,
                email = email,
                phoneNumber = phone,
                city = city,
                role = role,
                accountStatus = status,
                createdAtIso = createdAt
            ),
            saltHex = salt,
            passwordHashHex = hash
        )
    }

    private fun seedDemoAccounts() {
        // 1. Demo Customer (Active)
        registerSeedUser(
            id = "usr_customer_demo",
            fullName = "Ayesha Khan",
            email = "customer@getatmap.demo",
            phone = "+15550101001",
            city = "Austin, TX",
            role = UserRole.CUSTOMER,
            status = AccountStatus.ACTIVE,
            createdAt = "2026-10-01T10:00:00Z"
        )

        // 2. Demo Approved Provider (Active + Verified Subscription)
        registerSeedUser(
            id = "usr_provider_approved",
            fullName = "Marcus Vance",
            email = "approved.provider@getatmap.demo",
            phone = "+15550102001",
            city = "Austin, TX",
            role = UserRole.PROVIDER,
            status = AccountStatus.ACTIVE,
            createdAt = "2026-09-15T08:30:00Z"
        )
        val growthPkg = packages[1]
        val approvedSub = ProviderSubscription(
            id = "sub_demo_approved",
            providerId = "prov_demo_approved",
            packageId = growthPkg.id,
            packageName = growthPkg.name,
            status = SubscriptionStatus.ACTIVE,
            startedAtIso = "2026-09-16T09:00:00Z",
            expiresAtIso = "2026-12-15T09:00:00Z"
        )
        providerProfilesByUserId["usr_provider_approved"] = ProviderProfile(
            id = "prov_demo_approved",
            userId = "usr_provider_approved",
            businessName = "Vance Rapid Home & Auto Care",
            businessAddress = "412 Congress Ave, Austin, TX",
            serviceCategory = "Home Repair & Maintenance",
            businessDescription = "Licensed electrical, HVAC, and emergency plumbing diagnostics within 35 km.",
            city = "Austin, TX",
            activeSubscription = approvedSub,
            isVerified = true
        )

        val approvedApp = ProviderApplication(
            id = "APP-2026-1001",
            fullName = "Marcus Vance",
            businessName = "Vance Rapid Home & Auto Care",
            email = "approved.provider@getatmap.demo",
            phoneNumber = "+15550102001",
            businessAddress = "412 Congress Ave, Austin, TX",
            serviceCategory = "Home Repair & Maintenance",
            businessDescription = "Licensed electrical, HVAC, and emergency plumbing diagnostics within 35 km.",
            selectedPackage = growthPkg,
            documents = listOf(
                VerificationDocument(
                    id = "doc_1",
                    type = DocumentType.GOVERNMENT_ID,
                    fileName = "state_id_verified.pdf",
                    mimeType = "application/pdf",
                    uriString = "content://demo/state_id_verified.pdf",
                    uploadedAtIso = "2026-09-15T08:31:00Z",
                    verificationState = DocumentVerificationState.VERIFIED
                ),
                VerificationDocument(
                    id = "doc_2",
                    type = DocumentType.BUSINESS_LICENSE,
                    fileName = "trade_license_2026.pdf",
                    mimeType = "application/pdf",
                    uriString = "content://demo/trade_license_2026.pdf",
                    uploadedAtIso = "2026-09-15T08:32:00Z",
                    verificationState = DocumentVerificationState.VERIFIED
                )
            ),
            paymentRecord = PaymentRecord(
                id = "pay_demo_1001",
                applicationId = "APP-2026-1001",
                packageId = growthPkg.id,
                amount = growthPkg.priceAmount,
                currency = growthPkg.currency,
                method = PaymentMethodType.CARD_GATEWAY,
                transactionReference = "TXN-VERIFIED-1001",
                status = PaymentStatus.VERIFIED,
                isDemoMode = true,
                initiatedAtIso = "2026-09-15T08:35:00Z"
            ),
            status = ApplicationStatus.APPROVED,
            adminNotes = "Documents and subscription payment verified by GetAtMap Compliance Team.",
            submittedAtIso = "2026-09-15T08:35:00Z",
            updatedAtIso = "2026-09-16T09:00:00Z"
        )

        // 3. Demo Pending Approval Provider
        registerSeedUser(
            id = "usr_provider_pending",
            fullName = "Elena Rostova",
            email = "pending.provider@getatmap.demo",
            phone = "+15550103001",
            city = "Dallas, TX",
            role = UserRole.PROVIDER,
            status = AccountStatus.PENDING_VERIFICATION,
            createdAt = "2026-12-03T14:20:00Z"
        )
        val pendingApp = ProviderApplication(
            id = "APP-2026-1002",
            fullName = "Elena Rostova",
            businessName = "Metro Mobile Detailing",
            email = "pending.provider@getatmap.demo",
            phoneNumber = "+15550103001",
            businessAddress = "880 Elm Street, Dallas, TX",
            serviceCategory = "Automotive Services",
            businessDescription = "On-site interior/exterior detailing and ceramic coating.",
            selectedPackage = packages[0],
            documents = listOf(
                VerificationDocument(
                    id = "doc_3",
                    type = DocumentType.GOVERNMENT_ID,
                    fileName = "driver_license.jpg",
                    mimeType = "image/jpeg",
                    uriString = "content://demo/driver_license.jpg",
                    uploadedAtIso = "2026-12-03T14:22:00Z",
                    verificationState = DocumentVerificationState.SUBMITTED
                ),
                VerificationDocument(
                    id = "doc_4",
                    type = DocumentType.BUSINESS_LICENSE,
                    fileName = "business_permit.pdf",
                    mimeType = "application/pdf",
                    uriString = "content://demo/business_permit.pdf",
                    uploadedAtIso = "2026-12-03T14:23:00Z",
                    verificationState = DocumentVerificationState.SUBMITTED
                )
            ),
            paymentRecord = PaymentRecord(
                id = "pay_demo_1002",
                applicationId = "APP-2026-1002",
                packageId = packages[0].id,
                amount = packages[0].priceAmount,
                currency = packages[0].currency,
                method = PaymentMethodType.BANK_TRANSFER,
                transactionReference = "REF-BANK-88421",
                status = PaymentStatus.PENDING_BACKEND_VERIFICATION,
                isDemoMode = true,
                initiatedAtIso = "2026-12-03T14:25:00Z"
            ),
            status = ApplicationStatus.PENDING_ADMIN_REVIEW,
            adminNotes = "Payment receipt received; awaiting admin license verification (typically 24-48h).",
            submittedAtIso = "2026-12-03T14:25:00Z",
            updatedAtIso = "2026-12-04T09:15:00Z"
        )

        // 4. Demo Rejected Provider
        registerSeedUser(
            id = "usr_provider_rejected",
            fullName = "Tariq Mahmood",
            email = "rejected.provider@getatmap.demo",
            phone = "+15550104001",
            city = "Houston, TX",
            role = UserRole.PROVIDER,
            status = AccountStatus.REJECTED,
            createdAt = "2026-11-28T11:10:00Z"
        )
        val rejectedApp = ProviderApplication(
            id = "APP-2026-1003",
            fullName = "Tariq Mahmood",
            businessName = "QuickFix Electronics",
            email = "rejected.provider@getatmap.demo",
            phoneNumber = "+15550104001",
            businessAddress = "215 Westheimer Rd, Houston, TX",
            serviceCategory = "Electronics & IT Repair",
            businessDescription = "Smartphone screen and laptop board repair.",
            selectedPackage = packages[0],
            documents = listOf(
                VerificationDocument(
                    id = "doc_5",
                    type = DocumentType.GOVERNMENT_ID,
                    fileName = "blurry_id_scan.jpg",
                    mimeType = "image/jpeg",
                    uriString = "content://demo/blurry_id_scan.jpg",
                    uploadedAtIso = "2026-11-28T11:12:00Z",
                    verificationState = DocumentVerificationState.REJECTED
                )
            ),
            paymentRecord = PaymentRecord(
                id = "pay_demo_1003",
                applicationId = "APP-2026-1003",
                packageId = packages[0].id,
                amount = packages[0].priceAmount,
                currency = packages[0].currency,
                method = PaymentMethodType.DEMO_SANDBOX,
                transactionReference = "SANDBOX-99102",
                status = PaymentStatus.FAILED,
                isDemoMode = true,
                initiatedAtIso = "2026-11-28T11:14:00Z"
            ),
            status = ApplicationStatus.REJECTED,
            adminNotes = "Submitted business license document was missing and ID image was unreadable. Please submit a new application with clear documents.",
            submittedAtIso = "2026-11-28T11:14:00Z",
            updatedAtIso = "2026-11-29T16:40:00Z"
        )

        applicationsFlow.value = mapOf(
            approvedApp.id to approvedApp,
            pendingApp.id to pendingApp,
            rejectedApp.id to rejectedApp
        )
    }

    private fun seedDemoBookings() {
        bookingsFlow.value = listOf(
            Booking(
                id = "BK-9041",
                customerId = "usr_customer_demo",
                customerName = "Ayesha Khan",
                customerPhone = "+15550101001",
                providerId = "prov_demo_approved",
                serviceName = "AC Compressor Diagnostic & Tune-Up",
                bookingDate = "2026-12-06",
                bookingTime = "10:30 AM",
                locationAddress = "742 Evergreen Terrace, Austin, TX",
                notes = "Unit makes a rattling sound on startup. Gate code #4412.",
                priceDisplay = "$85.00",
                status = BookingStatus.PENDING,
                updatedAtIso = "2026-12-05T08:15:00Z"
            ),
            Booking(
                id = "BK-9042",
                customerId = "usr_cust_2",
                customerName = "Daniel Brooks",
                customerPhone = "+15550198812",
                providerId = "prov_demo_approved",
                serviceName = "Smart Thermostat Installation",
                bookingDate = "2026-12-06",
                bookingTime = "02:00 PM",
                locationAddress = "118 South Lamar Blvd, Austin, TX",
                notes = "Customer already purchased thermostat hardware.",
                priceDisplay = "$120.00",
                status = BookingStatus.PENDING,
                updatedAtIso = "2026-12-05T09:00:00Z"
            ),
            Booking(
                id = "BK-9038",
                customerId = "usr_cust_3",
                customerName = "Sofia Alvarez",
                customerPhone = "+15550174521",
                providerId = "prov_demo_approved",
                serviceName = "Kitchen Sink Pipe Leak Repair",
                bookingDate = "2026-12-05",
                bookingTime = "04:00 PM",
                locationAddress = "305 Barton Springs Rd, Austin, TX",
                notes = "Minor drip under P-trap.",
                priceDisplay = "$95.00",
                status = BookingStatus.ACCEPTED,
                updatedAtIso = "2026-12-04T17:30:00Z"
            ),
            Booking(
                id = "BK-9034",
                customerId = "usr_cust_4",
                customerName = "Liam O'Connor",
                customerPhone = "+15550163309",
                providerId = "prov_demo_approved",
                serviceName = "Circuit Breaker Inspection",
                bookingDate = "2026-12-02",
                bookingTime = "11:00 AM",
                locationAddress = "901 Guadalupe St, Austin, TX",
                notes = "Completed full panel load check.",
                priceDisplay = "$110.00",
                status = BookingStatus.COMPLETED,
                updatedAtIso = "2026-12-02T12:15:00Z"
            ),
            Booking(
                id = "BK-9029",
                customerId = "usr_cust_5",
                customerName = "Nadia Patel",
                customerPhone = "+15550154420",
                providerId = "prov_demo_approved",
                serviceName = "Commercial Rooftop Chiller Overhaul",
                bookingDate = "2026-12-01",
                bookingTime = "09:00 AM",
                locationAddress = "500 Cesar Chavez St, Austin, TX",
                notes = "Requested outside service radius & commercial permit scope.",
                priceDisplay = "$450.00",
                status = BookingStatus.REJECTED,
                rejectionReason = "Commercial crane equipment required; outside residential service scope.",
                updatedAtIso = "2026-11-30T15:00:00Z"
            )
        )
    }

    internal fun findUserRecordByIdentifier(identifier: String): DevCredentialRecord? {
        val trimmed = identifier.trim()
        val normalizedPhone = AuthValidator.normalizePhone(trimmed)
        return usersById.values.firstOrNull { record ->
            record.user.email.equals(trimmed, ignoreCase = true) ||
                AuthValidator.normalizePhone(record.user.phoneNumber) == normalizedPhone
        }
    }

    internal fun findApplicationByIdentifier(identifier: String): ProviderApplication? {
        val trimmed = identifier.trim()
        val normalizedPhone = AuthValidator.normalizePhone(trimmed)
        return applicationsFlow.value.values.firstOrNull { app ->
            app.id.equals(trimmed, ignoreCase = true) ||
                app.email.equals(trimmed, ignoreCase = true) ||
                AuthValidator.normalizePhone(app.phoneNumber) == normalizedPhone
        }
    }
}

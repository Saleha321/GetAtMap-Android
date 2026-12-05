package com.example.data.repository.mock

import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.repository.BookingRepository
import com.example.domain.usecase.ManageBookingUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Development-only implementation of [BookingRepository].
 * Enforces provider ownership and authorized booking status transitions.
 */
class MockBookingRepository(
    private val store: InMemoryDevDataStore,
    private val simulatedDelayMs: Long = 200L
) : BookingRepository {

    override fun observeProviderBookings(providerId: String): Flow<List<Booking>> {
        return store.bookingsFlow.map { list ->
            list.filter { it.providerId == providerId }
        }
    }

    override suspend fun getBookingById(bookingId: String): Result<Booking?> {
        if (simulatedDelayMs > 0) delay(simulatedDelayMs)
        return Result.success(store.bookingsFlow.value.firstOrNull { it.id == bookingId })
    }

    override suspend fun updateBookingStatus(
        bookingId: String,
        providerId: String,
        newStatus: BookingStatus,
        reason: String?
    ): Result<Booking> {
        if (simulatedDelayMs > 0) delay(simulatedDelayMs)
        val currentList = store.bookingsFlow.value
        val existing = currentList.firstOrNull { it.id == bookingId }
            ?: return Result.failure(IllegalArgumentException("Booking $bookingId not found."))

        if (existing.providerId != providerId) {
            return Result.failure(SecurityException("Unauthorized: Booking belongs to a different provider."))
        }

        val allowed = ManageBookingUseCase.allowedTransitions(existing.status)
        if (newStatus !in allowed) {
            return Result.failure(
                IllegalStateException(
                    "Transition from ${existing.status.displayName} to ${newStatus.displayName} is not permitted."
                )
            )
        }

        val updated = existing.copy(
            status = newStatus,
            rejectionReason = if (newStatus == BookingStatus.REJECTED) {
                reason?.trim()?.takeIf { it.isNotEmpty() } ?: "Declined by provider"
            } else {
                existing.rejectionReason
            },
            updatedAtIso = "2026-12-05T12:10:00Z"
        )

        store.bookingsFlow.value = currentList.map { if (it.id == bookingId) updated else it }
        return Result.success(updated)
    }
}

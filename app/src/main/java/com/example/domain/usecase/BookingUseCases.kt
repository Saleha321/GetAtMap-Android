package com.example.domain.usecase

import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.repository.BookingRepository
import kotlinx.coroutines.flow.Flow

class ManageBookingUseCase(
    private val bookingRepository: BookingRepository
) {
    fun observeProviderBookings(providerId: String): Flow<List<Booking>> {
        return bookingRepository.observeProviderBookings(providerId)
    }

    suspend fun getBookingById(bookingId: String): Result<Booking?> {
        return bookingRepository.getBookingById(bookingId)
    }

    suspend fun acceptBooking(bookingId: String, providerId: String): Result<Booking> {
        return bookingRepository.updateBookingStatus(
            bookingId = bookingId,
            providerId = providerId,
            newStatus = BookingStatus.ACCEPTED
        )
    }

    suspend fun rejectBooking(bookingId: String, providerId: String, reason: String?): Result<Booking> {
        return bookingRepository.updateBookingStatus(
            bookingId = bookingId,
            providerId = providerId,
            newStatus = BookingStatus.REJECTED,
            reason = reason
        )
    }

    suspend fun completeBooking(bookingId: String, providerId: String): Result<Booking> {
        return bookingRepository.updateBookingStatus(
            bookingId = bookingId,
            providerId = providerId,
            newStatus = BookingStatus.COMPLETED
        )
    }

    companion object {
        fun allowedTransitions(currentStatus: BookingStatus): Set<BookingStatus> {
            return when (currentStatus) {
                BookingStatus.PENDING -> setOf(BookingStatus.ACCEPTED, BookingStatus.REJECTED)
                BookingStatus.ACCEPTED -> setOf(BookingStatus.COMPLETED)
                BookingStatus.REJECTED, BookingStatus.COMPLETED, BookingStatus.CANCELLED -> emptySet()
            }
        }
    }
}

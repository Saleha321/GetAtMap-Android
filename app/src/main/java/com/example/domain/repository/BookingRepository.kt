package com.example.domain.repository

import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import kotlinx.coroutines.flow.Flow

interface BookingRepository {
    fun observeProviderBookings(providerId: String): Flow<List<Booking>>

    suspend fun getBookingById(bookingId: String): Result<Booking?>

    suspend fun updateBookingStatus(
        bookingId: String,
        providerId: String,
        newStatus: BookingStatus,
        reason: String? = null
    ): Result<Booking>
}

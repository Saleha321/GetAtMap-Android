package com.example.presentation.screens.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.usecase.ManageBookingUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BookingFilterTab(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    REJECTED("Rejected"),
    COMPLETED("Completed")
}

data class BookingManagementUiState(
    val providerId: String = "",
    val allBookings: List<Booking> = emptyList(),
    val selectedTab: BookingFilterTab = BookingFilterTab.ALL,
    val selectedBooking: Booking? = null,
    val isLoading: Boolean = false,
    val actionInProgressBookingId: String? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
) {
    val filteredBookings: List<Booking>
        get() = when (selectedTab) {
            BookingFilterTab.ALL -> allBookings
            BookingFilterTab.PENDING -> allBookings.filter { it.status == BookingStatus.PENDING }
            BookingFilterTab.ACCEPTED -> allBookings.filter { it.status == BookingStatus.ACCEPTED }
            BookingFilterTab.REJECTED -> allBookings.filter { it.status == BookingStatus.REJECTED }
            BookingFilterTab.COMPLETED -> allBookings.filter { it.status == BookingStatus.COMPLETED }
        }
}

class BookingManagementViewModel(
    private val manageBookingUseCase: ManageBookingUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookingManagementUiState())
    val uiState: StateFlow<BookingManagementUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null

    fun loadBookingsForProvider(providerId: String) {
        if (providerId.isBlank()) return
        if (_uiState.value.providerId == providerId && observeJob?.isActive == true) return

        observeJob?.cancel()
        _uiState.update { it.copy(providerId = providerId, isLoading = true, errorMessage = null) }

        observeJob = viewModelScope.launch {
            manageBookingUseCase.observeProviderBookings(providerId).collect { list ->
                _uiState.update { state ->
                    val updatedSelected = state.selectedBooking?.let { current ->
                        list.firstOrNull { it.id == current.id } ?: current
                    }
                    state.copy(
                        allBookings = list,
                        selectedBooking = updatedSelected,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun selectTab(tab: BookingFilterTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun loadBookingDetails(bookingId: String) {
        val local = _uiState.value.allBookings.firstOrNull { it.id == bookingId }
        if (local != null) {
            _uiState.update { it.copy(selectedBooking = local, errorMessage = null) }
            return
        }
        viewModelScope.launch {
            manageBookingUseCase.getBookingById(bookingId).fold(
                onSuccess = { booking ->
                    _uiState.update { it.copy(selectedBooking = booking) }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(errorMessage = err.message) }
                }
            )
        }
    }

    fun acceptBooking(bookingId: String) {
        val providerId = _uiState.value.providerId
        if (providerId.isBlank()) return
        _uiState.update { it.copy(actionInProgressBookingId = bookingId, errorMessage = null, feedbackMessage = null) }
        viewModelScope.launch {
            manageBookingUseCase.acceptBooking(bookingId, providerId).fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            actionInProgressBookingId = null,
                            selectedBooking = if (it.selectedBooking?.id == updated.id) updated else it.selectedBooking,
                            feedbackMessage = "Booking ${updated.id} accepted."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            actionInProgressBookingId = null,
                            errorMessage = err.message ?: "Unable to accept booking."
                        )
                    }
                }
            )
        }
    }

    fun rejectBooking(bookingId: String, reason: String?) {
        val providerId = _uiState.value.providerId
        if (providerId.isBlank()) return
        _uiState.update { it.copy(actionInProgressBookingId = bookingId, errorMessage = null, feedbackMessage = null) }
        viewModelScope.launch {
            manageBookingUseCase.rejectBooking(bookingId, providerId, reason).fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            actionInProgressBookingId = null,
                            selectedBooking = if (it.selectedBooking?.id == updated.id) updated else it.selectedBooking,
                            feedbackMessage = "Booking ${updated.id} rejected."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            actionInProgressBookingId = null,
                            errorMessage = err.message ?: "Unable to reject booking."
                        )
                    }
                }
            )
        }
    }

    fun completeBooking(bookingId: String) {
        val providerId = _uiState.value.providerId
        if (providerId.isBlank()) return
        _uiState.update { it.copy(actionInProgressBookingId = bookingId, errorMessage = null, feedbackMessage = null) }
        viewModelScope.launch {
            manageBookingUseCase.completeBooking(bookingId, providerId).fold(
                onSuccess = { updated ->
                    _uiState.update {
                        it.copy(
                            actionInProgressBookingId = null,
                            selectedBooking = if (it.selectedBooking?.id == updated.id) updated else it.selectedBooking,
                            feedbackMessage = "Booking ${updated.id} marked completed."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            actionInProgressBookingId = null,
                            errorMessage = err.message ?: "Unable to complete booking."
                        )
                    }
                }
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }
}

package com.example.presentation.screens.booking

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.presentation.components.EmptyStateView
import com.example.presentation.components.GetAtMapTopBar
import com.example.presentation.components.StatusBadge
import com.example.ui.theme.MapBlueAccent
import com.example.ui.theme.MapEmerald
import com.example.ui.theme.MapErrorRed
import com.example.ui.theme.MapNavyPrimary
import com.example.ui.theme.MapWarningAmber

@Composable
fun ProviderBookingsScreen(
    viewModel: BookingManagementViewModel,
    onNavigateBack: () -> Unit,
    onOpenBookingDetails: (bookingId: String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            GetAtMapTopBar(
                title = "Booking Management",
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            ) {
                // Filter Tabs: All, Pending, Accepted, Rejected, Completed
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    BookingFilterTab.entries.forEach { tab ->
                        val count = when (tab) {
                            BookingFilterTab.ALL -> state.allBookings.size
                            BookingFilterTab.PENDING -> state.allBookings.count { it.status == BookingStatus.PENDING }
                            BookingFilterTab.ACCEPTED -> state.allBookings.count { it.status == BookingStatus.ACCEPTED }
                            BookingFilterTab.REJECTED -> state.allBookings.count { it.status == BookingStatus.REJECTED }
                            BookingFilterTab.COMPLETED -> state.allBookings.count { it.status == BookingStatus.COMPLETED }
                        }
                        FilterChip(
                            selected = state.selectedTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            label = { Text("${tab.label} ($count)") },
                            modifier = Modifier.testTag("booking_filter_${tab.name}")
                        )
                    }
                }

                if (state.feedbackMessage != null) {
                    Surface(
                        color = MapEmerald.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = state.feedbackMessage!!,
                            color = MapEmerald,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (state.errorMessage != null) {
                    Surface(
                        color = MapErrorRed.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = state.errorMessage!!,
                            color = MapErrorRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                when {
                    state.isLoading -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    state.filteredBookings.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            EmptyStateView(
                                icon = Icons.Default.EventBusy,
                                title = "No ${state.selectedTab.label} Bookings",
                                subtitle = "Customer service bookings matching this status will appear here."
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.filteredBookings, key = { it.id }) { booking ->
                                BookingItemCard(
                                    booking = booking,
                                    isActionBusy = state.actionInProgressBookingId == booking.id,
                                    onCardClick = { onOpenBookingDetails(booking.id) },
                                    onAccept = { viewModel.acceptBooking(booking.id) },
                                    onReject = { viewModel.rejectBooking(booking.id, null) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookingItemCard(
    booking: Booking,
    isActionBusy: Boolean,
    onCardClick: () -> Unit,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    val statusColor = bookingStatusColor(booking.status)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("booking_card_${booking.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = booking.id,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MapBlueAccent
                )
                StatusBadge(label = booking.status.displayName, color = statusColor)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = booking.serviceName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MapNavyPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = booking.customerName,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp), tint = MapBlueAccent)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(booking.bookingDate, fontSize = 12.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(14.dp), tint = MapEmerald)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(booking.bookingTime, fontSize = 12.sp)
                }
            }

            if (booking.status == BookingStatus.PENDING) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isActionBusy,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MapErrorRed),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("booking_reject_${booking.id}")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reject", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onAccept,
                        enabled = !isActionBusy,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MapEmerald),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("booking_accept_${booking.id}")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Accept", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

fun bookingStatusColor(status: BookingStatus): Color = when (status) {
    BookingStatus.PENDING -> MapWarningAmber
    BookingStatus.ACCEPTED -> MapBlueAccent
    BookingStatus.COMPLETED -> MapEmerald
    BookingStatus.REJECTED, BookingStatus.CANCELLED -> MapErrorRed
}

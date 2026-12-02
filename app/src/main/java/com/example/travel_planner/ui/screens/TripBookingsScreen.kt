package com.example.travel_planner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.travel_planner.data.BookingCategory
import com.example.travel_planner.data.BookingEntity
import com.example.travel_planner.data.BookingFilterTab
import com.example.travel_planner.data.BookingRepository
import com.example.travel_planner.data.BookingUtils
import com.example.travel_planner.data.BookingsUiState
import com.example.travel_planner.data.DashboardRepository
import com.example.travel_planner.data.TripDateUtils
import kotlinx.coroutines.launch

private object BookingsColors {
    val ScreenBackground = Color(0xFFF3FAFC)
    val CardBackground = Color(0xFFFFFFFF)
    val PrimaryText = Color(0xFF1A333A)
    val SecondaryText = Color(0xFF7B8E95)
    val TealPrimary = Color(0xFF00778F)
    val TealIconBg = Color(0xFFD9F1F4)
    val TealIconTint = Color(0xFF147D89)
}

@Composable
fun TripBookingsScreen(
    tripId: String,
    onNavigateBack: () -> Unit,
    onAddBookingClick: () -> Unit = {},
    onEditBookingClick: (BookingEntity) -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var uiState by remember { mutableStateOf(BookingsUiState(tripId = tripId, isLoading = true)) }

    fun refreshBookings() {
        coroutineScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            val trip = DashboardRepository.getTripById(tripId)
            val bookings = BookingRepository.loadBookings(tripId)
            uiState = uiState.copy(
                tripTitle = trip?.title.orEmpty(),
                tripDateRange = if (trip != null) {
                    TripDateUtils.formatDateRange(trip.startDate, trip.endDate)
                } else {
                    ""
                },
                currencySymbol = trip?.currencySymbol ?: "RM",
                bookings = bookings,
                isLoading = false
            )
        }
    }

    DisposableEffect(lifecycleOwner, tripId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshBookings()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        containerColor = BookingsColors.ScreenBackground,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = BookingsColors.PrimaryText,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BookingsColors.ScreenBackground)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Button(
                    onClick = onAddBookingClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BookingsColors.TealPrimary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add Booking",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
        ) {
            // Header
            Text(
                text = "Bookings",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = BookingsColors.PrimaryText
            )

            Spacer(modifier = Modifier.height(4.dp))

            val reservationLabel = if (uiState.totalCount == 1) "1 reservation" else "${uiState.totalCount} reservations"
            val subtitle = if (uiState.tripDateRange.isNotBlank()) {
                "${uiState.tripDateRange}  ·  $reservationLabel"
            } else {
                reservationLabel
            }
            Text(
                text = subtitle,
                fontSize = 14.sp,
                color = BookingsColors.SecondaryText
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Filter Pills Row: All · X | Flights · X | Stays · X
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BookingFilterPill(
                    text = "All · ${uiState.totalCount}",
                    selected = uiState.selectedTab == BookingFilterTab.ALL,
                    onClick = { uiState = uiState.copy(selectedTab = BookingFilterTab.ALL) }
                )
                BookingFilterPill(
                    text = "Flights · ${uiState.flightsCount}",
                    selected = uiState.selectedTab == BookingFilterTab.FLIGHTS,
                    onClick = { uiState = uiState.copy(selectedTab = BookingFilterTab.FLIGHTS) }
                )
                BookingFilterPill(
                    text = "Stays · ${uiState.staysCount}",
                    selected = uiState.selectedTab == BookingFilterTab.STAYS,
                    onClick = { uiState = uiState.copy(selectedTab = BookingFilterTab.STAYS) }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Content Area
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = BookingsColors.TealPrimary)
                    }
                }

                uiState.filteredBookings.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        val emptyText = when (uiState.selectedTab) {
                            BookingFilterTab.ALL -> "No bookings yet. Tap + Add Booking to create one."
                            BookingFilterTab.FLIGHTS -> "No flight bookings yet."
                            BookingFilterTab.STAYS -> "No stay bookings yet."
                        }
                        Text(
                            text = emptyText,
                            fontSize = 14.sp,
                            color = BookingsColors.SecondaryText
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = uiState.filteredBookings,
                            key = { it.bookingId.ifEmpty { it.hashCode() } }
                        ) { booking ->
                            if (booking.category == BookingCategory.FLIGHT) {
                                FlightBookingCard(
                                    booking = booking,
                                    currencySymbol = uiState.currencySymbol,
                                    onEdit = { onEditBookingClick(booking) },
                                    onDelete = {
                                        coroutineScope.launch {
                                            BookingRepository.deleteBooking(booking.bookingId)
                                            refreshBookings()
                                        }
                                    }
                                )
                            } else {
                                StayBookingCard(
                                    booking = booking,
                                    currencySymbol = uiState.currencySymbol,
                                    onEdit = { onEditBookingClick(booking) },
                                    onDelete = {
                                        coroutineScope.launch {
                                            BookingRepository.deleteBooking(booking.bookingId)
                                            refreshBookings()
                                        }
                                    }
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
private fun BookingFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (selected) BookingsColors.TealPrimary else BookingsColors.CardBackground
    val textColor = if (selected) Color.White else BookingsColors.SecondaryText

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor
        )
    }
}

@Composable
private fun FlightBookingCard(
    booking: BookingEntity,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = BookingsColors.CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Top Row: Plane Icon + OUTBOUND FLIGHT + More Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(BookingsColors.TealIconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        tint = BookingsColors.TealIconTint,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = booking.flightDirection?.takeIf { it.isNotBlank() } ?: "OUTBOUND FLIGHT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    color = BookingsColors.SecondaryText,
                    modifier = Modifier.weight(1f)
                )

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "Booking options",
                            tint = BookingsColors.SecondaryText
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = Color(0xFFD32F2F)) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Route Title
            val originText = booking.origin?.takeIf { it.isNotBlank() } ?: "Origin"
            val destText = booking.destination?.takeIf { it.isNotBlank() } ?: "Destination"
            Text(
                text = "$originText  →  $destText",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = BookingsColors.PrimaryText
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Times Row
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${booking.originShortCode()}  ${booking.cleanDepartTime()}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = BookingsColors.PrimaryText
                )
                Text(
                    text = "   →   ",
                    fontSize = 13.sp,
                    color = BookingsColors.SecondaryText
                )
                Text(
                    text = "${booking.destinationShortCode()}  ${booking.cleanArriveTime()}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = BookingsColors.PrimaryText
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Date & Duration
            val dateFormatted = BookingUtils.formatShortDate(booking.startDate)
            val durationFormatted = booking.flightDurationText()
            val dateDurationLine = if (durationFormatted.isNotBlank()) {
                "$dateFormatted  ·  $durationFormatted"
            } else {
                dateFormatted
            }
            Text(
                text = dateDurationLine,
                fontSize = 12.sp,
                color = BookingsColors.SecondaryText
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Row: Ref & Price
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ref. ${booking.referenceNo.ifBlank { "-" }}",
                    fontSize = 12.sp,
                    color = BookingsColors.SecondaryText
                )
                Text(
                    text = booking.formattedPrice(currencySymbol),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = BookingsColors.PrimaryText
                )
            }
        }
    }
}

@Composable
private fun StayBookingCard(
    booking: BookingEntity,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = BookingsColors.CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Top Row: Bed Icon + YOUR STAY + More Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(BookingsColors.TealIconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Hotel,
                        contentDescription = null,
                        tint = BookingsColors.TealIconTint,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "YOUR STAY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    color = BookingsColors.SecondaryText,
                    modifier = Modifier.weight(1f)
                )

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "Booking options",
                            tint = BookingsColors.SecondaryText
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = Color(0xFFD32F2F)) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Hotel Name
            Text(
                text = booking.provider.ifBlank { "Hotel Stay" },
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = BookingsColors.PrimaryText
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Check-in & Check-out
            val checkInText = BookingUtils.formatShortDate(booking.startDate)
            val checkOutText = BookingUtils.formatShortDate(booking.endDate ?: booking.startDate)
            Text(
                text = "Check-in $checkInText  ·  Check-out $checkOutText",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = BookingsColors.PrimaryText
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Stay Details
            Text(
                text = booking.stayDetailsSubtitle(),
                fontSize = 12.sp,
                color = BookingsColors.SecondaryText
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Row: Ref & Price
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ref. ${booking.referenceNo.ifBlank { "-" }}",
                    fontSize = 12.sp,
                    color = BookingsColors.SecondaryText
                )
                Text(
                    text = booking.formattedPrice(currencySymbol),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = BookingsColors.PrimaryText
                )
            }
        }
    }
}
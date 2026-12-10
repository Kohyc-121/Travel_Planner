package com.example.travel_planner.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import java.text.SimpleDateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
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
import java.util.Calendar
import java.util.Locale

private object BookingsColors {
    val ScreenBackground = Color(0xFFF3FAFC)
    val CardBackground = Color(0xFFFFFFFF)
    val PrimaryText = Color(0xFF1B3B48)
    val SecondaryText = Color(0xFF7B8E95)
    val TealPrimary = Color(0xFF007E94)
    val TealIconBg = Color(0xFFD4EFF2)
    val TealIconTint = Color(0xFF007E94)
    val FieldBorder = Color(0xFFDCE6EB)
    val DeleteRed = Color(0xFFE52E2E)
    val DeleteSoftRed = Color(0xFFFDE8E8)
    val SummaryGrayBg = Color(0xFFF3F4F6)
}

@Composable
fun TripBookingsScreen(
    tripId: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var uiState by remember { mutableStateOf(BookingsUiState(tripId = tripId, isLoading = true)) }

    // Inline modal & delete dialog states
    var showAddDialog by remember { mutableStateOf(false) }
    var editingBooking by remember { mutableStateOf<BookingEntity?>(null) }
    var bookingToDelete by remember { mutableStateOf<BookingEntity?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }

    fun refreshBookings() {
        coroutineScope.launch {
            uiState = uiState.copy(isLoading = uiState.bookings.isEmpty(), errorMessage = null)
            val trip = DashboardRepository.getTripById(tripId)
            val bookings = BookingRepository.loadBookings(tripId)
            uiState = uiState.copy(
                tripTitle = trip?.title.orEmpty(),
                tripStartDate = trip?.startDate.orEmpty(),
                tripEndDate = trip?.endDate.orEmpty(),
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
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = BookingsColors.PrimaryText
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
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(30.dp),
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
                        fontWeight = FontWeight.Bold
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
            Text(
                text = "Bookings",
                fontSize = 34.sp,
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

            Spacer(modifier = Modifier.height(16.dp))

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

            Spacer(modifier = Modifier.height(16.dp))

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
                            fontSize = 15.sp,
                            color = BookingsColors.SecondaryText
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = uiState.filteredBookings,
                            key = { it.bookingId.ifEmpty { it.hashCode() } }
                        ) { booking ->
                            if (booking.category == BookingCategory.FLIGHT) {
                                FlightBookingCard(
                                    booking = booking,
                                    tripStartDate = uiState.tripStartDate,
                                    tripEndDate = uiState.tripEndDate,
                                    currencySymbol = uiState.currencySymbol,
                                    onEdit = { editingBooking = booking },
                                    onDeleteRequest = { bookingToDelete = booking }
                                )
                            } else {
                                StayBookingCard(
                                    booking = booking,
                                    tripStartDate = uiState.tripStartDate,
                                    tripEndDate = uiState.tripEndDate,
                                    currencySymbol = uiState.currencySymbol,
                                    onEdit = { editingBooking = booking },
                                    onDeleteRequest = { bookingToDelete = booking }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Inline Add Booking Modal ──────────────────────────────────────────────
    if (showAddDialog) {
        BookingFormDialog(
            title = "Add Booking Record",
            confirmText = "Add",
            showCategoryToggle = true,
            showDeleteButton = false,
            currencySymbol = uiState.currencySymbol,
            tripStartDate = uiState.tripStartDate,
            tripEndDate = uiState.tripEndDate,
            initialBooking = null,
            isBusy = isSaving,
            onDismiss = { if (!isSaving) showAddDialog = false },
            onDeleteClick = {},
            onSubmitFlight = { origin, destination, direction, date, depart, arrive, ref, price ->
                isSaving = true
                coroutineScope.launch {
                    val result = BookingRepository.createFlightBooking(
                        tripId = tripId,
                        origin = origin,
                        destination = destination,
                        flightDirection = direction,
                        flightDate = date,
                        departTime = depart,
                        arriveTime = arrive,
                        referenceNo = ref,
                        cost = price
                    )
                    isSaving = false
                    result.onSuccess {
                        showAddDialog = false
                        Toast.makeText(context, "Flight booking added!", Toast.LENGTH_SHORT).show()
                        refreshBookings()
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.localizedMessage ?: "Failed to add flight.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            },
            onSubmitStay = { hotelName, roomType, guests, checkIn, checkOut, ref, price ->
                isSaving = true
                coroutineScope.launch {
                    val result = BookingRepository.createStayBooking(
                        tripId = tripId,
                        hotelName = hotelName,
                        roomType = roomType,
                        guestsCount = guests,
                        checkInDate = checkIn,
                        checkOutDate = checkOut,
                        referenceNo = ref,
                        cost = price
                    )
                    isSaving = false
                    result.onSuccess {
                        showAddDialog = false
                        Toast.makeText(context, "Stay booking added!", Toast.LENGTH_SHORT).show()
                        refreshBookings()
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.localizedMessage ?: "Failed to add stay.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }

    // ── Inline Edit Booking Modal ─────────────────────────────────────────────
    editingBooking?.let { booking ->
        BookingFormDialog(
            title = "Edit Booking Record",
            confirmText = "Save",
            showCategoryToggle = false,
            showDeleteButton = true,
            currencySymbol = uiState.currencySymbol,
            tripStartDate = uiState.tripStartDate,
            tripEndDate = uiState.tripEndDate,
            initialBooking = booking,
            isBusy = isSaving,
            onDismiss = { if (!isSaving) editingBooking = null },
            onDeleteClick = {
                editingBooking = null
                bookingToDelete = booking
            },
            onSubmitFlight = { origin, destination, direction, date, depart, arrive, ref, price ->
                isSaving = true
                coroutineScope.launch {
                    val result = BookingRepository.updateFlightBooking(
                        bookingId = booking.bookingId,
                        origin = origin,
                        destination = destination,
                        flightDirection = direction,
                        flightDate = date,
                        departTime = depart,
                        arriveTime = arrive,
                        referenceNo = ref,
                        cost = price
                    )
                    isSaving = false
                    result.onSuccess {
                        editingBooking = null
                        Toast.makeText(context, "Flight updated!", Toast.LENGTH_SHORT).show()
                        refreshBookings()
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.localizedMessage ?: "Failed to update flight.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            },
            onSubmitStay = { hotelName, roomType, guests, checkIn, checkOut, ref, price ->
                isSaving = true
                coroutineScope.launch {
                    val result = BookingRepository.updateStayBooking(
                        bookingId = booking.bookingId,
                        hotelName = hotelName,
                        roomType = roomType,
                        guestsCount = guests,
                        checkInDate = checkIn,
                        checkOutDate = checkOut,
                        referenceNo = ref,
                        cost = price
                    )
                    isSaving = false
                    result.onSuccess {
                        editingBooking = null
                        Toast.makeText(context, "Stay updated!", Toast.LENGTH_SHORT).show()
                        refreshBookings()
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.localizedMessage ?: "Failed to update stay.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }

    // ── Double-Confirmation Delete Dialog ─────────────────────────────────────
    bookingToDelete?.let { booking ->
        val summaryTitle = if (booking.category == BookingCategory.FLIGHT) {
            val from = booking.origin?.takeIf { it.isNotBlank() } ?: "Flight"
            val to = booking.destination?.takeIf { it.isNotBlank() } ?: ""
            if (to.isNotBlank()) "$from → $to" else from
        } else {
            booking.provider.ifBlank { "Hotel Stay" }
        }
        val summaryDate = BookingUtils.formatShortDate(booking.startDate).uppercase()
        val summaryPrice = booking.formattedPrice(uiState.currencySymbol)

        BookingDeleteDialog(
            title = summaryTitle,
            dateText = summaryDate,
            priceText = summaryPrice,
            isDeleting = isDeleting,
            onDismiss = { if (!isDeleting) bookingToDelete = null },
            onConfirmDelete = {
                isDeleting = true
                val targetId = booking.bookingId
                uiState = uiState.copy(
                    bookings = uiState.bookings.filter { it.bookingId != targetId }
                )
                coroutineScope.launch {
                    val result = BookingRepository.deleteBooking(targetId)
                    isDeleting = false
                    bookingToDelete = null
                    result.onSuccess {
                        val deleteMessage = if (booking.category == BookingCategory.STAY) "Stay deleted" else "Flight deleted"
                        Toast.makeText(context, deleteMessage, Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.localizedMessage ?: "Failed to delete booking.",
                            Toast.LENGTH_LONG
                        ).show()
                        refreshBookings()
                    }
                }
            }
        )
    }
}

@Composable
private fun BookingFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(38.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) BookingsColors.TealPrimary else BookingsColors.CardBackground,
        border = if (!selected) BorderStroke(1.dp, BookingsColors.FieldBorder) else null
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else BookingsColors.PrimaryText
            )
        }
    }
}

@Composable
private fun FlightBookingCard(
    booking: BookingEntity,
    tripStartDate: String = "",
    tripEndDate: String = "",
    currencySymbol: String,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val isOutOfRange = com.example.travel_planner.data.BookingFormatUtils.isDateOutOfRange(
        booking.startDate, tripStartDate, tripEndDate
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(18.dp),
        color = BookingsColors.CardBackground,
        shadowElevation = 0.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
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
                            tint = BookingsColors.SecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Delete",
                                    color = BookingsColors.DeleteRed,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteRequest()
                            }
                        )
                    }
                }
            }

            if (isOutOfRange) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = Color(0xFFFFF3CD),
                    border = BorderStroke(1.dp, Color(0xFFFFC107)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "⚠️ Date out of trip range (${booking.startDate})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF856404),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val originText = booking.origin?.takeIf { it.isNotBlank() } ?: "Origin"
            val destText = booking.destination?.takeIf { it.isNotBlank() } ?: "Destination"
            Text(
                text = "$originText  →  $destText",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = BookingsColors.PrimaryText
            )

            Spacer(modifier = Modifier.height(6.dp))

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

            val rangeFormatted = booking.flightDateTimeRangeText()
            val durationFormatted = booking.flightDurationText()
            val dateDurationLine = if (rangeFormatted.isNotBlank() && durationFormatted.isNotBlank()) {
                "$rangeFormatted  ·  $durationFormatted"
            } else if (rangeFormatted.isNotBlank()) {
                rangeFormatted
            } else {
                BookingUtils.formatShortDate(booking.startDate)
            }
            Text(
                text = dateDurationLine,
                fontSize = 12.sp,
                color = BookingsColors.SecondaryText
            )

            Spacer(modifier = Modifier.height(10.dp))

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
    tripStartDate: String = "",
    tripEndDate: String = "",
    currencySymbol: String,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val isCheckInOutOfRange = com.example.travel_planner.data.BookingFormatUtils.isDateOutOfRange(
        booking.startDate, tripStartDate, tripEndDate
    )
    val isCheckOutOutOfRange = com.example.travel_planner.data.BookingFormatUtils.isDateOutOfRange(
        booking.endDate, tripStartDate, tripEndDate
    )
    val isInvalidCheckOut = booking.endDate != null && booking.endDate < booking.startDate
    val isOutOfRange = isCheckInOutOfRange || isCheckOutOutOfRange || isInvalidCheckOut

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(18.dp),
        color = BookingsColors.CardBackground,
        shadowElevation = 0.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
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
                            tint = BookingsColors.SecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Delete",
                                    color = BookingsColors.DeleteRed,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteRequest()
                            }
                        )
                    }
                }
            }

            if (isOutOfRange) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = Color(0xFFFFF3CD),
                    border = BorderStroke(1.dp, Color(0xFFFFC107)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isInvalidCheckOut) "⚠️ Check-out before check-in" else "⚠️ Date out of trip range",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF856404),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = booking.provider.ifBlank { "Hotel Stay" },
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = BookingsColors.PrimaryText
            )

            Spacer(modifier = Modifier.height(6.dp))

            val checkInText = BookingUtils.formatShortDate(booking.startDate)
            val checkOutText = BookingUtils.formatShortDate(booking.endDate ?: booking.startDate)
            Text(
                text = "Check-in $checkInText  ·  Check-out $checkOutText",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = BookingsColors.PrimaryText
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = booking.stayDetailsSubtitle(),
                fontSize = 12.sp,
                color = BookingsColors.SecondaryText
            )

            Spacer(modifier = Modifier.height(10.dp))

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

// ─── Inline Add / Edit Booking Modal Dialog ───────────────────────────────────
@Composable
private fun BookingFormDialog(
    title: String,
    confirmText: String,
    showCategoryToggle: Boolean,
    showDeleteButton: Boolean,
    currencySymbol: String,
    tripStartDate: String = "",
    tripEndDate: String = "",
    initialBooking: BookingEntity?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onDeleteClick: () -> Unit,
    onSubmitFlight: (
        origin: String,
        destination: String,
        flightDirection: String,
        flightDate: String,
        departTime: String,
        arriveTime: String,
        referenceNo: String,
        price: Double
    ) -> Unit,
    onSubmitStay: (
        hotelName: String,
        roomType: String,
        guestsCount: Int,
        checkInDate: String,
        checkOutDate: String,
        referenceNo: String,
        price: Double
    ) -> Unit
) {
    val context = LocalContext.current

    val currentTimeFormatted = remember {
        val sdf = SimpleDateFormat("hh:mm a", Locale.US)
        sdf.format(Calendar.getInstance().time)
    }

    var selectedCategory by remember(initialBooking?.bookingId) {
        mutableStateOf(initialBooking?.category ?: BookingCategory.FLIGHT)
    }

    // Flight fields
    var origin by remember(initialBooking) { mutableStateOf(initialBooking?.origin.orEmpty()) }
    var destination by remember(initialBooking) { mutableStateOf(initialBooking?.destination.orEmpty()) }
    var flightDirection by remember(initialBooking) {
        mutableStateOf(initialBooking?.flightDirection ?: "OUTBOUND FLIGHT")
    }
    var flightDateIso by remember(initialBooking) {
        mutableStateOf(
            if (initialBooking?.category == BookingCategory.FLIGHT) initialBooking.startDate else ""
        )
    }
    var departTime by remember(initialBooking) {
        mutableStateOf(
            initialBooking?.departTime?.let { BookingUtils.formatTime(it) } ?: currentTimeFormatted
        )
    }
    var arriveTime by remember(initialBooking) {
        mutableStateOf(
            initialBooking?.arriveTime?.let { BookingUtils.formatTime(it) } ?: currentTimeFormatted
        )
    }

    // Stay fields
    var hotelName by remember(initialBooking) {
        mutableStateOf(
            if (initialBooking?.category == BookingCategory.STAY) initialBooking.provider else ""
        )
    }
    var roomType by remember(initialBooking) {
        mutableStateOf(initialBooking?.roomType.orEmpty())
    }
    var guestsCount by remember(initialBooking) {
        mutableIntStateOf(initialBooking?.guestsCount ?: 2)
    }
    var checkInIso by remember(initialBooking) {
        mutableStateOf(
            if (initialBooking?.category == BookingCategory.STAY) initialBooking.startDate else ""
        )
    }
    var checkOutIso by remember(initialBooking) {
        mutableStateOf(
            if (initialBooking?.category == BookingCategory.STAY) initialBooking.endDate.orEmpty() else ""
        )
    }

    // Shared fields
    var referenceNo by remember(initialBooking) { mutableStateOf(initialBooking?.referenceNo.orEmpty()) }
    var priceText by remember(initialBooking) {
        mutableStateOf(
            initialBooking?.cost?.takeIf { it > 0.0 }?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            }.orEmpty()
        )
    }

    var directionExpanded by remember { mutableStateOf(false) }
    var roomExpanded by remember { mutableStateOf(false) }
    var guestsExpanded by remember { mutableStateOf(false) }

    var originError by remember { mutableStateOf<String?>(null) }
    var destinationError by remember { mutableStateOf<String?>(null) }
    var flightDateError by remember { mutableStateOf<String?>(null) }
    var timeError by remember { mutableStateOf<String?>(null) }
    var hotelError by remember { mutableStateOf<String?>(null) }
    var checkInDateError by remember { mutableStateOf<String?>(null) }
    var checkOutDateError by remember { mutableStateOf<String?>(null) }

    fun openDatePicker(currentIso: String, onDateSelected: (String) -> Unit) {
        val cal = Calendar.getInstance()
        val initIso = currentIso.ifBlank { tripStartDate }
        TripDateUtils.isoDateToMillis(initIso)?.let { cal.timeInMillis = it }
        val dialog = DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val selected = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                onDateSelected(selected)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )

        // Restrict DatePicker min/max date to the active trip date range
        val minMs = TripDateUtils.isoDateToMillis(tripStartDate)
        val maxMs = TripDateUtils.isoDateToMillis(tripEndDate)
        if (minMs != null) dialog.datePicker.minDate = minMs
        if (maxMs != null) dialog.datePicker.maxDate = maxMs

        dialog.show()
    }

    fun openTimePicker(currentTime: String, onTimeSelected: (String) -> Unit) {
        val now = Calendar.getInstance()
        var initHour = now.get(Calendar.HOUR_OF_DAY)
        var initMinute = now.get(Calendar.MINUTE)

        if (currentTime.isNotBlank()) {
            try {
                val sdf = SimpleDateFormat("hh:mm a", Locale.US)
                val date = sdf.parse(currentTime.trim())
                if (date != null) {
                    val cal = Calendar.getInstance().apply { time = date }
                    initHour = cal.get(Calendar.HOUR_OF_DAY)
                    initMinute = cal.get(Calendar.MINUTE)
                } else {
                    val parts = currentTime.split(":")
                    initHour = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: initHour
                    initMinute = parts.getOrNull(1)?.trim()?.take(2)?.toIntOrNull() ?: initMinute
                }
            } catch (_: Exception) {
                val parts = currentTime.split(":")
                initHour = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: initHour
                initMinute = parts.getOrNull(1)?.trim()?.take(2)?.toIntOrNull() ?: initMinute
            }
        }

        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hourOfDay)
                    set(Calendar.MINUTE, minute)
                }
                val sdf = SimpleDateFormat("hh:mm a", Locale.US)
                val formatted = sdf.format(cal.time)
                onTimeSelected(formatted)
            },
            initHour,
            initMinute,
            false
        ).show()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header + Top-Right Delete Bin Icon (on Edit)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = BookingsColors.PrimaryText,
                        modifier = Modifier.weight(1f)
                    )

                    if (showDeleteButton) {
                        IconButton(
                            onClick = onDeleteClick,
                            enabled = !isBusy
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Delete booking",
                                tint = BookingsColors.DeleteRed,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                // Category Pill Toggle (Flight / Reservation)
                if (showCategoryToggle) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModalCategoryPill(
                            label = "Flight",
                            selected = selectedCategory == BookingCategory.FLIGHT,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f),
                            onClick = { selectedCategory = BookingCategory.FLIGHT }
                        )
                        ModalCategoryPill(
                            label = "Reservation",
                            selected = selectedCategory == BookingCategory.STAY,
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f),
                            onClick = { selectedCategory = BookingCategory.STAY }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (selectedCategory == BookingCategory.FLIGHT) {
                    // From -> To Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            ModalFieldLabel("From")
                            ModalTextField(
                                value = origin,
                                onValueChange = {
                                    origin = it
                                    if (originError != null) originError = null
                                },
                                isError = originError != null,
                                placeholder = "Origin",
                                enabled = !isBusy
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = BookingsColors.PrimaryText,
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 16.dp)
                                .size(18.dp)
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            ModalFieldLabel("To")
                            ModalTextField(
                                value = destination,
                                onValueChange = {
                                    destination = it
                                    if (destinationError != null) destinationError = null
                                },
                                isError = destinationError != null,
                                placeholder = "Destination",
                                enabled = !isBusy
                            )
                        }
                    }
                    if (originError != null) {
                        Text(
                            text = originError!!,
                            color = Color(0xFFE52E2E),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                        )
                    } else if (destinationError != null) {
                        Text(
                            text = destinationError!!,
                            color = Color(0xFFE52E2E),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Type of Flight Dropdown
                    ModalFieldLabel("Type of Flight")
                    Box {
                        ModalSelectorBox(
                            text = flightDirection,
                            placeholder = "Select flight direction",
                            enabled = !isBusy,
                            onClick = { directionExpanded = true }
                        )
                        DropdownMenu(
                            expanded = directionExpanded,
                            onDismissRequest = { directionExpanded = false },
                            modifier = Modifier.background(Color.White)
                        ) {
                            listOf("OUTBOUND FLIGHT", "RETURN FLIGHT").forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        flightDirection = option
                                        directionExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Date Picker
                    ModalFieldLabel("Date")
                    ModalSelectorBox(
                        text = if (flightDateIso.isNotBlank()) {
                            TripDateUtils.formatDisplayDate(flightDateIso)
                        } else {
                            ""
                        },
                        placeholder = "Select date",
                        enabled = !isBusy,
                        onClick = {
                            openDatePicker(flightDateIso) {
                                flightDateIso = it
                                if (flightDateError != null) flightDateError = null
                            }
                        }
                    )
                    flightDateError?.let { msg ->
                        Text(
                            text = msg,
                            color = Color(0xFFE52E2E),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Depart & Arrive Time Pickers (default to current time)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            ModalFieldLabel("Depart")
                            ModalSelectorBox(
                                text = departTime,
                                placeholder = currentTimeFormatted,
                                showDropdownIcon = false,
                                enabled = !isBusy,
                                onClick = {
                                    openTimePicker(departTime) {
                                        departTime = it
                                        if (timeError != null) timeError = null
                                    }
                                }
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            ModalFieldLabel("Arrive")
                            ModalSelectorBox(
                                text = arriveTime,
                                placeholder = currentTimeFormatted,
                                showDropdownIcon = false,
                                enabled = !isBusy,
                                onClick = {
                                    openTimePicker(arriveTime) {
                                        arriveTime = it
                                        if (timeError != null) timeError = null
                                    }
                                }
                            )
                        }
                    }
                    timeError?.let { msg ->
                        Text(
                            text = msg,
                            color = Color(0xFFE52E2E),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                        )
                    }
                } else {
                    // Hotel Name
                    ModalFieldLabel("Hotel Name")
                    ModalTextField(
                        value = hotelName,
                        onValueChange = {
                            hotelName = it
                            if (hotelError != null) hotelError = null
                        },
                        isError = hotelError != null,
                        placeholder = "Hotel name",
                        enabled = !isBusy
                    )
                    hotelError?.let { msg ->
                        Text(
                            text = msg,
                            color = Color(0xFFE52E2E),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Room Dropdown & Guest Dropdown Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            ModalFieldLabel("Room")
                            Box {
                                ModalSelectorBox(
                                    text = roomType,
                                    placeholder = "Select room",
                                    enabled = !isBusy,
                                    onClick = { roomExpanded = true }
                                )
                                DropdownMenu(
                                    expanded = roomExpanded,
                                    onDismissRequest = { roomExpanded = false },
                                    modifier = Modifier.background(Color.White)
                                ) {
                                    listOf(
                                        "Standard",
                                        "Deluxe",
                                        "Twin",
                                        "Double",
                                        "Suite",
                                        "Family"
                                    ).forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option) },
                                            onClick = {
                                                roomType = option
                                                roomExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            ModalFieldLabel("Guest")
                            Box {
                                ModalSelectorBox(
                                    text = if (guestsCount == 1) "1 guest" else "$guestsCount guests",
                                    placeholder = "Select guests",
                                    enabled = !isBusy,
                                    onClick = { guestsExpanded = true }
                                )
                                DropdownMenu(
                                    expanded = guestsExpanded,
                                    onDismissRequest = { guestsExpanded = false },
                                    modifier = Modifier.background(Color.White)
                                ) {
                                    (1..10).forEach { count ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(if (count == 1) "1 guest" else "$count guests")
                                            },
                                            onClick = {
                                                guestsCount = count
                                                guestsExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Check In Date Picker
                    ModalFieldLabel("Check In")
                    ModalSelectorBox(
                        text = if (checkInIso.isNotBlank()) {
                            TripDateUtils.formatDisplayDate(checkInIso)
                        } else {
                            ""
                        },
                        placeholder = "Select check-in date",
                        enabled = !isBusy,
                        onClick = {
                            openDatePicker(checkInIso) { selected ->
                                checkInIso = selected
                                if (checkOutIso.isNotBlank() && checkOutIso < selected) {
                                    checkOutIso = selected
                                }
                                if (checkInDateError != null) checkInDateError = null
                                if (checkOutDateError != null) checkOutDateError = null
                            }
                        }
                    )
                    checkInDateError?.let { msg ->
                        Text(
                            text = msg,
                            color = Color(0xFFE52E2E),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Check out Date Picker
                    ModalFieldLabel("Check out Date")
                    ModalSelectorBox(
                        text = if (checkOutIso.isNotBlank()) {
                            TripDateUtils.formatDisplayDate(checkOutIso)
                        } else {
                            ""
                        },
                        placeholder = "Select check-out date",
                        enabled = !isBusy,
                        onClick = {
                            openDatePicker(checkOutIso.ifBlank { checkInIso }) { selected ->
                                checkOutIso = selected
                                if (checkOutDateError != null) checkOutDateError = null
                            }
                        }
                    )
                    checkOutDateError?.let { msg ->
                        Text(
                            text = msg,
                            color = Color(0xFFE52E2E),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Shared Booking Ref & Price Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        ModalFieldLabel("Booking Ref")
                        ModalTextField(
                            value = referenceNo,
                            onValueChange = { referenceNo = it },
                            placeholder = "Code",
                            enabled = !isBusy
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        ModalFieldLabel("Price")
                        ModalTextField(
                            value = priceText,
                            onValueChange = { input ->
                                if (input.all { it.isDigit() || it == '.' }) {
                                    priceText = input
                                }
                            },
                            placeholder = "0",
                            prefixText = "$currencySymbol ",
                            keyboardType = KeyboardType.Decimal,
                            enabled = !isBusy
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Confirm Button
                Button(
                    onClick = {
                        originError = null
                        destinationError = null
                        flightDateError = null
                        timeError = null
                        hotelError = null
                        checkInDateError = null
                        checkOutDateError = null

                        val parsedPrice = priceText.toDoubleOrNull() ?: 0.0
                        if (selectedCategory == BookingCategory.FLIGHT) {
                            var hasError = false
                            if (origin.isBlank()) {
                                originError = "Origin city is required."
                                hasError = true
                            }
                            if (destination.isBlank()) {
                                destinationError = "Destination city is required."
                                hasError = true
                            }
                            if (origin.isNotBlank() && destination.isNotBlank() && origin.trim().equals(destination.trim(), ignoreCase = true)) {
                                originError = "Origin and destination cities cannot be the same."
                                destinationError = "Origin and destination cities cannot be the same."
                                hasError = true
                            }
                            if (flightDateIso.isBlank()) {
                                flightDateError = "Please select a flight date."
                                hasError = true
                            } else if (tripStartDate.isNotBlank() && tripEndDate.isNotBlank()) {
                                if (flightDateIso < tripStartDate || flightDateIso > tripEndDate) {
                                    flightDateError = "Flight date ($flightDateIso) is outside trip date range ($tripStartDate to $tripEndDate)."
                                    hasError = true
                                }
                            }
                            if (departTime.isBlank() || arriveTime.isBlank()) {
                                timeError = "Please select departure and arrival times."
                                hasError = true
                            }

                            if (hasError) return@Button

                            onSubmitFlight(
                                origin.trim(),
                                destination.trim(),
                                flightDirection,
                                flightDateIso,
                                departTime,
                                arriveTime,
                                referenceNo.trim(),
                                parsedPrice
                            )
                        } else {
                            var hasError = false
                            if (hotelName.isBlank()) {
                                hotelError = "Hotel name is required."
                                hasError = true
                            }
                            if (checkInIso.isBlank()) {
                                checkInDateError = "Please select check-in date."
                                hasError = true
                            } else if (tripStartDate.isNotBlank() && tripEndDate.isNotBlank()) {
                                if (checkInIso < tripStartDate || checkInIso > tripEndDate) {
                                    checkInDateError = "Check-in date ($checkInIso) is outside trip date range ($tripStartDate to $tripEndDate)."
                                    hasError = true
                                }
                            }
                            if (checkOutIso.isBlank()) {
                                checkOutDateError = "Please select check-out date."
                                hasError = true
                            } else if (checkInIso.isNotBlank() && checkOutIso < checkInIso) {
                                checkOutDateError = "Check-out date must be after check-in date."
                                hasError = true
                            } else if (tripStartDate.isNotBlank() && tripEndDate.isNotBlank()) {
                                if (checkOutIso < tripStartDate || checkOutIso > tripEndDate) {
                                    checkOutDateError = "Check-out date ($checkOutIso) is outside trip date range ($tripStartDate to $tripEndDate)."
                                    hasError = true
                                }
                            }

                            if (hasError) return@Button

                            onSubmitStay(
                                hotelName.trim(),
                                roomType.ifBlank { "Standard Room" },
                                guestsCount,
                                checkInIso,
                                checkOutIso,
                                referenceNo.trim(),
                                parsedPrice
                            )
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BookingsColors.TealPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = confirmText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "cancel",
                    color = BookingsColors.PrimaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable(enabled = !isBusy, onClick = onDismiss)
                        .padding(8.dp)
                )
            }
        }
    }
}

// ─── Double-Confirmation Delete Dialog ──────────────────────────────────────
@Composable
private fun BookingDeleteDialog(
    title: String,
    dateText: String,
    priceText: String,
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BookingsColors.DeleteSoftRed)
                            .border(1.dp, BookingsColors.DeleteRed.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = BookingsColors.DeleteRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "Delete This booking ?",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = BookingsColors.PrimaryText
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BookingsColors.SummaryGrayBg)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = BookingsColors.PrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (dateText.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = dateText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = BookingsColors.SecondaryText
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = priceText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BookingsColors.PrimaryText
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "This also permanently deletes this booking\nCannot be undone",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = BookingsColors.SecondaryText
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isDeleting,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BookingsColors.FieldBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = BookingsColors.PrimaryText
                        )
                    }

                    Button(
                        onClick = onConfirmDelete,
                        enabled = !isDeleting,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BookingsColors.DeleteRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text(
                            text = if (isDeleting) "Deleting..." else "Delete",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModalCategoryPill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor = if (selected) BookingsColors.TealPrimary else Color.White
    val textColor = if (selected) Color.White else BookingsColors.SecondaryText
    val borderColor = if (selected) BookingsColors.TealPrimary else BookingsColors.FieldBorder

    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ModalFieldLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = BookingsColors.PrimaryText,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun ModalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean = true,
    isError: Boolean = false,
    prefixText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        isError = isError,
        singleLine = true,
        placeholder = {
            Text(
                text = placeholder,
                fontSize = 13.sp,
                color = BookingsColors.SecondaryText
            )
        },
        prefix = prefixText?.let {
            {
                Text(
                    text = it,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = BookingsColors.PrimaryText
                )
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = BookingsColors.TealPrimary,
            unfocusedBorderColor = BookingsColors.FieldBorder,
            errorBorderColor = Color(0xFFE52E2E),
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ModalSelectorBox(
    text: String,
    placeholder: String,
    enabled: Boolean = true,
    showDropdownIcon: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .border(1.dp, BookingsColors.FieldBorder, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text.ifBlank { placeholder },
            fontSize = 13.sp,
            color = if (text.isBlank()) BookingsColors.SecondaryText else BookingsColors.PrimaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (showDropdownIcon) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = BookingsColors.SecondaryText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
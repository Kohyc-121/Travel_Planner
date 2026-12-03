package com.example.travel_planner.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.travel_planner.data.BookingCategory
import com.example.travel_planner.data.BookingEntity
import com.example.travel_planner.data.BookingRepository
import com.example.travel_planner.data.BookingUtils
import com.example.travel_planner.data.TripDateUtils
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

private object BookingFormColors {
    val ScreenBg = Color(0xFFF1F9F8)
    val CardBg = Color(0xFFFFFFFF)
    val Border = Color(0xFFE1ECEB)
    val PrimaryText = Color(0xFF1A333A)
    val SecondaryText = Color(0xFF667C80)
    val TealPrimary = Color(0xFF007B8F)
    val DeleteRed = Color(0xFFE52E2E)
    val DeleteSoftRed = Color(0xFFFDE8E8)
    val SummaryGrayBg = Color(0xFFF3F4F6)
}

@Composable
fun AddBookingScreen(
    tripId: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var isBusy by remember { mutableStateOf(false) }

    BookingFormScreen(
        screenTitle = "Add Booking Record",
        primaryButtonLabel = "Add",
        showCategoryToggle = true,
        showDeleteButton = false,
        initialBooking = null,
        isLoadingInitial = false,
        isBusy = isBusy,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onDeleteConfirmed = {},
        onSubmitFlight = { origin, destination, direction, date, depart, arrive, ref, price ->
            isBusy = true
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
                isBusy = false
                result.onSuccess {
                    Toast.makeText(context, "Flight booking added!", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to add flight.")
                }
            }
        },
        onSubmitStay = { hotelName, roomType, guests, checkIn, checkOut, ref, price ->
            isBusy = true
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
                isBusy = false
                result.onSuccess {
                    Toast.makeText(context, "Stay booking added!", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to add stay.")
                }
            }
        }
    )
}

@Composable
internal fun BookingFormScreen(
    screenTitle: String,
    primaryButtonLabel: String,
    showCategoryToggle: Boolean,
    showDeleteButton: Boolean,
    initialBooking: BookingEntity?,
    isLoadingInitial: Boolean,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onDeleteConfirmed: () -> Unit,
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
    val coroutineScope = rememberCoroutineScope()

    var selectedCategory by remember(initialBooking) {
        mutableStateOf(initialBooking?.category ?: BookingCategory.FLIGHT)
    }

    // Flight states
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
        mutableStateOf(initialBooking?.departTime?.let { BookingUtils.formatTime(it) }.orEmpty())
    }
    var arriveTime by remember(initialBooking) {
        mutableStateOf(initialBooking?.arriveTime?.let { BookingUtils.formatTime(it) }.orEmpty())
    }

    // Stay / Reservation states
    var hotelName by remember(initialBooking) {
        mutableStateOf(
            if (initialBooking?.category == BookingCategory.STAY) initialBooking.provider else ""
        )
    }
    var roomType by remember(initialBooking) { mutableStateOf(initialBooking?.roomType.orEmpty()) }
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

    // Shared states
    var referenceNo by remember(initialBooking) { mutableStateOf(initialBooking?.referenceNo.orEmpty()) }
    var priceText by remember(initialBooking) {
        mutableStateOf(
            initialBooking?.cost?.takeIf { it > 0.0 }?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            }.orEmpty()
        )
    }

    // Dropdown & Dialog states
    var showDirectionDropdown by remember { mutableStateOf(false) }
    var showRoomDropdown by remember { mutableStateOf(false) }
    var showGuestsDropdown by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    fun openDatePicker(currentIso: String, onDateSelected: (String) -> Unit) {
        val cal = Calendar.getInstance()
        TripDateUtils.isoDateToMillis(currentIso)?.let { cal.timeInMillis = it }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val selected = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                onDateSelected(selected)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun openTimePicker(currentTime: String, onTimeSelected: (String) -> Unit) {
        val parts = currentTime.split(":")
        val initHour = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val initMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                onTimeSelected(String.format(Locale.US, "%02d:%02d", hourOfDay, minute))
            },
            initHour,
            initMinute,
            true
        ).show()
    }

    Scaffold(
        containerColor = BookingFormColors.ScreenBg,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        if (isLoadingInitial) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = BookingFormColors.TealPrimary)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .systemBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = BookingFormColors.CardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    // Header row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onNavigateBack, enabled = !isBusy) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Back",
                                tint = BookingFormColors.PrimaryText,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Text(
                            text = screenTitle,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = BookingFormColors.PrimaryText,
                            modifier = Modifier.weight(1f)
                        )

                        if (showDeleteButton) {
                            IconButton(
                                onClick = { showDeleteDialog = true },
                                enabled = !isBusy
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Delete booking",
                                    tint = BookingFormColors.DeleteRed,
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
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CategoryTogglePill(
                                label = "Flight",
                                selected = selectedCategory == BookingCategory.FLIGHT,
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedCategory = BookingCategory.FLIGHT }
                            )
                            CategoryTogglePill(
                                label = "Reservation",
                                selected = selectedCategory == BookingCategory.STAY,
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedCategory = BookingCategory.STAY }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Scrollable Form Fields
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (selectedCategory == BookingCategory.FLIGHT) {
                            // From -> To Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    BookingFieldLabel("From")
                                    BookingOutlinedField(
                                        value = origin,
                                        onValueChange = { origin = it },
                                        placeholder = "Origin",
                                        enabled = !isBusy
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = BookingFormColors.PrimaryText,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 16.dp)
                                        .size(18.dp)
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    BookingFieldLabel("To")
                                    BookingOutlinedField(
                                        value = destination,
                                        onValueChange = { destination = it },
                                        placeholder = "Destination ",
                                        enabled = !isBusy
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Type of Flight Dropdown
                            BookingFieldLabel("Type of Flight")
                            Box {
                                BookingSelectorBox(
                                    text = flightDirection,
                                    placeholder = "Select flight type",
                                    enabled = !isBusy,
                                    onClick = { showDirectionDropdown = true }
                                )

                                DropdownMenu(
                                    expanded = showDirectionDropdown,
                                    onDismissRequest = { showDirectionDropdown = false }
                                ) {
                                    listOf("OUTBOUND FLIGHT", "RETURN FLIGHT").forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option) },
                                            onClick = {
                                                flightDirection = option
                                                showDirectionDropdown = false
                                            }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Flight Date Picker
                            BookingFieldLabel("Date")
                            BookingSelectorBox(
                                text = if (flightDateIso.isNotBlank()) {
                                    TripDateUtils.formatDisplayDate(flightDateIso)
                                } else {
                                    ""
                                },
                                placeholder = "Select date",
                                enabled = !isBusy,
                                onClick = {
                                    openDatePicker(flightDateIso) { flightDateIso = it }
                                }
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Depart & Arrive Time Pickers
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    BookingFieldLabel("Depart")
                                    BookingSelectorBox(
                                        text = departTime,
                                        placeholder = "Select time",
                                        showDropdownIcon = false,
                                        enabled = !isBusy,
                                        onClick = {
                                            openTimePicker(departTime) { departTime = it }
                                        }
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    BookingFieldLabel("Arrive")
                                    BookingSelectorBox(
                                        text = arriveTime,
                                        placeholder = "Select time",
                                        showDropdownIcon = false,
                                        enabled = !isBusy,
                                        onClick = {
                                            openTimePicker(arriveTime) { arriveTime = it }
                                        }
                                    )
                                }
                            }
                        } else {
                            // Hotel Name
                            BookingFieldLabel("Hotel Name")
                            BookingOutlinedField(
                                value = hotelName,
                                onValueChange = { hotelName = it },
                                placeholder = "Enter hotel name",
                                enabled = !isBusy
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Room & Guest Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    BookingFieldLabel("Room")
                                    Box {
                                        BookingSelectorBox(
                                            text = roomType,
                                            placeholder = "Select room type",
                                            enabled = !isBusy,
                                            onClick = { showRoomDropdown = true }
                                        )

                                        DropdownMenu(
                                            expanded = showRoomDropdown,
                                            onDismissRequest = { showRoomDropdown = false }
                                        ) {
                                            listOf(
                                                "Standard Room",
                                                "Deluxe Room",
                                                "Suite",
                                                "Executive Suite",
                                                "Family Room",
                                                "Penthouse",
                                                "Villa"
                                            ).forEach { option ->
                                                DropdownMenuItem(
                                                    text = { Text(option) },
                                                    onClick = {
                                                        roomType = option
                                                        showRoomDropdown = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    BookingFieldLabel("Guest")
                                    Box {
                                        BookingSelectorBox(
                                            text = if (guestsCount == 1) "1 guest" else "$guestsCount guests",
                                            placeholder = "Select guests",
                                            enabled = !isBusy,
                                            onClick = { showGuestsDropdown = true }
                                        )

                                        DropdownMenu(
                                            expanded = showGuestsDropdown,
                                            onDismissRequest = { showGuestsDropdown = false }
                                        ) {
                                            (1..10).forEach { count ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(if (count == 1) "1 guest" else "$count guests")
                                                    },
                                                    onClick = {
                                                        guestsCount = count
                                                        showGuestsDropdown = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Check In Date Picker
                            BookingFieldLabel("Check In")
                            BookingSelectorBox(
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
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Check out Date Picker
                            BookingFieldLabel("Check out Date")
                            BookingSelectorBox(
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
                                    }
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Booking Ref & Price Row (Shared for both Flight & Stay)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                BookingFieldLabel("Booking Ref")
                                BookingOutlinedField(
                                    value = referenceNo,
                                    onValueChange = { referenceNo = it },
                                    placeholder = "Enter booking ref",
                                    enabled = !isBusy
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                BookingFieldLabel("Price")
                                BookingOutlinedField(
                                    value = priceText,
                                    onValueChange = { input ->
                                        if (input.all { it.isDigit() || it == '.' }) {
                                            priceText = input
                                        }
                                    },
                                    placeholder = "0.00",
                                    prefixText = "RM ",
                                    keyboardType = KeyboardType.Decimal,
                                    enabled = !isBusy
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Bottom Submit Button
                    Button(
                        onClick = {
                            val parsedPrice = priceText.toDoubleOrNull() ?: 0.0
                            if (selectedCategory == BookingCategory.FLIGHT) {
                                when {
                                    origin.isBlank() || destination.isBlank() -> coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Please enter both origin and destination.")
                                    }
                                    flightDateIso.isBlank() -> coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Please select a flight date.")
                                    }
                                    departTime.isBlank() || arriveTime.isBlank() -> coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Please select depart and arrive times.")
                                    }
                                    referenceNo.isBlank() -> coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Please enter a booking reference.")
                                    }
                                    else -> onSubmitFlight(
                                        origin,
                                        destination,
                                        flightDirection,
                                        flightDateIso,
                                        departTime,
                                        arriveTime,
                                        referenceNo,
                                        parsedPrice
                                    )
                                }
                            } else {
                                when {
                                    hotelName.isBlank() -> coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Please enter a hotel name.")
                                    }
                                    checkInIso.isBlank() || checkOutIso.isBlank() -> coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Please select check-in and check-out dates.")
                                    }
                                    checkOutIso < checkInIso -> coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Check-out date cannot be before check-in.")
                                    }
                                    referenceNo.isBlank() -> coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Please enter a booking reference.")
                                    }
                                    else -> onSubmitStay(
                                        hotelName,
                                        roomType.ifBlank { "Standard" },
                                        guestsCount,
                                        checkInIso,
                                        checkOutIso,
                                        referenceNo,
                                        parsedPrice
                                    )
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BookingFormColors.TealPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = primaryButtonLabel,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onNavigateBack,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, BookingFormColors.Border),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = BookingFormColors.TealPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        val displayTitle = if (selectedCategory == BookingCategory.FLIGHT) {
            "$origin → $destination"
        } else {
            hotelName
        }
        val displayDate = if (selectedCategory == BookingCategory.FLIGHT) {
            BookingUtils.formatShortDate(flightDateIso)
        } else {
            BookingUtils.formatShortDate(checkInIso)
        }
        val formattedPrice = (priceText.toDoubleOrNull() ?: 0.0).let {
            val num = NumberFormat.getNumberInstance(Locale.US).format(it.toLong())
            "RM $num"
        }

        DeleteBookingDialog(
            bookingTitle = displayTitle,
            bookingDate = displayDate,
            bookingAmount = formattedPrice,
            onDismiss = { showDeleteDialog = false },
            onConfirmDelete = {
                showDeleteDialog = false
                onDeleteConfirmed()
            }
        )
    }
}

@Composable
private fun CategoryTogglePill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor = if (selected) BookingFormColors.TealPrimary else BookingFormColors.CardBg
    val textColor = if (selected) Color.White else BookingFormColors.PrimaryText
    val borderColor = if (selected) BookingFormColors.TealPrimary else BookingFormColors.Border

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

@Composable
private fun BookingSelectorBox(
    text: String,
    placeholder: String,
    showDropdownIcon: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, BookingFormColors.Border, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text.ifBlank { placeholder },
            fontSize = 15.sp,
            color = if (text.isBlank()) BookingFormColors.SecondaryText else BookingFormColors.PrimaryText
        )
        if (showDropdownIcon) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = BookingFormColors.SecondaryText
            )
        }
    }
}

@Composable
private fun DeleteBookingDialog(
    bookingTitle: String,
    bookingDate: String,
    bookingAmount: String,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BookingFormColors.DeleteSoftRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = BookingFormColors.DeleteRed,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Delete this booking?",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = BookingFormColors.PrimaryText
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BookingFormColors.SummaryGrayBg)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bookingTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = BookingFormColors.PrimaryText,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = bookingDate,
                        fontSize = 13.sp,
                        color = BookingFormColors.SecondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Text(
                        text = bookingAmount,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BookingFormColors.PrimaryText
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Deleting this booking will permanently remove it from your trip itinerary.",
                    fontSize = 12.sp,
                    color = BookingFormColors.SecondaryText,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BookingFormColors.PrimaryText),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            color = BookingFormColors.PrimaryText,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Button(
                        onClick = onConfirmDelete,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BookingFormColors.DeleteRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Text(
                            text = "Delete",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BookingFieldLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = BookingFormColors.PrimaryText,
        modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
    )
}

@Composable
private fun BookingOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    prefixText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = BookingFormColors.SecondaryText) },
        prefix = prefixText?.let { { Text(it, color = BookingFormColors.PrimaryText) } },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = BookingFormColors.CardBg,
            unfocusedContainerColor = BookingFormColors.CardBg,
            focusedBorderColor = BookingFormColors.TealPrimary,
            unfocusedBorderColor = BookingFormColors.Border
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
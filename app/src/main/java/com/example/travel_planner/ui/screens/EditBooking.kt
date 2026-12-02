package com.example.travel_planner.ui.screens

import android.widget.Toast
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.travel_planner.data.BookingEntity
import com.example.travel_planner.data.BookingRepository
import kotlinx.coroutines.launch

@Composable
fun EditBookingScreen(
    bookingId: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var existingBooking by remember { mutableStateOf<BookingEntity?>(null) }
    var isLoadingInitial by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }

    LaunchedEffect(bookingId) {
        isLoadingInitial = true
        existingBooking = BookingRepository.getBookingById(bookingId)
        isLoadingInitial = false
    }

    BookingFormScreen(
        screenTitle = "Edit Booking Record",
        primaryButtonLabel = "Save Changes",
        showCategoryToggle = false,
        showDeleteButton = true,
        initialBooking = existingBooking,
        isLoadingInitial = isLoadingInitial,
        isBusy = isBusy,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onDeleteConfirmed = {
            isBusy = true
            coroutineScope.launch {
                val result = BookingRepository.deleteBooking(bookingId)
                isBusy = false
                result.onSuccess {
                    Toast.makeText(context, "Booking deleted.", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to delete booking.")
                }
            }
        },
        onSubmitFlight = { origin, destination, direction, date, depart, arrive, ref, price ->
            isBusy = true
            coroutineScope.launch {
                val result = BookingRepository.updateFlightBooking(
                    bookingId = bookingId,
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
                    Toast.makeText(context, "Changes saved!", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to update flight.")
                }
            }
        },
        onSubmitStay = { hotelName, roomType, guests, checkIn, checkOut, ref, price ->
            isBusy = true
            coroutineScope.launch {
                val result = BookingRepository.updateStayBooking(
                    bookingId = bookingId,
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
                    Toast.makeText(context, "Changes saved!", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to update stay.")
                }
            }
        }
    )
}
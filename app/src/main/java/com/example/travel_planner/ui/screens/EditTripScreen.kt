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
import com.example.travel_planner.data.DashboardRepository
import kotlinx.coroutines.launch

@Composable
fun EditTripScreen(
    tripId: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var isLoadingInitial by remember { mutableStateOf(true) }
    var isBusy by remember { mutableStateOf(false) }

    var initialTitle by remember { mutableStateOf("") }
    var initialLocation by remember { mutableStateOf("") }
    var initialStartDate by remember { mutableStateOf("") }
    var initialEndDate by remember { mutableStateOf("") }
    var initialBudget by remember { mutableStateOf("") }

    LaunchedEffect(tripId) {
        isLoadingInitial = true
        var trip = DashboardRepository.getTripById(tripId)
        if (trip == null && tripId.isNotBlank()) {
            trip = DashboardRepository.loadTrips().firstOrNull { it.id == tripId }
        }
        if (trip != null) {
            initialTitle = trip.title
            initialLocation = trip.location
            initialStartDate = trip.startDate
            initialEndDate = trip.endDate
            initialBudget = if (trip.budgetAmount % 1.0 == 0.0) {
                trip.budgetAmount.toLong().toString()
            } else {
                trip.budgetAmount.toString()
            }
        }
        isLoadingInitial = false
    }

    TripFormScreen(
        screenTitle = "Edit Trip",
        primaryButtonLabel = "Save Changes",
        showDeleteButton = true,
        initialTitle = initialTitle,
        initialLocation = initialLocation,
        initialStartDate = initialStartDate,
        initialEndDate = initialEndDate,
        initialBudget = initialBudget,
        isLoadingInitial = isLoadingInitial,
        isBusy = isBusy,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onDeleteConfirmed = {
            isBusy = true
            coroutineScope.launch {
                val result = DashboardRepository.deleteTrip(tripId)
                isBusy = false
                result.onSuccess {
                    Toast.makeText(context, "Trip deleted.", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to delete trip.")
                }
            }
        },
        onSubmit = { title, location, startDate, endDate, budget ->
            isBusy = true
            coroutineScope.launch {
                val result = DashboardRepository.updateTrip(
                    tripId = tripId,
                    title = title,
                    location = location,
                    startDate = startDate,
                    endDate = endDate,
                    budgetAmount = budget
                )
                isBusy = false
                result.onSuccess {
                    Toast.makeText(context, "Changes saved!", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to update trip.")
                }
            }
        }
    )
}
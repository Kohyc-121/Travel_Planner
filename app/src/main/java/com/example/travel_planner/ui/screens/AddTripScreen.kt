package com.example.travel_planner.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travel_planner.data.DashboardRepository
import com.example.travel_planner.data.TripDateUtils
import kotlinx.coroutines.launch

private object FormColors {
    val ScreenBg = Color(0xFFF1F9F8)
    val InputBg = Color(0xFFFFFFFF)
    val BorderColor = Color(0xFFE1ECEB)
    val PrimaryText = Color(0xFF1A333A)
    val HintText = Color(0xFF7B8E91)
    val TealPrimary = Color(0xFF007B8F)
    val DeleteRed = Color(0xFFE52E2E)
}

@Composable
fun AddTripScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var isSaving by remember { mutableStateOf(false) }

    TripFormScreen(
        screenTitle = "Add Trip",
        primaryButtonLabel = "Save",
        showDeleteButton = false,
        initialTitle = "",
        initialLocation = "",
        initialStartDate = "",
        initialEndDate = "",
        initialBudget = "",
        isLoadingInitial = false,
        isBusy = isSaving,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onDeleteConfirmed = {},
        onSubmit = { title, location, startDate, endDate, budget ->
            isSaving = true
            coroutineScope.launch {
                val result = DashboardRepository.createTrip(
                    title = title,
                    location = location,
                    startDate = startDate,
                    endDate = endDate,
                    budgetAmount = budget
                )
                isSaving = false
                result.onSuccess {
                    Toast.makeText(context, "Trip saved!", Toast.LENGTH_SHORT).show()
                    onNavigateBack()
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to save trip.")
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TripFormScreen(
    screenTitle: String,
    primaryButtonLabel: String,
    showDeleteButton: Boolean,
    initialTitle: String,
    initialLocation: String,
    initialStartDate: String,
    initialEndDate: String,
    initialBudget: String,
    isLoadingInitial: Boolean,
    isBusy: Boolean,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onDeleteConfirmed: () -> Unit,
    onSubmit: (title: String, location: String, startDate: String, endDate: String, budget: Double) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var location by remember(initialLocation) { mutableStateOf(initialLocation) }
    var startDate by remember(initialStartDate) { mutableStateOf(initialStartDate) }
    var endDate by remember(initialEndDate) { mutableStateOf(initialEndDate) }
    var budgetText by remember(initialBudget) { mutableStateOf(initialBudget) }

    var titleError by remember { mutableStateOf<String?>(null) }
    var locationError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }
    var budgetError by remember { mutableStateOf<String?>(null) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = FormColors.ScreenBg,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        if (isLoadingInitial) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = FormColors.TealPrimary)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack, enabled = !isBusy) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = FormColors.PrimaryText,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = screenTitle,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = FormColors.PrimaryText,
                    modifier = Modifier.weight(1f)
                )

                if (showDeleteButton) {
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        enabled = !isBusy
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete trip",
                            tint = FormColors.DeleteRed,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp)
            ) {
                FormLabel("Trip name")
                RoundedFormTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError != null) titleError = null
                    },
                    isError = titleError != null,
                    placeholder = "Enter trip name",
                    enabled = !isBusy
                )
                titleError?.let { msg ->
                    Text(
                        text = msg,
                        color = Color(0xFFE52E2E),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                FormLabel("Destination")
                RoundedFormTextField(
                    value = location,
                    onValueChange = {
                        location = it
                        if (locationError != null) locationError = null
                    },
                    isError = locationError != null,
                    placeholder = "Enter destination",
                    enabled = !isBusy
                )
                locationError?.let { msg ->
                    Text(
                        text = msg,
                        color = Color(0xFFE52E2E),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        FormLabel("Start date")
                        DatePickerSelectorBox(
                            selectedIsoDate = startDate,
                            placeholder = "Select date",
                            enabled = !isBusy,
                            onClick = {
                                showStartPicker = true
                                if (dateError != null) dateError = null
                            }
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        FormLabel("End date")
                        DatePickerSelectorBox(
                            selectedIsoDate = endDate,
                            placeholder = "Select date",
                            enabled = !isBusy,
                            onClick = {
                                showEndPicker = true
                                if (dateError != null) dateError = null
                            }
                        )
                    }
                }
                dateError?.let { msg ->
                    Text(
                        text = msg,
                        color = Color(0xFFE52E2E),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                FormLabel("Budget (RM)")
                RoundedFormTextField(
                    value = budgetText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() || it == '.' }) {
                            budgetText = input
                            if (budgetError != null) budgetError = null
                        }
                    },
                    isError = budgetError != null,
                    placeholder = "Enter total budget",
                    keyboardType = KeyboardType.Decimal,
                    enabled = !isBusy
                )
                budgetError?.let { msg ->
                    Text(
                        text = msg,
                        color = Color(0xFFE52E2E),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }
            }

            Button(
                onClick = {
                    titleError = null
                    locationError = null
                    dateError = null
                    budgetError = null

                    var hasError = false
                    if (title.isBlank()) {
                        titleError = "Trip title is required."
                        hasError = true
                    }
                    if (location.isBlank()) {
                        locationError = "Destination is required."
                        hasError = true
                    }
                    if (startDate.isBlank() || endDate.isBlank()) {
                        dateError = "Both start and end dates are required."
                        hasError = true
                    } else if (endDate < startDate) {
                        dateError = "End date cannot be earlier than start date."
                        hasError = true
                    }

                    val parsedBudget = if (budgetText.isBlank()) 0.0 else budgetText.replace(",", "").toDoubleOrNull()
                    if (parsedBudget == null || parsedBudget < 0.0) {
                        budgetError = "Budget must be a valid positive number."
                        hasError = true
                    }

                    if (hasError) return@Button

                    onSubmit(title.trim(), location.trim(), startDate, endDate, parsedBudget!!)
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FormColors.TealPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = primaryButtonLabel,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onNavigateBack,
                enabled = !isBusy,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = FormColors.TealPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "Cancel",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showStartPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = TripDateUtils.isoDateToMillis(startDate)
        )
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            startDate = TripDateUtils.millisToIsoDate(millis)
                            if (endDate.isNotBlank() && endDate < startDate) {
                                endDate = startDate
                            }
                        }
                        showStartPicker = false
                    }
                ) {
                    Text("OK", color = FormColors.TealPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showEndPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = TripDateUtils.isoDateToMillis(endDate)
                ?: TripDateUtils.isoDateToMillis(startDate)
        )
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            endDate = TripDateUtils.millisToIsoDate(millis)
                        }
                        showEndPicker = false
                    }
                ) {
                    Text("OK", color = FormColors.TealPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Trip") },
            text = { Text("Are you sure you want to delete \"$title\"? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteConfirmed()
                    }
                ) {
                    Text("Delete", color = FormColors.DeleteRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = FormColors.PrimaryText,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun RoundedFormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    isError: Boolean = false,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = FormColors.HintText) },
        singleLine = true,
        isError = isError,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = FormColors.InputBg,
            unfocusedContainerColor = FormColors.InputBg,
            disabledContainerColor = FormColors.InputBg,
            focusedBorderColor = FormColors.TealPrimary,
            unfocusedBorderColor = FormColors.BorderColor,
            errorBorderColor = Color(0xFFE52E2E)
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun DatePickerSelectorBox(
    selectedIsoDate: String,
    placeholder: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(FormColors.InputBg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (selectedIsoDate.isBlank()) placeholder else TripDateUtils.formatDisplayDate(selectedIsoDate),
            fontSize = 14.sp,
            color = if (selectedIsoDate.isBlank()) FormColors.HintText else FormColors.PrimaryText
        )
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = "Choose date",
            tint = FormColors.TealPrimary
        )
    }
}
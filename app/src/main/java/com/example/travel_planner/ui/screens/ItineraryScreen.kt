package com.example.travel_planner.ui.screens

import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DirectionsBoat
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.travel_planner.data.ActivityIconType
import com.example.travel_planner.data.DashboardRepository
import com.example.travel_planner.data.ItineraryActivity
import com.example.travel_planner.data.ItineraryRepository
import com.example.travel_planner.data.TripDateUtils
import com.example.travel_planner.data.TripEntity
import com.example.travel_planner.data.activityIconOptions
import com.example.travel_planner.data.iconOptionByKey
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// ─── Colour tokens (match app theme) ─────────────────────────────────────────
private val ScreenBg      = Color(0xFFF3FAFC)
private val TealPrimary   = Color(0xFF007E94)
private val TealLightBg   = Color(0xFFD4EFF2)
private val TextDark      = Color(0xFF1B3B48)
private val TextMuted     = Color(0xFF8C98A4)
private val CardBg        = Color.White
private val FieldBorder   = Color(0xFFDCE6EB)

// ─── Icon mapper ─────────────────────────────────────────────────────────────
fun activityIcon(type: ActivityIconType): ImageVector = when (type) {
    ActivityIconType.FLIGHT   -> Icons.Default.Flight
    ActivityIconType.HOTEL    -> Icons.Outlined.Hotel
    ActivityIconType.FOOD     -> Icons.Outlined.Restaurant
    ActivityIconType.CAMERA   -> Icons.Outlined.PhotoCamera
    ActivityIconType.CAR      -> Icons.Outlined.DirectionsCar
    ActivityIconType.BUS      -> Icons.Outlined.DirectionsBus
    ActivityIconType.TRAIN    -> Icons.Outlined.Train
    ActivityIconType.BOAT     -> Icons.Outlined.DirectionsBoat
    ActivityIconType.HIKING   -> Icons.Outlined.Terrain
    ActivityIconType.SHOPPING -> Icons.Outlined.ShoppingBag
    ActivityIconType.MUSEUM   -> Icons.Outlined.AccountBalance
    ActivityIconType.BEACH    -> Icons.Outlined.BeachAccess
    ActivityIconType.TICKET   -> Icons.Outlined.ConfirmationNumber
    ActivityIconType.MAP      -> Icons.Outlined.Map
    ActivityIconType.STAR     -> Icons.Outlined.Star
    ActivityIconType.MEDICAL  -> Icons.Outlined.LocalHospital
    ActivityIconType.COFFEE   -> Icons.Outlined.LocalCafe
    ActivityIconType.WALK     -> Icons.AutoMirrored.Outlined.DirectionsWalk
}

// ─── Screen ──────────────────────────────────────────────────────────────────
@Composable
fun ItineraryScreen(
    tripId: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var trip       by remember { mutableStateOf<TripEntity?>(null) }
    var activities by remember { mutableStateOf<List<ItineraryActivity>>(emptyList()) }
    var isLoading  by remember { mutableStateOf(true) }

    // Dialog states
    var showAddDialog      by remember { mutableStateOf(false) }
    var editingActivity    by remember { mutableStateOf<ItineraryActivity?>(null) }
    var activityToDelete   by remember { mutableStateOf<ItineraryActivity?>(null) }
    var isDeletingActivity by remember { mutableStateOf(false) }

    // Determine the set of day dates from the trip
    val tripDays: List<String> = remember(trip) {
        val t = trip ?: return@remember emptyList()
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val start = sdf.parse(t.startDate) ?: return@remember emptyList()
            val end   = sdf.parse(t.endDate)   ?: return@remember emptyList()
            val cal = Calendar.getInstance().apply { time = start }
            val days = mutableListOf<String>()
            while (!cal.time.after(end)) {
                days.add(sdf.format(cal.time))
                cal.add(Calendar.DAY_OF_MONTH, 1)
            }
            days
        } catch (_: Exception) { emptyList() }
    }

    // Selected day filter ("" = All)
    var selectedDay by remember { mutableStateOf("") }

    LaunchedEffect(tripId) {
        isLoading = true
        trip = DashboardRepository.getTripById(tripId)
        activities = ItineraryRepository.loadActivities(tripId)
        isLoading = false
    }

    // Filter activities by selected day
    val displayedActivities = remember(activities, selectedDay) {
        if (selectedDay.isEmpty()) activities else activities.filter { it.date == selectedDay }
    }

    // Group by date for section headers
    val grouped: Map<String, List<ItineraryActivity>> = remember(displayedActivities) {
        displayedActivities.groupBy { it.date }
            .toSortedMap()
    }

    val tripLocation  = trip?.location ?: ""
    val tripDateRange = if (trip != null) TripDateUtils.formatDateRange(trip!!.startDate, trip!!.endDate) else ""

    Scaffold(
        containerColor = ScreenBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextDark)
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Button(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add Activity", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 24.dp)
        ) {
            // Title
            Text("Itinerary", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(Modifier.height(4.dp))
            if (tripLocation.isNotEmpty()) {
                Text(
                    text = "$tripLocation  ·  $tripDateRange",
                    fontSize = 14.sp, color = TextMuted
                )
            }
            Spacer(Modifier.height(16.dp))

            // Day filter chips
            if (tripDays.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    item {
                        DayChip(label = "All", isSelected = selectedDay.isEmpty()) {
                            selectedDay = ""
                        }
                    }
                    items(tripDays.indices.toList()) { idx ->
                        DayChip(
                            label = "Day ${idx + 1}",
                            isSelected = selectedDay == tripDays[idx]
                        ) {
                            selectedDay = tripDays[idx]
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Activity list
            if (isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TealPrimary)
                }
            } else if (grouped.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No activities yet. Tap + Add Activity!", color = TextMuted, fontSize = 15.sp)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    grouped.entries.forEachIndexed { groupIdx, (date, dayActivities) ->
                        // Section header: "Day X · DD MMM"
                        item(key = "header_$date") {
                            val dayIdx = tripDays.indexOf(date)
                            val dayLabel = if (dayIdx >= 0) "Day ${dayIdx + 1}" else ""
                            val dateLabel = formatDayHeader(date)
                            Text(
                                text = if (dayLabel.isNotEmpty()) "$dayLabel · $dateLabel" else dateLabel,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark,
                                modifier = Modifier.padding(top = if (groupIdx == 0) 0.dp else 20.dp, bottom = 10.dp)
                            )
                        }
                        items(dayActivities, key = { it.id }) { activity ->
                            ActivityCard(
                                activity = activity,
                                tripStartDate = trip?.startDate.orEmpty(),
                                tripEndDate = trip?.endDate.orEmpty(),
                                onEdit   = { editingActivity = activity },
                                onDelete = { activityToDelete = activity }
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }

    // ── Add Dialog ────────────────────────────────────────────────────────────
    if (showAddDialog) {
        ActivityDialog(
            title           = "Add Activity",
            confirmText     = "Add",
            tripDays        = tripDays,
            tripStartDate   = trip?.startDate.orEmpty(),
            tripEndDate     = trip?.endDate.orEmpty(),
            initialDate     = if (selectedDay.isNotEmpty()) selectedDay else tripDays.firstOrNull() ?: "",
            initialTime     = "",
            initialPlace    = "",
            initialNotes    = "",
            initialIconKey  = "flight",
            onDismiss       = { showAddDialog = false },
            onConfirm       = { date, time, place, notes, iconKey ->
                showAddDialog = false
                scope.launch {
                    val created = ItineraryRepository.addActivity(tripId, date, time, place, notes, iconKey)
                    if (created != null) {
                        activities = (activities + created).sortedWith(
                            compareBy({ it.date }, { it.time })
                        )
                    }
                }
            }
        )
    }

    // ── Edit Dialog ───────────────────────────────────────────────────────────
    editingActivity?.let { act ->
        ActivityDialog(
            title           = "Edit Activity",
            confirmText     = "Update",
            tripDays        = tripDays,
            tripStartDate   = trip?.startDate.orEmpty(),
            tripEndDate     = trip?.endDate.orEmpty(),
            initialDate     = act.date,
            initialTime     = act.time,
            initialPlace    = act.place,
            initialNotes    = act.notes,
            initialIconKey  = act.iconKey,
            onDismiss       = { editingActivity = null },
            onConfirm       = { date, time, place, notes, iconKey ->
                activities = activities.map {
                    if (it.id == act.id) it.copy(date = date, time = time, place = place, notes = notes, iconKey = iconKey) else it
                }.sortedWith(compareBy({ it.date }, { it.time }))
                editingActivity = null
                scope.launch {
                    ItineraryRepository.updateActivity(act.id, date, time, place, notes, iconKey)
                }
            }
        )
    }

    // ── Delete Confirmation Dialog ────────────────────────────────────────────
    activityToDelete?.let { act ->
        ActivityDeleteConfirmationDialog(
            activityPlace = act.place,
            isDeleting = isDeletingActivity,
            onDismiss = { if (!isDeletingActivity) activityToDelete = null },
            onConfirmDelete = {
                isDeletingActivity = true
                scope.launch {
                    val targetId = act.id
                    ItineraryRepository.deleteActivity(targetId)
                    isDeletingActivity = false
                    activityToDelete = null
                    activities = activities.filter { it.id != targetId }
                    Toast.makeText(context, "Activity deleted", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

// ─── Day filter chip ─────────────────────────────────────────────────────────
@Composable
private fun DayChip(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .height(38.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color  = if (isSelected) TealPrimary else CardBg,
        border = if (!isSelected) ButtonDefaults.outlinedButtonBorder(true) else null
    ) {
        Box(Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
            Text(
                text       = label,
                fontSize   = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color      = if (isSelected) Color.White else TextDark
            )
        }
    }
}

// ─── Activity card ────────────────────────────────────────────────────────────
@Composable
private fun ActivityCard(
    activity: ItineraryActivity,
    tripStartDate: String = "",
    tripEndDate: String = "",
    onEdit:   () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val iconOpt = iconOptionByKey(activity.iconKey)
    val isOutOfRange = tripStartDate.isNotBlank() && tripEndDate.isNotBlank() &&
            (activity.date < tripStartDate || activity.date > tripEndDate)

    Surface(
        modifier       = Modifier.fillMaxWidth().clickable { onEdit() },
        shape          = RoundedCornerShape(18.dp),
        color          = CardBg,
        shadowElevation = 0.5.dp
    ) {
        Row(
            modifier          = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Icon bubble
            Box(
                modifier           = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TealLightBg),
                contentAlignment   = Alignment.Center
            ) {
                Icon(
                    imageVector     = activityIcon(iconOpt.iconType),
                    contentDescription = iconOpt.label,
                    tint            = TealPrimary,
                    modifier        = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Notes as subtitle label (small caps style)
                if (activity.notes.isNotBlank()) {
                    Text(
                        text       = activity.notes.uppercase(),
                        fontSize   = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color      = TextMuted,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(Modifier.height(2.dp))
                }
                // Place as main title
                Text(
                    text       = activity.place,
                    fontSize   = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color      = TextDark
                )
                // Time
                if (activity.time.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(text = activity.time, fontSize = 13.sp, color = TextMuted)
                }
                if (isOutOfRange) {
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        color = Color(0xFFFFF3CD),
                        border = BorderStroke(1.dp, Color(0xFFFFC107)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "⚠️ Out of trip dates (${activity.date})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF856404),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // 3-dot menu
            Box {
                IconButton(
                    onClick  = { menuExpanded = true },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector        = Icons.Default.MoreHoriz,
                        contentDescription = "Options",
                        tint               = TextMuted,
                        modifier           = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded          = menuExpanded,
                    onDismissRequest  = { menuExpanded = false },
                    modifier          = Modifier.background(Color.White)
                ) {
                    DropdownMenuItem(
                        text    = { Text("Delete", color = Color(0xFFD32F2F), fontWeight = FontWeight.Medium) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}

// ─── Delete Confirmation Dialog ──────────────────────────────────────────────
@Composable
private fun ActivityDeleteConfirmationDialog(
    activityPlace: String,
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
                            .background(Color(0xFFFDE8E8))
                            .border(1.dp, Color(0xFFE52E2E).copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = Color(0xFFE52E2E),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "Delete Activity?",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF3F4F6),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = activityPlace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextDark,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Are you sure you want to delete this activity from your itinerary?",
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = TextMuted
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
                        border = BorderStroke(1.dp, FieldBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextDark
                        )
                    }

                    Button(
                        onClick = onConfirmDelete,
                        enabled = !isDeleting,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE52E2E),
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

// ─── Add / Edit dialog ────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActivityDialog(
    title:          String,
    confirmText:    String,
    tripDays:       List<String>,
    tripStartDate:  String = "",
    tripEndDate:    String = "",
    initialDate:    String,
    initialTime:    String,
    initialPlace:   String,
    initialNotes:   String,
    initialIconKey: String,
    onDismiss:      () -> Unit,
    onConfirm:      (date: String, time: String, place: String, notes: String, iconKey: String) -> Unit
) {
    val context = LocalContext.current
    var selectedDate by remember { mutableStateOf(initialDate) }
    var time         by remember { mutableStateOf(initialTime) }
    var place        by remember { mutableStateOf(initialPlace) }
    var notes        by remember { mutableStateOf(initialNotes) }
    var selectedIcon by remember { mutableStateOf(initialIconKey) }

    var dateExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape  = RoundedCornerShape(24.dp),
            color  = Color.White,
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header
                Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(Modifier.height(4.dp))

                // ── Date dropdown ─────────────────────────────────────────
                Text("Date", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(Modifier.height(4.dp))
                ExposedDropdownMenuBox(
                    expanded        = dateExpanded,
                    onExpandedChange = { dateExpanded = it }
                ) {
                    OutlinedTextField(
                        value           = if (selectedDate.isNotEmpty()) formatDayHeader(selectedDate) else "",
                        onValueChange   = {},
                        readOnly        = true,
                        trailingIcon    = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dateExpanded) },
                        modifier        = Modifier.fillMaxWidth().menuAnchor(),
                        shape           = RoundedCornerShape(14.dp),
                        colors          = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor   = TealPrimary,
                            unfocusedBorderColor = FieldBorder,
                            focusedContainerColor   = Color.White,
                            unfocusedContainerColor = Color.White
                        )
                    )
                    ExposedDropdownMenu(
                        expanded        = dateExpanded,
                        onDismissRequest = { dateExpanded = false }
                    ) {
                        tripDays.forEachIndexed { idx, date ->
                            DropdownMenuItem(
                                text    = { Text("Day ${idx + 1} · ${formatDayHeader(date)}") },
                                onClick = { selectedDate = date; dateExpanded = false }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                // ── Time ─────────────────────────────────────────────────
                Text("Time", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value           = time,
                    onValueChange   = { time = it },
                    placeholder     = { Text("Select time (e.g. 09:30)", color = TextMuted) },
                    singleLine      = true,
                    trailingIcon    = {
                        IconButton(onClick = {
                            openTimePicker(context, time) { selectedTime ->
                                time = selectedTime
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Outlined.AccessTime,
                                contentDescription = "Select time",
                                tint = TealPrimary
                            )
                        }
                    },
                    modifier        = Modifier
                        .fillMaxWidth()
                        .clickable {
                            openTimePicker(context, time) { selectedTime ->
                                time = selectedTime
                            }
                        },
                    shape           = RoundedCornerShape(14.dp),
                    colors          = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor      = TealPrimary,
                        unfocusedBorderColor    = FieldBorder,
                        focusedContainerColor   = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )

                Spacer(Modifier.height(4.dp))

                // ── Place ─────────────────────────────────────────────────
                Text("Place", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value           = place,
                    onValueChange   = { place = it },
                    placeholder     = { Text("Enter activity or location", color = TextMuted) },
                    singleLine      = true,
                    modifier        = Modifier.fillMaxWidth(),
                    shape           = RoundedCornerShape(14.dp),
                    colors          = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor      = TealPrimary,
                        unfocusedBorderColor    = FieldBorder,
                        focusedContainerColor   = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )

                Spacer(Modifier.height(4.dp))

                // ── Notes ─────────────────────────────────────────────────
                Text("Notes", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value           = notes,
                    onValueChange   = { notes = it },
                    placeholder     = { Text("Enter notes (optional)", color = TextMuted) },
                    modifier        = Modifier.fillMaxWidth().height(90.dp),
                    shape           = RoundedCornerShape(14.dp),
                    colors          = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor      = TealPrimary,
                        unfocusedBorderColor    = FieldBorder,
                        focusedContainerColor   = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )

                Spacer(Modifier.height(4.dp))

                // ── Icon picker ───────────────────────────────────────────
                Text("Icon", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(Modifier.height(8.dp))
                IconPickerGrid(
                    selectedKey = selectedIcon,
                    onSelect    = { selectedIcon = it }
                )

                Spacer(Modifier.height(6.dp))

                // ── Confirm button ────────────────────────────────────────
                Button(
                    onClick = {
                        when {
                            selectedDate.isBlank() -> {
                                Toast.makeText(context, "Please select a date for the activity.", Toast.LENGTH_SHORT).show()
                            }
                            tripStartDate.isNotBlank() && tripEndDate.isNotBlank() && (selectedDate < tripStartDate || selectedDate > tripEndDate) -> {
                                Toast.makeText(context, "Activity date ($selectedDate) is outside trip date range ($tripStartDate to $tripEndDate).", Toast.LENGTH_LONG).show()
                            }
                            place.isBlank() -> {
                                Toast.makeText(context, "Please enter the place or activity name.", Toast.LENGTH_SHORT).show()
                            }
                            else -> {
                                onConfirm(selectedDate, time.trim(), place.trim(), notes.trim(), selectedIcon)
                            }
                        }
                    },
                    shape   = RoundedCornerShape(30.dp),
                    colors  = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(confirmText, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text     = "cancel",
                    color    = TextDark,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable(onClick = onDismiss)
                        .padding(8.dp)
                )
            }
        }
    }
}

private fun formatDayHeader(isoDate: String): String {
    if (isoDate.isBlank()) return ""
    val clean = isoDate.trim().take(10)
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val formatter = SimpleDateFormat("EEE, d MMM", Locale.US)
        val date = parser.parse(clean)
        if (date != null) formatter.format(date) else clean
    }.getOrDefault(clean)
}

private fun openTimePicker(
    context: android.content.Context,
    currentTime: String,
    onTimeSelected: (String) -> Unit
) {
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

// ─── Icon picker grid ─────────────────────────────────────────────────────────
@Composable
private fun IconPickerGrid(
    selectedKey: String,
    onSelect:    (String) -> Unit
) {
    val rows = activityIconOptions.chunked(5)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowIcons ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowIcons.forEach { opt ->
                    val isSelected = opt.key == selectedKey
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) TealPrimary else TealLightBg.copy(alpha = 0.5f))
                            .border(
                                width = if (isSelected) 0.dp else 1.dp,
                                color = if (isSelected) Color.Transparent else FieldBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelect(opt.key) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = activityIcon(opt.iconType),
                            contentDescription = opt.label,
                            tint = if (isSelected) Color.White else TealPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
package com.example.travel_planner.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.travel_planner.data.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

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
    val scope = rememberCoroutineScope()

    var trip       by remember { mutableStateOf<TripEntity?>(null) }
    var activities by remember { mutableStateOf<List<ItineraryActivity>>(emptyList()) }
    var isLoading  by remember { mutableStateOf(true) }

    // Dialog states
    var showAddDialog    by remember { mutableStateOf(false) }
    var editingActivity  by remember { mutableStateOf<ItineraryActivity?>(null) }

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
                                onEdit   = { editingActivity = activity },
                                onDelete = {
                                    activities = activities.filter { it.id != activity.id }
                                    scope.launch { ItineraryRepository.deleteActivity(activity.id) }
                                }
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
    onEdit:   () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val iconOpt = iconOptionByKey(activity.iconKey)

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
                        text    = { Text("Delete", color = Color(0xFFD32F2F),   fontWeight = FontWeight.Medium) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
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
                    placeholder     = { Text("Select or enter time", color = TextMuted) },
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
                            imageVector        = activityIcon(opt.iconType),
                            contentDescription = opt.label,
                            tint               = if (isSelected) Color.White else TealPrimary,
                            modifier           = Modifier.size(22.dp)
                        )
                    }
                }
                // fill remainder of last row
                repeat(5 - rowIcons.size) { Spacer(Modifier.size(50.dp)) }
            }
        }
    }

    // Legend below grid
    Spacer(Modifier.height(6.dp))
    Text(
        text     = activityIconOptions.find { it.key == selectedKey }?.label ?: "",
        fontSize = 12.sp,
        color    = TealPrimary,
        fontWeight = FontWeight.Medium
    )
}

// ─── Helpers ─────────────────────────────────────────────────────────────────
private fun formatDayHeader(dateStr: String): String {
    return try {
        val sdf  = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val date = sdf.parse(dateStr) ?: return dateStr
        SimpleDateFormat("d MMM", Locale.getDefault()).format(date)
    } catch (_: Exception) { dateStr }
}

package com.example.travel_planner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.travel_planner.data.DashboardRepository
import com.example.travel_planner.data.TripDateUtils
import com.example.travel_planner.data.TripEntity
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

private object TripColors {
    val ScreenBg = Color(0xFFF1F9F8)
    val CardBg = Color(0xFFFFFFFF)
    val PrimaryText = Color(0xFF1A333A)
    val SecondaryText = Color(0xFF667C80)
    val TealPrimary = Color(0xFF007B8F)
    val SoftTealBg = Color(0xFFD7F0F2)
    val SoftTealText = Color(0xFF28747E)
    val CountdownRed = Color(0xFFE04848)
    val LightPill = Color(0xFFE9ECEF)
}

@Composable
fun TripScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAddTrip: () -> Unit,
    onNavigateToEditTrip: (String) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var trips by remember { mutableStateOf<List<TripEntity>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    val now = remember { Calendar.getInstance() }
    var displayedYear by remember { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(now.get(Calendar.MONTH)) } // 0-indexed
    var hasSyncedInitialMonth by remember { mutableStateOf(false) }

    fun refreshTrips() {
        coroutineScope.launch {
            isLoading = true
            val loaded = DashboardRepository.loadTrips()
            trips = loaded
            // Jump calendar to the first upcoming/ongoing trip's start month on initial load
            if (!hasSyncedInitialMonth && loaded.isNotEmpty()) {
                val firstParts = loaded.first().startDate.split("-")
                if (firstParts.size == 3) {
                    firstParts[0].toIntOrNull()?.let { displayedYear = it }
                    firstParts[1].toIntOrNull()?.let { displayedMonth = (it - 1).coerceIn(0, 11) }
                }
                hasSyncedInitialMonth = true
            }
            isLoading = false
        }
    }

    // Reload every time user returns from AddTrip or EditTrip
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTrips()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = TripColors.ScreenBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Header: "<  Trip"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = TripColors.PrimaryText,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Trip",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TripColors.PrimaryText
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Calendar Card marking all trip dates from startDate-endDate
            TripCalendarCard(
                year = displayedYear,
                month = displayedMonth,
                trips = trips,
                onPreviousMonth = {
                    if (displayedMonth == 0) {
                        displayedMonth = 11
                        displayedYear--
                    } else {
                        displayedMonth--
                    }
                },
                onNextMonth = {
                    if (displayedMonth == 11) {
                        displayedMonth = 0
                        displayedYear++
                    } else {
                        displayedMonth++
                    }
                }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Trip List from Supabase
            Box(modifier = Modifier.weight(1f)) {
                when {
                    isLoading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = TripColors.TealPrimary
                        )
                    }
                    trips.isEmpty() -> {
                        Text(
                            text = "No trips yet. Tap \"+ Add Trip\" below to plan your first trip!",
                            color = TripColors.SecondaryText,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 24.dp)
                        )
                    }
                    else -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(trips, key = { it.id }) { trip ->
                                TripItemCard(
                                    trip = trip,
                                    onClick = { onNavigateToEditTrip(trip.id) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // "+ Add Trip" Button
            Button(
                onClick = onNavigateToAddTrip,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TripColors.TealPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Add Trip",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun TripCalendarCard(
    year: Int,
    month: Int,
    trips: List<TripEntity>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val monthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val dayHeaders = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")

    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0..6
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

    val today = Calendar.getInstance()
    val isCurrentMonth = today.get(Calendar.YEAR) == year && today.get(Calendar.MONTH) == month
    val todayDay = today.get(Calendar.DAY_OF_MONTH)

    // Precompute highlighted date ranges in UTC millis
    val tripRanges = remember(trips) {
        trips.mapNotNull { trip ->
            val s = TripDateUtils.isoDateToMillis(trip.startDate)
            val e = TripDateUtils.isoDateToMillis(trip.endDate)
            if (s != null && e != null) s..e else null
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = TripColors.CardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Month + arrows
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${monthNames[month]} $year",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TripColors.PrimaryText
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPreviousMonth, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            tint = TripColors.SecondaryText
                        )
                    }
                    IconButton(onClick = onNextMonth, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next month",
                            tint = TripColors.SecondaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Weekday header
            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { dayName ->
                    Text(
                        text = dayName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TripColors.PrimaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Calendar Grid (up to 6 weeks)
            val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7
            val rows = totalCells / 7

            for (row in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNum = cellIndex - firstDayOffset + 1

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (dayNum in 1..daysInMonth) {
                                val cellIso = String.format(
                                    Locale.US,
                                    "%04d-%02d-%02d",
                                    year,
                                    month + 1,
                                    dayNum
                                )
                                val cellMillis = TripDateUtils.isoDateToMillis(cellIso)
                                val isTripDay = cellMillis != null && tripRanges.any { cellMillis in it }
                                val isToday = isCurrentMonth && dayNum == todayDay

                                val bgColor = when {
                                    isTripDay -> TripColors.TealPrimary
                                    isToday -> TripColors.SoftTealBg
                                    else -> Color.Transparent
                                }
                                val textColor = when {
                                    isTripDay -> Color.White
                                    isToday -> TripColors.TealPrimary
                                    else -> TripColors.PrimaryText
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(bgColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        fontSize = 14.sp,
                                        fontWeight = if (isTripDay || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = textColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom legend row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Marked Trips",
                    fontSize = 13.sp,
                    color = TripColors.SecondaryText
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(TripColors.LightPill)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${trips.size} saved",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TripColors.PrimaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun TripItemCard(
    trip: TripEntity,
    onClick: () -> Unit
) {
    val formattedBudget = NumberFormat.getNumberInstance(Locale.US).format(trip.budgetAmount.toLong())
    val countdown = TripDateUtils.countdownText(trip.startDate, trip.endDate)
    val dateRange = TripDateUtils.formatDateRange(trip.startDate, trip.endDate)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = TripColors.CardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = trip.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TripColors.PrimaryText
                )

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(TripColors.SoftTealBg)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = trip.status,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TripColors.SoftTealText
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(onClick = onClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Edit trip",
                        tint = TripColors.PrimaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "${trip.location} · $dateRange",
                fontSize = 13.sp,
                color = TripColors.SecondaryText
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = countdown,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = TripColors.CountdownRed
                )

                Text(
                    text = "Budget ${trip.currencySymbol}$formattedBudget",
                    fontSize = 12.sp,
                    color = TripColors.SecondaryText
                )
            }
        }
    }
}
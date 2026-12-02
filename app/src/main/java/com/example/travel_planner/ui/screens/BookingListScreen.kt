package com.example.travel_planner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travel_planner.data.BookingRepository
import com.example.travel_planner.data.TripBookingSummary
import com.example.travel_planner.data.TripDateUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ScreenBackground = Color(0xFFF3FAFC)
private val TextDark = Color(0xFF1B3B48)
private val TextMuted = Color(0xFF8C98A4)
private val CardBackground = Color.White
private val TealLightBg = Color(0xFFD4EFF2)
private val TealIconTint = Color(0xFF007E94)

@Composable
fun BookingListScreen(
    onNavigateBack: () -> Unit,
    onNavigateToTripBookings: (String) -> Unit
) {
    var tripsBookings by remember { mutableStateOf<List<TripBookingSummary>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        isLoading = true
        tripsBookings = BookingRepository.loadTripsBookingSummaries()
        isLoading = false
    }

    Scaffold(
        containerColor = ScreenBackground,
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
                        tint = TextDark,
                        modifier = Modifier.size(24.dp)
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
            // Screen Title
            Text(
                text = "Bookings",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = TealIconTint)
                }
            } else if (tripsBookings.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No trips found. Create a trip first!",
                        color = TextMuted,
                        fontSize = 15.sp
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(tripsBookings) { item ->
                        BookingTripCard(
                            summary = item,
                            onClick = { onNavigateToTripBookings(item.trip.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookingTripCard(
    summary: TripBookingSummary,
    onClick: () -> Unit
) {
    val dateRange = TripDateUtils.formatDateRange(summary.trip.startDate, summary.trip.endDate)

    // Determine if trip is in the past (endDate < today)
    val isPastTrip = remember(summary.trip.endDate) {
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val endDate = sdf.parse(summary.trip.endDate)
            endDate != null && endDate.before(Date())
        } catch (e: Exception) {
            false
        }
    }

    // Icon/text colours: future = teal (active), past = greyed out
    val iconBgColor   = if (isPastTrip) Color(0xFFEBEBEB) else TealLightBg
    val iconTintColor = if (isPastTrip) Color(0xFF7A7A7A) else TealIconTint
    val titleColor    = if (isPastTrip) TextMuted       else TextDark
    val chevronColor  = if (isPastTrip) Color(0xFFBBBBBB) else TextMuted

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = CardBackground,
        shadowElevation = 0.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // Ticket / Booking Icon in soft rounded container
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ConfirmationNumber,
                        contentDescription = "Bookings",
                        tint = iconTintColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Title row: "Bookings Penang  ·  Apr 12–17"
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bookings",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${summary.trip.location}  ·  $dateRange",
                        fontSize = 15.sp,
                        color = TextMuted,
                        fontWeight = FontWeight.Normal
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Reservations count subtitle
                val subtitleText = when (summary.totalReservations) {
                    0 -> "0 reservations"
                    1 -> "1 reservation (${if (summary.flightsCount == 1) "1 flight" else "1 stay"})"
                    else -> "${summary.totalReservations} reservations · ${summary.flightsCount} flights, ${summary.staysCount} stays"
                }

                Text(
                    text = subtitleText,
                    fontSize = 13.sp,
                    color = TextMuted
                )
            }

            // Right Chevron Arrow
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open",
                tint = chevronColor,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
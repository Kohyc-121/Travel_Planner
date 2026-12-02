package com.example.travel_planner.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travel_planner.data.ChipTone
import com.example.travel_planner.data.DashboardRepository
import com.example.travel_planner.data.DashboardUiState
import com.example.travel_planner.data.PlannerCategory
import com.example.travel_planner.data.PlannerMenuItem
import com.example.travel_planner.data.SupabaseProvider
import com.example.travel_planner.data.TripStatusBadge
import com.example.travel_planner.data.TripSummary
import com.example.travel_planner.data.buildPlannerItems
import com.example.travel_planner.navigation.AppDestination
import com.example.travel_planner.ui.theme.Travel_PlannerTheme
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

private object DashboardColors {
    val ScreenBackground = Color(0xFFF1F9F8)
    val CardBackground = Color(0xFFFFFFFF)
    val PrimaryText = Color(0xFF1A333A)
    val SecondaryText = Color(0xFF667C80)
    val AvatarCircle = Color(0xFFDCE9E9)

    val InfoContainer = Color(0xFFDDF3F5)
    val InfoTint = Color(0xFF147D89)

    val WarningContainer = Color(0xFFFAECD8)
    val WarningTint = Color(0xFFA36A1B)

    val ChipWarningBg = Color(0xFFF6E3AE)
    val ChipWarningText = Color(0xFF8E6418)
    val ChipInfoBg = Color(0xFFD7F0F2)
    val ChipInfoText = Color(0xFF28747E)
}

@Composable
fun DashboardScreen(
    onSignOut: () -> Unit,
    onNavigateToDestination: (AppDestination) -> Unit,
    onNavigateBack: () -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    var uiState by remember { mutableStateOf(DashboardUiState(isLoading = true)) }

    LaunchedEffect(Unit) {
        uiState = DashboardRepository.loadDashboardData()
    }

    DashboardContent(
        uiState = uiState,
        onSignOut = {
            coroutineScope.launch {
                try {
                    SupabaseProvider.client.auth.signOut()
                } catch (_: Exception) {
                }
                onSignOut()
            }
        },
        onTripCardClick = { onNavigateToDestination(AppDestination.Trip) },
        onPlannerItemClick = { item -> onNavigateToDestination(item.destination) }
    )
}

@Composable
private fun DashboardContent(
    uiState: DashboardUiState,
    onSignOut: () -> Unit,
    onTripCardClick: () -> Unit,
    onPlannerItemClick: (PlannerMenuItem) -> Unit
) {
    var showProfileMenu by remember { mutableStateOf(false) }

    val trips = uiState.trips.ifEmpty { listOf(TripSummary()) }
    val pagerState = rememberPagerState(pageCount = { trips.size })

    val currentTrip = trips.getOrElse(pagerState.currentPage) { trips.first() }
    val currentPlannerItems = remember(currentTrip) { buildPlannerItems(currentTrip) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DashboardColors.ScreenBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(vertical = 12.dp)
        ) {
            // Top bar: profile avatar aligned to the right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(DashboardColors.AvatarCircle)
                            .clickable { showProfileMenu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "Profile",
                            tint = DashboardColors.SecondaryText,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showProfileMenu,
                        onDismissRequest = { showProfileMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Signed in as ${uiState.username}") },
                            onClick = { showProfileMenu = false },
                            enabled = false
                        )
                        DropdownMenuItem(
                            text = { Text("Log Out") },
                            onClick = {
                                showProfileMenu = false
                                onSignOut()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Greeting header
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = "Hello , ${uiState.username}!",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = DashboardColors.PrimaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Where to go next?",
                    fontSize = 14.sp,
                    color = DashboardColors.SecondaryText
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Swipeable Cloud Trip Cards Carousel
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 20.dp),
                pageSpacing = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                TripSummaryCard(
                    trip = trips[page],
                    onClick = onTripCardClick
                )
            }

            // Animated page indicator dots when multiple trips exist
            if (trips.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(trips.size) { index ->
                        val isSelected = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (isSelected) 16.dp else 6.dp,
                            label = "dotWidth"
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(6.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) DashboardColors.PrimaryText
                                    else DashboardColors.SecondaryText.copy(alpha = 0.35f)
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Your Trip Planner section (updates dynamically per swiped trip)
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = "Your Trip Planner",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = DashboardColors.PrimaryText
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    currentPlannerItems.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { item ->
                                PlannerFeatureCard(
                                    item = item,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onPlannerItemClick(item) }
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "A little structure. A lot of freedom.",
                fontSize = 12.sp,
                color = DashboardColors.SecondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripSummaryCard(
    trip: TripSummary,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DashboardColors.CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(DashboardColors.InfoContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Luggage,
                        contentDescription = null,
                        tint = DashboardColors.InfoTint,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = trip.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = DashboardColors.PrimaryText,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${trip.location} · ${trip.dateRange}",
                fontSize = 13.sp,
                color = DashboardColors.SecondaryText,
                modifier = Modifier.padding(start = 18.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                trip.statusBadges().forEach { badge ->
                    StatusChip(badge = badge)
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@Composable
private fun StatusChip(badge: TripStatusBadge) {
    val bgColor = when (badge.tone) {
        ChipTone.INFO -> DashboardColors.ChipInfoBg
        ChipTone.WARNING -> DashboardColors.ChipWarningBg
    }
    val textColor = when (badge.tone) {
        ChipTone.INFO -> DashboardColors.ChipInfoText
        ChipTone.WARNING -> DashboardColors.ChipWarningText
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = badge.label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
    }
}

@Composable
private fun PlannerFeatureCard(
    item: PlannerMenuItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val iconBg = if (item.isWarningTone) DashboardColors.WarningContainer else DashboardColors.InfoContainer
    val iconTint = if (item.isWarningTone) DashboardColors.WarningTint else DashboardColors.InfoTint
    val subtitleColor = if (item.isAlertSubtitle) DashboardColors.WarningTint else DashboardColors.SecondaryText

    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DashboardColors.CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.category.toIcon(),
                        contentDescription = item.title,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open ${item.title}",
                    tint = DashboardColors.PrimaryText,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = item.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = DashboardColors.PrimaryText
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = item.subtitle,
                fontSize = 12.sp,
                color = subtitleColor
            )
        }
    }
}

private fun PlannerCategory.toIcon(): ImageVector = when (this) {
    PlannerCategory.TRIP -> Icons.Outlined.CalendarToday
    PlannerCategory.PACKING -> Icons.Outlined.Luggage
    PlannerCategory.EXPENSES -> Icons.Outlined.AccountBalanceWallet
    PlannerCategory.BOOKINGS -> Icons.Outlined.ConfirmationNumber
    PlannerCategory.ACTIVITY -> Icons.Outlined.ConfirmationNumber
    PlannerCategory.DOCUMENTS -> Icons.Outlined.Description
}

@Preview(showBackground = true)
@Composable
private fun DashboardPreview() {
    Travel_PlannerTheme {
        DashboardContent(
            uiState = DashboardUiState(
                username = "Alice",
                trips = listOf(
                    TripSummary(
                        title = "Penang Weekend",
                        location = "George Town, Penang",
                        dateRange = "Apr 12–17",
                        status = "ongoing",
                        plansSummary = "3 plans on Monday",
                        packingSummary = "1 trip not packed",
                        remainingBudget = "RM53,600 remaining",
                        bookingsCount = 3,
                        activitiesCount = 4,
                        alertsCount = 1
                    ),
                    TripSummary(
                        title = "Kyoto Autumn",
                        location = "Kyoto, Japan",
                        dateRange = "Nov 10–16",
                        status = "upcoming",
                        isPlanned = true,
                        plansSummary = "5 plans scheduled",
                        packingSummary = "4 items not packed",
                        remainingBudget = "RM8,200 remaining",
                        bookingsCount = 2,
                        activitiesCount = 6,
                        alertsCount = 0
                    )
                )
            ),
            onSignOut = {},
            onTripCardClick = {},
            onPlannerItemClick = {}
        )
    }
}
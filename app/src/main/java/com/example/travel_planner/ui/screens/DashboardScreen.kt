package com.example.travel_planner.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.travel_planner.data.TripDateUtils
import com.example.travel_planner.data.TripEntity
import com.example.travel_planner.data.TripStatusBadge
import com.example.travel_planner.data.TripSummary
import com.example.travel_planner.navigation.AppDestination
import com.example.travel_planner.ui.theme.Travel_PlannerTheme
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale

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
    onNavigateToRoute: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    var uiState by remember { mutableStateOf(DashboardUiState(isLoading = true)) }
    var extraTrips by remember { mutableStateOf<List<TripEntity>>(emptyList()) }
    var avatarBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    fun refreshDashboardData() {
        coroutineScope.launch {
            val data = DashboardRepository.loadDashboardData()
            uiState = data
            extraTrips = try {
                DashboardRepository.loadTrips().filter { it.title != data.activeTrip.title }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                refreshDashboardData()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        val uid = SupabaseProvider.client.auth.currentUserOrNull()?.id
        if (!uid.isNullOrBlank()) {
            val cachedFile = File(context.filesDir, "avatar_$uid.jpg")
            if (cachedFile.exists()) {
                avatarBitmap = withContext(Dispatchers.IO) {
                    BitmapFactory.decodeFile(cachedFile.absolutePath)?.asImageBitmap()
                }
            }
            try {
                val bytes = SupabaseProvider.client.storage
                    .from("head_portrait")
                    .downloadAuthenticated("$uid/avatar.jpg")
                val remote = withContext(Dispatchers.IO) {
                    FileOutputStream(cachedFile).use { it.write(bytes) }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }
                if (remote != null) {
                    avatarBitmap = remote
                }
            } catch (_: Exception) {
            }
        }
    }

    DashboardContent(
        uiState = uiState,
        extraTrips = extraTrips,
        avatarBitmap = avatarBitmap,
        onSignOut = {
            coroutineScope.launch {
                try {
                    SupabaseProvider.client.auth.signOut()
                } catch (_: Exception) {
                }
                onSignOut()
            }
        },
        onProfileClick = { onNavigateToDestination(AppDestination.Profile) },
        onTripCardClick = { tripId ->
            if (tripId.isNotBlank()) {
                onNavigateToRoute(AppDestination.EditTrip.createRoute(tripId))
            } else {
                onNavigateToDestination(AppDestination.Trip)
            }
        },
        onPlannerItemClick = { item -> onNavigateToDestination(item.destination) }
    )
}

@Composable
private fun DashboardContent(
    uiState: DashboardUiState,
    extraTrips: List<TripEntity>,
    avatarBitmap: ImageBitmap?,
    onSignOut: () -> Unit,
    onProfileClick: () -> Unit,
    onTripCardClick: (String) -> Unit,
    onPlannerItemClick: (PlannerMenuItem) -> Unit
) {
    var showProfileMenu by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Log Out") },
            text = { Text("Are you sure you want to log out?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onSignOut()
                    }
                ) {
                    Text("Log Out", color = Color(0xFFD92D20))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DashboardColors.ScreenBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top bar: profile avatar with sign-out menu
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap,
                                contentDescription = "Profile",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = "Profile",
                                tint = DashboardColors.SecondaryText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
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
                            text = { Text("Profile") },
                            onClick = {
                                showProfileMenu = false
                                onProfileClick()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Log Out",
                                    color = Color(0xFFD92D20)
                                )
                            },
                            onClick = {
                                showProfileMenu = false
                                showLogoutDialog = true
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Greeting header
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

            Spacer(modifier = Modifier.height(18.dp))

            // Scrollable Trip Summary Cards
            val hasMultipleSummaries = extraTrips.isNotEmpty()
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    TripSummaryCard(
                        trip = uiState.activeTrip,
                        onClick = { onTripCardClick(uiState.activeTrip.id) },
                        modifier = if (hasMultipleSummaries) {
                            Modifier.fillParentMaxWidth(0.92f)
                        } else {
                            Modifier.fillParentMaxWidth()
                        }
                    )
                }
                items(extraTrips) { extraTrip ->
                    ExtraTripSummaryCard(
                        trip = extraTrip,
                        onClick = { onTripCardClick(extraTrip.id) },
                        modifier = Modifier.fillParentMaxWidth(0.92f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Your Trip Planner section
            Text(
                text = "Your Trip Planner",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = DashboardColors.PrimaryText
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2-column x 3-row grid of clickable planner buttons
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                uiState.plannerItems.chunked(2).forEach { rowItems ->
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

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "A little structure. A lot of freedom.",
                fontSize = 12.sp,
                color = DashboardColors.SecondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripSummaryCard(
    trip: TripSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TripSummaryCardShell(
        title = trip.title,
        subtitle = "${trip.location} · ${trip.dateRange}",
        badges = trip.statusBadges(),
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
private fun ExtraTripSummaryCard(
    trip: TripEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateRange = TripDateUtils.formatDateRange(trip.startDate, trip.endDate)
    val countdown = TripDateUtils.countdownText(trip.startDate, trip.endDate)
    val formattedBudget = NumberFormat.getNumberInstance(Locale.US).format(trip.budgetAmount.toLong())
    val badges = buildList {
        if (countdown.isNotBlank()) {
            add(TripStatusBadge(label = countdown, tone = ChipTone.INFO))
        }
        add(TripStatusBadge(label = "Budget RM $formattedBudget", tone = ChipTone.INFO))
    }

    TripSummaryCardShell(
        title = trip.title,
        subtitle = "${trip.location} · $dateRange",
        badges = badges,
        onClick = onClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripSummaryCardShell(
    title: String,
    subtitle: String,
    badges: List<TripStatusBadge>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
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
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = DashboardColors.PrimaryText,
                    modifier = Modifier.weight(1f)
                )

            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = DashboardColors.SecondaryText,
                modifier = Modifier.padding(start = 18.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                badges.forEach { badge ->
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
            uiState = DashboardUiState(username = "Alice"),
            extraTrips = emptyList(),
            avatarBitmap = null,
            onSignOut = {},
            onProfileClick = {},
            onTripCardClick = {},
            onPlannerItemClick = {}
        )
    }
}
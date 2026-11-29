package com.example.travel_planner.data


import com.example.travel_planner.navigation.AppDestination
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.text.NumberFormat
import java.util.Locale

// ---------- Supabase Table Entities ----------

@Serializable
data class TripEntity(
    @SerialName("id") val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("title") val title: String,
    @SerialName("location") val location: String,
    @SerialName("start_date") val startDate: String, // YYYY-MM-DD
    @SerialName("end_date") val endDate: String,     // YYYY-MM-DD
    @SerialName("status") val status: String = "ongoing",
    @SerialName("budget_amount") val budgetAmount: Double = 0.0,
    @SerialName("currency_symbol") val currencySymbol: String = "¥"
)

@Serializable
data class TripPlanEntity(
    @SerialName("id") val id: String,
    @SerialName("trip_id") val tripId: String,
    @SerialName("title") val title: String,
    @SerialName("plan_date") val planDate: String
)

@Serializable
data class PackingItemEntity(
    @SerialName("id") val id: String,
    @SerialName("trip_id") val tripId: String,
    @SerialName("item_name") val itemName: String,
    @SerialName("is_packed") val isPacked: Boolean = false
)

@Serializable
data class ExpenseEntity(
    @SerialName("id") val id: String,
    @SerialName("trip_id") val tripId: String,
    @SerialName("title") val title: String,
    @SerialName("amount") val amount: Double = 0.0
)

@Serializable
data class BookingEntity(
    @SerialName("id") val id: String,
    @SerialName("trip_id") val tripId: String,
    @SerialName("provider_name") val providerName: String,
    @SerialName("booking_type") val bookingType: String
)

@Serializable
data class ActivityEntity(
    @SerialName("id") val id: String,
    @SerialName("trip_id") val tripId: String,
    @SerialName("title") val title: String,
    @SerialName("is_planned") val isPlanned: Boolean = true
)

@Serializable
data class TripDocumentEntity(
    @SerialName("id") val id: String,
    @SerialName("trip_id") val tripId: String,
    @SerialName("title") val title: String,
    @SerialName("has_alert") val hasAlert: Boolean = false
)

// ---------- Dashboard UI Models ----------

enum class ChipTone {
    INFO,
    WARNING
}

data class TripStatusBadge(
    val label: String,
    val tone: ChipTone
)

data class TripSummary(
    val id: String = "",
    val title: String = "No Upcoming Trip",
    val location: String = "Add a destination",
    val dateRange: String = "Select dates",
    val status: String = "upcoming",
    val isPlanned: Boolean = false,
    val isPacked: Boolean = false,
    val plansSummary: String = "0 plans yet",
    val packingSummary: String = "No packing items",
    val remainingBudget: String = "¥0 remaining",
    val bookingsCount: Int = 0,
    val activitiesCount: Int = 0,
    val alertsCount: Int = 0
) {
    fun statusBadges(): List<TripStatusBadge> = listOf(
        TripStatusBadge(status, ChipTone.INFO),
        TripStatusBadge(
            label = if (isPlanned) "Planned" else "not Planned",
            tone = if (isPlanned) ChipTone.INFO else ChipTone.WARNING
        ),
        TripStatusBadge(
            label = if (isPacked) "Packed" else "not Packed",
            tone = if (isPacked) ChipTone.INFO else ChipTone.WARNING
        )
    )
}

enum class PlannerCategory {
    TRIP,
    PACKING,
    EXPENSES,
    BOOKINGS,
    ACTIVITY,
    DOCUMENTS
}

data class PlannerMenuItem(
    val category: PlannerCategory,
    val title: String,
    val subtitle: String,
    val destination: AppDestination,
    val isWarningTone: Boolean = false,
    val isAlertSubtitle: Boolean = false
)

data class DashboardUiState(
    val username: String = "Traveler",
    val activeTrip: TripSummary = TripSummary(),
    val plannerItems: List<PlannerMenuItem> = buildPlannerItems(TripSummary()),
    val isLoading: Boolean = false
)

fun buildPlannerItems(trip: TripSummary): List<PlannerMenuItem> = listOf(
    PlannerMenuItem(
        category = PlannerCategory.TRIP,
        title = "Trip",
        subtitle = trip.plansSummary,
        destination = AppDestination.Trip
    ),
    PlannerMenuItem(
        category = PlannerCategory.PACKING,
        title = "Packing",
        subtitle = trip.packingSummary,
        destination = AppDestination.Packing
    ),
    PlannerMenuItem(
        category = PlannerCategory.EXPENSES,
        title = "Expenses",
        subtitle = trip.remainingBudget,
        destination = AppDestination.Expenses,
        isWarningTone = true
    ),
    PlannerMenuItem(
        category = PlannerCategory.BOOKINGS,
        title = "Bookings",
        subtitle = "${trip.bookingsCount} reservations",
        destination = AppDestination.Bookings
    ),
    PlannerMenuItem(
        category = PlannerCategory.ACTIVITY,
        title = "Activity",
        subtitle = "${trip.activitiesCount} planned Activity",
        destination = AppDestination.Activity
    ),
    PlannerMenuItem(
        category = PlannerCategory.DOCUMENTS,
        title = "Documents",
        subtitle = if (trip.alertsCount > 0) "${trip.alertsCount} coverage alert" else "All covered",
        destination = AppDestination.Documents,
        isWarningTone = true,
        isAlertSubtitle = trip.alertsCount > 0
    )
)

// ---------- Supabase Repository ----------

object DashboardRepository {

    suspend fun loadDashboardData(): DashboardUiState = coroutineScope {
        val usernameDeferred = async { loadLoggedInUsername() }
        val tripSummaryDeferred = async { loadActiveTripSummary() }

        val username = usernameDeferred.await()
        val tripSummary = tripSummaryDeferred.await()

        DashboardUiState(
            username = username,
            activeTrip = tripSummary,
            plannerItems = buildPlannerItems(tripSummary),
            isLoading = false
        )
    }

    suspend fun loadLoggedInUsername(): String {
        val currentUser = SupabaseProvider.client.auth.currentUserOrNull()
            ?: return "Traveler"

        val profileName = try {
            SupabaseProvider.client.postgrest["profiles"]
                .select { filter { eq("id", currentUser.id) } }
                .decodeSingleOrNull<UserProfile>()
                ?.fullName
                ?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
        if (profileName != null) return profileName

        val metadataName = currentUser.userMetadata
            ?.get("full_name")?.jsonPrimitive?.contentOrNull
            ?: currentUser.userMetadata?.get("username")?.jsonPrimitive?.contentOrNull
        if (!metadataName.isNullOrBlank()) return metadataName

        return currentUser.email
            ?.substringBefore("@")
            ?.replaceFirstChar { it.uppercase() }
            ?: "Traveler"
    }

    suspend fun loadActiveTripSummary(): TripSummary = coroutineScope {
        val userId = SupabaseProvider.client.auth.currentUserOrNull()?.id
            ?: return@coroutineScope TripSummary()

        val trips = try {
            SupabaseProvider.client.postgrest["trips"]
                .select {
                    filter { eq("user_id", userId) }
                    order("start_date", Order.ASCENDING)
                }
                .decodeList<TripEntity>()
        } catch (_: Exception) {
            emptyList()
        }

        val activeTrip = trips.firstOrNull { it.status.equals("ongoing", ignoreCase = true) }
            ?: trips.firstOrNull()
            ?: return@coroutineScope TripSummary()

        // Fetch all 6 planner tables for this trip in parallel
        val plansDeferred = async {
            runCatching {
                SupabaseProvider.client.postgrest["trip_plans"]
                    .select { filter { eq("trip_id", activeTrip.id) } }
                    .decodeList<TripPlanEntity>()
            }.getOrDefault(emptyList())
        }
        val packingDeferred = async {
            runCatching {
                SupabaseProvider.client.postgrest["packing_items"]
                    .select { filter { eq("trip_id", activeTrip.id) } }
                    .decodeList<PackingItemEntity>()
            }.getOrDefault(emptyList())
        }
        val expensesDeferred = async {
            runCatching {
                SupabaseProvider.client.postgrest["expenses"]
                    .select { filter { eq("trip_id", activeTrip.id) } }
                    .decodeList<ExpenseEntity>()
            }.getOrDefault(emptyList())
        }
        val bookingsDeferred = async {
            runCatching {
                SupabaseProvider.client.postgrest["bookings"]
                    .select { filter { eq("trip_id", activeTrip.id) } }
                    .decodeList<BookingEntity>()
            }.getOrDefault(emptyList())
        }
        val activitiesDeferred = async {
            runCatching {
                SupabaseProvider.client.postgrest["activities"]
                    .select { filter { eq("trip_id", activeTrip.id) } }
                    .decodeList<ActivityEntity>()
            }.getOrDefault(emptyList())
        }
        val documentsDeferred = async {
            runCatching {
                SupabaseProvider.client.postgrest["trip_documents"]
                    .select { filter { eq("trip_id", activeTrip.id) } }
                    .decodeList<TripDocumentEntity>()
            }.getOrDefault(emptyList())
        }

        val plans = plansDeferred.await()
        val packing = packingDeferred.await()
        val expenses = expensesDeferred.await()
        val bookings = bookingsDeferred.await()
        val activities = activitiesDeferred.await()
        val documents = documentsDeferred.await()

        val totalSpent = expenses.sumOf { it.amount }
        val remaining = (activeTrip.budgetAmount - totalSpent).coerceAtLeast(0.0)
        val formattedRemaining = NumberFormat.getNumberInstance(Locale.US).format(remaining.toLong())

        val unpackedCount = packing.count { !it.isPacked }
        val isPacked = packing.isNotEmpty() && unpackedCount == 0

        TripSummary(
            id = activeTrip.id,
            title = activeTrip.title,
            location = activeTrip.location,
            dateRange = formatDateRange(activeTrip.startDate, activeTrip.endDate),
            status = activeTrip.status,
            isPlanned = plans.isNotEmpty(),
            isPacked = isPacked,
            plansSummary = "${plans.size} plans scheduled",
            packingSummary = when {
                packing.isEmpty() -> "1 trip not packed"
                unpackedCount > 0 -> "$unpackedCount items not packed"
                else -> "All packed"
            },
            remainingBudget = "${activeTrip.currencySymbol}$formattedRemaining remaining",
            bookingsCount = bookings.size,
            activitiesCount = activities.count { it.isPlanned },
            alertsCount = documents.count { it.hasAlert }
        )
    }

    private fun formatDateRange(start: String, end: String): String {
        val months = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        val s = start.split("-")
        val e = end.split("-")
        if (s.size != 3 || e.size != 3) return "$start – $end"

        val sMonth = months.getOrNull((s[1].toIntOrNull() ?: 1) - 1) ?: s[1]
        val eMonth = months.getOrNull((e[1].toIntOrNull() ?: 1) - 1) ?: e[1]
        val sDay = s[2].toIntOrNull()?.toString() ?: s[2]
        val eDay = e[2].toIntOrNull()?.toString() ?: e[2]

        return if (sMonth == eMonth) "$sMonth $sDay–$eDay" else "$sMonth $sDay–$eMonth $eDay"
    }
}
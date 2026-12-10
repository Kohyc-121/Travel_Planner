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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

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
    @SerialName("currency_symbol") val currencySymbol: String = "RM"
)

@Serializable
data class NewTripRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("title") val title: String,
    @SerialName("location") val location: String,
    @SerialName("start_date") val startDate: String,
    @SerialName("end_date") val endDate: String,
    @SerialName("status") val status: String,
    @SerialName("budget_amount") val budgetAmount: Double,
    @SerialName("currency_symbol") val currencySymbol: String = "RM"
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
data class ExpensesEntity(
    @SerialName("id") val id: String,
    @SerialName("trip_id") val tripId: String,
    @SerialName("title") val title: String,
    @SerialName("amount") val amount: Double = 0.0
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

enum class ChipTone { INFO, WARNING }

data class TripStatusBadge(
    val label: String,
    val tone: ChipTone
)

data class TripSummary(
    val id: String = "",
    val title: String = "No Upcoming Trip",
    val location: String = "Tap Trip to add one",
    val dateRange: String = "Select dates",
    val status: String = "upcoming",
    val isPlanned: Boolean = false,
    val isPacked: Boolean = false,
    val isDocumented: Boolean = false,
    val hasDocumentAlert: Boolean = false,
    val plansSummary: String = "0 plans scheduled",
    val packingSummary: String = "No packing items",
    val remainingBudget: String = "RM0 remaining",
    val bookingsCount: Int = 0,
    val activitiesCount: Int = 0,
    val alertsCount: Int = 0
) {
    fun statusBadges(): List<TripStatusBadge> {
        val isBudgetWarning = remainingBudget.contains("Over budget", ignoreCase = true) ||
                remainingBudget.contains("Warning", ignoreCase = true) ||
                remainingBudget.contains("% spent", ignoreCase = true)
        val budgetTone = if (isBudgetWarning) ChipTone.WARNING else ChipTone.INFO

        val isDocPrepared = isDocumented && !hasDocumentAlert

        return listOf(
            TripStatusBadge(status, ChipTone.INFO),
            TripStatusBadge(
                label = if (isPlanned) "Planned" else "not Planned",
                tone = if (isPlanned) ChipTone.INFO else ChipTone.WARNING
            ),
            TripStatusBadge(
                label = if (isPacked) "Packed" else "not Packed",
                tone = if (isPacked) ChipTone.INFO else ChipTone.WARNING
            ),
            TripStatusBadge(
                label = if (isDocPrepared) "Prepared" else "not Prepared",
                tone = if (isDocPrepared) ChipTone.INFO else ChipTone.WARNING
            ),
            TripStatusBadge(
                label = remainingBudget,
                tone = budgetTone
            )
        )
    }
}

enum class PlannerCategory {
    TRIP, PACKING, EXPENSES, BOOKINGS, ACTIVITY, DOCUMENTS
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
    val trips: List<TripSummary> = listOf(TripSummary()),
    val plannerItems: List<PlannerMenuItem> = buildPlannerItems(),
    val isLoading: Boolean = false
) {
    val activeTrip: TripSummary
        get() = trips.firstOrNull() ?: TripSummary()
}

fun buildPlannerItems(
    tripCount: Int = 0,
    trip: TripSummary = TripSummary(),
    documentsSummary: String = "No documents",
    isDocumentsWarning: Boolean = false
): List<PlannerMenuItem> {
    val isTripWarning = tripCount == 0
    val isPackingWarning = trip.packingSummary.contains("not packed", ignoreCase = true) || trip.packingSummary.contains("0 items", ignoreCase = true)
    val isExpensesWarning = trip.remainingBudget.contains("Over budget", ignoreCase = true) ||
            trip.remainingBudget.contains("Warning", ignoreCase = true) ||
            trip.remainingBudget.contains("% spent", ignoreCase = true)
    val isBookingsWarning = trip.bookingsCount == 0
    val isActivitiesWarning = trip.activitiesCount == 0

    val bookingsLabel = when (trip.bookingsCount) {
        0 -> "No bookings reserved"
        1 -> "1 reservation"
        else -> "${trip.bookingsCount} reservations"
    }

    val activitiesLabel = when (trip.activitiesCount) {
        0 -> "Nothing planned yet"
        1 -> "1 planned activity"
        else -> "${trip.activitiesCount} planned activities"
    }

    return listOf(
        PlannerMenuItem(
            PlannerCategory.TRIP,
            "Trip",
            when (tripCount) {
                0 -> "0 plans scheduled"
                1 -> "1 plan scheduled"
                else -> "$tripCount plans scheduled"
            },
            AppDestination.Trip,
            isWarningTone = isTripWarning,
            isAlertSubtitle = isTripWarning
        ),
        PlannerMenuItem(
            PlannerCategory.PACKING,
            "Packing",
            trip.packingSummary,
            AppDestination.Packing,
            isWarningTone = isPackingWarning,
            isAlertSubtitle = isPackingWarning
        ),
        PlannerMenuItem(
            PlannerCategory.EXPENSES,
            "Expenses",
            trip.remainingBudget,
            AppDestination.Expenses,
            isWarningTone = isExpensesWarning,
            isAlertSubtitle = isExpensesWarning
        ),
        PlannerMenuItem(
            PlannerCategory.BOOKINGS,
            "Bookings",
            bookingsLabel,
            AppDestination.Bookings,
            isWarningTone = isBookingsWarning,
            isAlertSubtitle = isBookingsWarning
        ),
        PlannerMenuItem(
            PlannerCategory.ACTIVITY,
            "Itinerary",
            activitiesLabel,
            AppDestination.Activity,
            isWarningTone = isActivitiesWarning,
            isAlertSubtitle = isActivitiesWarning
        ),
        PlannerMenuItem(
            PlannerCategory.DOCUMENTS,
            "Documents",
            documentsSummary,
            AppDestination.Documents,
            isWarningTone = isDocumentsWarning,
            isAlertSubtitle = isDocumentsWarning
        )
    )
}

// ---------- Date Helpers ----------

object TripDateUtils {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    private val displayFormat: SimpleDateFormat
        get() = SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    fun millisToIsoDate(millis: Long): String = isoFormat.format(millis)

    fun isoDateToMillis(isoDate: String): Long? =
        runCatching { isoFormat.parse(isoDate)?.time }.getOrNull()

    fun formatDisplayDate(isoDate: String): String {
        val millis = isoDateToMillis(isoDate) ?: return isoDate
        return displayFormat.format(millis)
    }

    fun formatDateRange(start: String, end: String): String {
        val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val s = start.split("-")
        val e = end.split("-")
        if (s.size != 3 || e.size != 3) return "$start – $end"

        val sMonth = months.getOrNull((s[1].toIntOrNull() ?: 1) - 1) ?: s[1]
        val eMonth = months.getOrNull((e[1].toIntOrNull() ?: 1) - 1) ?: e[1]
        val sDay = s[2].toIntOrNull()?.toString() ?: s[2]
        val eDay = e[2].toIntOrNull()?.toString() ?: e[2]

        return if (sMonth == eMonth) "$sMonth $sDay–$eDay" else "$sMonth $sDay–$eMonth $eDay"
    }

    fun computeStatus(startDate: String, endDate: String): String {
        val today = todayMidnightUtc()
        val start = isoDateToMillis(startDate) ?: return "upcoming"
        val end = isoDateToMillis(endDate) ?: return "upcoming"
        return when {
            today < start -> "upcoming"
            today in start..end -> "ongoing"
            else -> "completed"
        }
    }

    fun countdownText(startDate: String, endDate: String): String {
        val today = todayMidnightUtc()
        val start = isoDateToMillis(startDate) ?: return ""
        val end = isoDateToMillis(endDate) ?: return ""
        return when {
            today < start -> {
                val days = TimeUnit.MILLISECONDS.toDays(start - today)
                if (days == 1L) "1 day to go" else "$days days to go"
            }
            today in start..end -> "Happening now"
            else -> "Trip completed"
        }
    }

    private fun todayMidnightUtc(): Long {
        val local = Calendar.getInstance()
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }
        return utc.timeInMillis
    }
}

// ---------- Supabase Repository ----------

object DashboardRepository {

    suspend fun loadDashboardData(): DashboardUiState = coroutineScope {
        val usernameDeferred = async { loadLoggedInUsername() }
        val tripsDeferred = async { loadTrips() }
        val documentsDeferred = async { DocumentRepository.loadAllDocuments() }

        val username = usernameDeferred.await()
        val rawTrips = tripsDeferred.await()
        val allDocuments = documentsDeferred.await()

        val orderedTrips = orderTripsForDisplay(rawTrips)

        val tripSummaries = if (orderedTrips.isEmpty()) {
            emptyList()
        } else {
            orderedTrips.map { trip ->
                async { buildTripSummary(trip) }
            }.map { it.await() }
        }

        val firstTripSummary = tripSummaries.firstOrNull() ?: TripSummary()
        val todayIso = DocumentUtils.todayIsoDate()
        val activeTrips = DocumentCoverageEvaluator.filterActiveTrips(orderedTrips, todayIso)

        val (docSummaryText, isDocWarning) = DocumentCoverageEvaluator.summarizeForDashboard(
            documents = allDocuments,
            activeTrips = activeTrips,
            todayIso = todayIso
        )

        DashboardUiState(
            username = username,
            trips = if (tripSummaries.isEmpty()) listOf(TripSummary()) else tripSummaries,
            plannerItems = buildPlannerItems(
                tripCount = rawTrips.size,
                trip = firstTripSummary,
                documentsSummary = docSummaryText,
                isDocumentsWarning = isDocWarning
            ),
            isLoading = false
        )
    }

    suspend fun loadLoggedInUsername(): String {
        val currentUser = SupabaseProvider.client.auth.currentUserOrNull() ?: return "Traveler"
        val profileName = try {
            SupabaseProvider.client.postgrest["profiles"]
                .select { filter { eq("id", currentUser.id) } }
                .decodeSingleOrNull<UserProfile>()
                ?.userName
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

    private fun orderTripsForDisplay(rawTrips: List<TripEntity>): List<TripEntity> {
        val todayIso = DocumentUtils.todayIsoDate()
        return rawTrips.sortedWith(
            compareBy<TripEntity>(
                {
                    val computed = TripDateUtils.computeStatus(it.startDate, it.endDate)
                    val end = it.endDate.trim().take(10)
                    when {
                        computed == "ongoing" -> 0
                        end.isBlank() || end >= todayIso -> 1
                        else -> 2
                    }
                },
                { it.startDate.trim().take(10) }
            )
        )
    }

    suspend fun loadAllTripSummaries(): List<TripSummary> = coroutineScope {
        val rawTrips = loadTrips()
        if (rawTrips.isEmpty()) return@coroutineScope listOf(TripSummary())

        val orderedTrips = orderTripsForDisplay(rawTrips)

        orderedTrips.map { trip ->
            async { buildTripSummary(trip) }
        }.map { it.await() }
    }

    suspend fun loadActiveTripSummary(): TripSummary =
        loadAllTripSummaries().firstOrNull() ?: TripSummary()

    private suspend fun buildTripSummary(trip: TripEntity): TripSummary = coroutineScope {
        val plansDeferred = async {
            runCatching {
                SupabaseProvider.client.postgrest["trip_plans"]
                    .select { filter { eq("trip_id", trip.id) } }
                    .decodeList<TripPlanEntity>()
            }.getOrDefault(emptyList())
        }
        val packingDeferred = async {
            runCatching {
                SupabaseProvider.client.postgrest["packing_items"]
                    .select { filter { eq("trip_id", trip.id) } }
                    .decodeList<PackingItemEntity>()
            }.getOrDefault(emptyList())
        }
        val expensesDeferred = async {
            runCatching {
                SupabaseProvider.client.postgrest["expenses"]
                    .select { filter { eq("trip_id", trip.id) } }
                    .decodeList<ExpensesEntity>()
            }.getOrDefault(emptyList())
        }
        val bookingsDeferred = async {
            BookingsRepository.loadBookingsForTrip(trip.id)
        }
        val activitiesDeferred = async {
            runCatching {
                SupabaseProvider.client.postgrest["activities"]
                    .select { filter { eq("trip_id", trip.id) } }
                    .decodeList<ActivityEntity>()
            }.getOrDefault(emptyList())
        }
        val documentsDeferred = async {
            runCatching {
                SupabaseProvider.client.postgrest["trip_documents"]
                    .select { filter { eq("trip_id", trip.id) } }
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
        val budget = trip.budgetAmount
        val percentUsed = if (budget > 0) ((totalSpent / budget) * 100).toInt() else 0

        val remainingBudget = when {
            budget > 0 && totalSpent > budget -> {
                val overAmount = totalSpent - budget
                val formattedOver = NumberFormat.getNumberInstance(Locale.US).format(overAmount.toLong())
                "Over budget by ${trip.currencySymbol}$formattedOver"
            }
            budget > 0 && percentUsed >= 80 -> {
                val remaining = (budget - totalSpent).coerceAtLeast(0.0)
                val formattedRemaining = NumberFormat.getNumberInstance(Locale.US).format(remaining.toLong())
                "${trip.currencySymbol}$formattedRemaining remaining (Warning: $percentUsed% spent)"
            }
            budget > 0 -> {
                val remaining = (budget - totalSpent).coerceAtLeast(0.0)
                val formattedRemaining = NumberFormat.getNumberInstance(Locale.US).format(remaining.toLong())
                "${trip.currencySymbol}$formattedRemaining remaining"
            }
            else -> "${trip.currencySymbol}0 remaining"
        }

        val unpackedCount = packing.count { !it.isPacked }
        val isPacked = packing.isNotEmpty() && unpackedCount == 0

        val packingText = when {
            packing.isEmpty() -> "0 items packed"
            unpackedCount > 0 -> "$unpackedCount items not packed"
            else -> "All packed"
        }

        val allUserDocs = runCatching { DocumentRepository.loadAllDocuments() }.getOrDefault(emptyList())
        val todayIso = DocumentUtils.todayIsoDate()

        val hasValidCoveringDoc = DocumentCoverageEvaluator.isTripFullyCovered(
            documents = allUserDocs,
            trip = trip,
            todayIso = todayIso
        )

        val isDocumented = hasValidCoveringDoc
        val hasDocumentAlert = !hasValidCoveringDoc

        TripSummary(
            id = trip.id,
            title = trip.title,
            location = trip.location,
            dateRange = TripDateUtils.formatDateRange(trip.startDate, trip.endDate),
            status = trip.status,
            isPlanned = plans.isNotEmpty(),
            isPacked = isPacked,
            isDocumented = isDocumented,
            hasDocumentAlert = hasDocumentAlert,
            plansSummary = "${plans.size} plans scheduled",
            packingSummary = packingText,
            remainingBudget = remainingBudget,
            bookingsCount = bookings.size,
            activitiesCount = activities.size,
            alertsCount = if (hasDocumentAlert) 1 else 0
        )
    }

    // ---------- Trip CRUD Operations ----------

    suspend fun loadTrips(): List<TripEntity> {
        val userId = SupabaseProvider.client.auth.currentUserOrNull()?.id ?: return emptyList()
        return runCatching {
            SupabaseProvider.client.postgrest["trips"]
                .select {
                    filter { eq("user_id", userId) }
                    order("start_date", Order.ASCENDING)
                }
                .decodeList<TripEntity>()
        }.getOrDefault(emptyList())
    }

    suspend fun getTripById(tripId: String): TripEntity? = runCatching {
        SupabaseProvider.client.postgrest["trips"]
            .select { filter { eq("id", tripId) } }
            .decodeSingleOrNull<TripEntity>()
    }.getOrNull()

    suspend fun createTrip(
        title: String,
        location: String,
        startDate: String,
        endDate: String,
        budgetAmount: Double
    ): Result<Unit> = runCatching {
        val userId = SupabaseProvider.client.auth.currentUserOrNull()?.id
            ?: error("User is not logged in.")

        val status = TripDateUtils.computeStatus(startDate, endDate)
        val payload = NewTripRequest(
            userId = userId,
            title = title.trim(),
            location = location.trim(),
            startDate = startDate,
            endDate = endDate,
            status = status,
            budgetAmount = budgetAmount,
            currencySymbol = "RM"
        )
        SupabaseProvider.client.postgrest["trips"].insert(payload)
    }

    suspend fun updateTrip(
        tripId: String,
        title: String,
        location: String,
        startDate: String,
        endDate: String,
        budgetAmount: Double
    ): Result<Unit> = runCatching {
        val status = TripDateUtils.computeStatus(startDate, endDate)
        SupabaseProvider.client.postgrest["trips"].update(
            {
                set("title", title.trim())
                set("location", location.trim())
                set("start_date", startDate)
                set("end_date", endDate)
                set("status", status)
                set("budget_amount", budgetAmount)
            }
        ) {
            filter { eq("id", tripId) }
        }
    }

    suspend fun deleteTrip(tripId: String): Result<Unit> = runCatching {
        SupabaseProvider.client.postgrest["trips"].delete {
            filter { eq("id", tripId) }
        }
    }
}
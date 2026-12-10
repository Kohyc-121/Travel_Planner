package com.example.travel_planner.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

enum class ExpenseCategory(val label: String) {
    STAY("Stay"),
    TRANSPORT("Transport"),
    FOOD("Food"),
    ACTIVITIES("Activities");

    companion object {
        fun fromLabel(value: String): ExpenseCategory =
            entries.firstOrNull { it.label.equals(value, ignoreCase = true) } ?: FOOD
    }
}

@Serializable
data class ExpenseEntity(
    @SerialName("id") val id: String,
    @SerialName("trip_id") val tripId: String,
    @SerialName("user_id") val userId: String = "",
    @SerialName("title") val title: String,
    @SerialName("amount") val amount: Double = 0.0,
    @SerialName("category") val category: String = ExpenseCategory.FOOD.label,
    @SerialName("note") val note: String? = null,
    @SerialName("spent_at") val spentAt: String? = null,
    @SerialName("booking_id") val bookingId: String? = null
)

@Serializable
data class NewExpenseRequest(
    @SerialName("trip_id") val tripId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("title") val title: String,
    @SerialName("amount") val amount: Double,
    @SerialName("category") val category: String,
    @SerialName("spent_at") val spentAt: String? = null,
    @SerialName("booking_id") val bookingId: String? = null
)

data class ExpensesUiState(
    val trips: List<TripEntity> = emptyList(),
    val selectedTrip: TripEntity? = null,
    val expenses: List<ExpenseEntity> = emptyList(),
    val totalSpent: Double = 0.0,
    val categoryTotals: Map<ExpenseCategory, Double> = emptyMap(),
    val isLoading: Boolean = true
)

object ExpenseFormatUtils {
    fun formatMoney(amount: Double, currencySymbol: String = "RM", spaceAfterSymbol: Boolean = false): String {
        val prefix = if (spaceAfterSymbol) "$currencySymbol " else currencySymbol
        return if (amount % 1.0 == 0.0) {
            val formatted = NumberFormat.getNumberInstance(Locale.US).format(amount.toLong())
            "$prefix$formatted"
        } else {
            val formatted = NumberFormat.getNumberInstance(Locale.US).apply {
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }.format(amount)
            "$prefix$formatted"
        }
    }

    fun formatShortDate(isoTimestamp: String?): String {
        if (isoTimestamp.isNullOrBlank()) return "Today"
        val datePart = isoTimestamp.take(10)
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val formatter = SimpleDateFormat("MMM d", Locale.US)
            val date = parser.parse(datePart)
            if (date != null) formatter.format(date) else datePart
        }.getOrDefault(datePart)
    }
}

object ExpenseRepository {

    suspend fun loadExpensesScreenData(preferredTripId: String? = null): ExpensesUiState {
        val trips = DashboardRepository.loadTrips()
        if (trips.isEmpty()) {
            return ExpensesUiState(isLoading = false)
        }

        val selectedTrip = trips.firstOrNull { it.id == preferredTripId }
            ?: trips.firstOrNull { it.status.equals("ongoing", ignoreCase = true) }
            ?: trips.first()

        val expenses = loadExpensesForTrip(selectedTrip.id)
        val totalSpent = expenses.sumOf { it.amount }
        val categoryTotals = ExpenseCategory.entries.associateWith { cat ->
            expenses.filter { ExpenseCategory.fromLabel(it.category) == cat }.sumOf { it.amount }
        }

        return ExpensesUiState(
            trips = trips,
            selectedTrip = selectedTrip,
            expenses = expenses,
            totalSpent = totalSpent,
            categoryTotals = categoryTotals,
            isLoading = false
        )
    }

    suspend fun loadExpensesForTrip(tripId: String): List<ExpenseEntity> = runCatching {
        val rawExpenses = SupabaseProvider.client.postgrest["expenses"]
            .select {
                filter { eq("trip_id", tripId) }
                order("spent_at", Order.DESCENDING)
            }
            .decodeList<ExpenseEntity>()

        val seenBookingIds = mutableSetOf<String>()
        val deduplicated = mutableListOf<ExpenseEntity>()
        for (item in rawExpenses) {
            val bId = item.bookingId
            if (!bId.isNullOrBlank()) {
                if (seenBookingIds.add(bId)) {
                    deduplicated.add(item)
                } else {
                    runCatching {
                        SupabaseProvider.client.postgrest["expenses"].delete {
                            filter { eq("id", item.id) }
                        }
                    }
                }
            } else {
                deduplicated.add(item)
            }
        }
        deduplicated
    }.getOrDefault(emptyList())

    suspend fun getExpenseById(expenseId: String): ExpenseEntity? = runCatching {
        SupabaseProvider.client.postgrest["expenses"]
            .select { filter { eq("id", expenseId) } }
            .decodeSingleOrNull<ExpenseEntity>()
    }.getOrNull()

    suspend fun createExpense(
        tripId: String,
        title: String,
        amount: Double,
        category: ExpenseCategory,
        spentAt: String? = null
    ): Result<Unit> = runCatching {
        val userId = SupabaseProvider.client.auth.currentUserOrNull()?.id
            ?: error("User is not logged in.")

        val payload = NewExpenseRequest(
            tripId = tripId,
            userId = userId,
            title = title.trim(),
            amount = amount,
            category = category.label,
            spentAt = spentAt?.trim()?.takeIf { it.isNotEmpty() }
        )
        SupabaseProvider.client.postgrest["expenses"].insert(payload)
    }

    suspend fun updateExpense(
        expenseId: String,
        title: String,
        amount: Double,
        category: ExpenseCategory,
        spentAt: String? = null
    ): Result<Unit> = runCatching {
        val cleanDate = spentAt?.trim()?.takeIf { it.isNotEmpty() }
        SupabaseProvider.client.postgrest["expenses"].update(
            {
                set("title", title.trim())
                set("amount", amount)
                set("category", category.label)
                set("spent_at", cleanDate)
            }
        ) {
            filter { eq("id", expenseId) }
        }

        val expense = getExpenseById(expenseId)
        val bId = expense?.bookingId
        if (!bId.isNullOrBlank()) {
            runCatching {
                SupabaseProvider.client.postgrest["Booking"].update(
                    {
                        set("provider", title.trim())
                        set("cost", amount)
                        if (cleanDate != null) {
                            set("startDate", cleanDate)
                        }
                    }
                ) {
                    filter { eq("bookingId", bId) }
                }
            }
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> = runCatching {
        val expense = getExpenseById(expenseId)
        val linkedBookingId = expense?.bookingId

        SupabaseProvider.client.postgrest["expenses"].delete {
            filter { eq("id", expenseId) }
        }

        if (!linkedBookingId.isNullOrBlank()) {
            runCatching {
                SupabaseProvider.client.postgrest["Booking"].delete {
                    filter { eq("bookingId", linkedBookingId) }
                }
            }
        }
    }

    suspend fun updateTripBudget(tripId: String, newBudget: Double): Result<Unit> = runCatching {
        SupabaseProvider.client.postgrest["trips"].update(
            {
                set("budget_amount", newBudget)
            }
        ) {
            filter { eq("id", tripId) }
        }
    }
}
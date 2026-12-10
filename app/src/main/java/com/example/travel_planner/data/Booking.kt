package com.example.travel_planner.data

import android.util.Log
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

// ---------- Booking Type Enum ----------

enum class BookingCategory(val dbValue: String, val label: String) {
    FLIGHT("flight", "Flights"),
    STAY("stay", "Stays");

    companion object {
        fun fromDb(value: String): BookingCategory =
            if (value.equals("stay", ignoreCase = true) || value.equals("hotel", ignoreCase = true)) {
                STAY
            } else {
                FLIGHT
            }
    }
}

enum class BookingFilterTab(val label: String) {
    ALL("All"),
    FLIGHTS("Flights"),
    STAYS("Stays")
}

data class TripBookingSummary(
    val trip: TripEntity,
    val totalReservations: Int,
    val flightsCount: Int,
    val staysCount: Int
)

// ---------- Supabase Table Entities ----------

@Serializable
data class BookingEntity(
    @SerialName("bookingId") val bookingId: String = "",
    @SerialName("tripId") val tripId: String,
    @SerialName("type") val type: String = "flight", // "flight" or "stay"
    @SerialName("provider") val provider: String = "", // Hotel Name (for Stay) or Airline
    @SerialName("referenceNo") val referenceNo: String = "",
    @SerialName("startDate") val startDate: String = "", // YYYY-MM-DD (Flight Date or Check-in)
    @SerialName("endDate") val endDate: String? = null,  // YYYY-MM-DD (Check-out Date for Stay)
    @SerialName("cost") val cost: Double = 0.0,

    // Flight-specific fields
    @SerialName("flightDirection") val flightDirection: String? = null, // "OUTBOUND FLIGHT" / "RETURN FLIGHT"
    @SerialName("origin") val origin: String? = null,                   // e.g. "Kuala Lumpur"
    @SerialName("destination") val destination: String? = null,         // e.g. "Pulau Penang"
    @SerialName("departTime") val departTime: String? = null,           // e.g. "08:00"
    @SerialName("arriveTime") val arriveTime: String? = null,           // e.g. "09:30"

    // Stay / Reservation-specific fields
    @SerialName("roomType") val roomType: String? = null,               // e.g. "Suit"
    @SerialName("guestsCount") val guestsCount: Int? = null             // e.g. 2
) {
    val id: String
        get() = bookingId

    val category: BookingCategory
        get() = BookingCategory.fromDb(type)

    // Formats price like "RM 692" or "RM 2,460"
    fun formattedPrice(currencySymbol: String = "RM"): String {
        val formatted = NumberFormat.getNumberInstance(Locale.US).format(cost.toLong())
        return "$currencySymbol $formatted"
    }

    // Extracts airport/city short code (e.g. "Kuala Lumpur" -> "KUL", "Pulau Penang" -> "PEN")
    fun originShortCode(): String = BookingFormatUtils.cityToCode(origin.orEmpty())
    fun destinationShortCode(): String = BookingFormatUtils.cityToCode(destination.orEmpty())

    // Clean HH:mm display even if DB stored seconds/timezone (e.g. "08:00:00+08" -> "08:00 AM")
    fun cleanDepartTime(): String = BookingFormatUtils.formatTimeAmPm(departTime, concise = false)
    fun cleanArriveTime(): String = BookingFormatUtils.formatTimeAmPm(arriveTime, concise = false)

    // Formats complete flight date and time range e.g. "Mar 1 12pm → Mar 2 8am"
    fun flightDateTimeRangeText(): String =
        BookingFormatUtils.formatFlightDateTimeRange(startDate, departTime, arriveTime)

    // Calculates flight duration e.g. "1h 30m"
    fun flightDurationText(): String =
        BookingFormatUtils.calculateDuration(cleanDepartTime(), cleanArriveTime())

    // Calculates stay nights e.g. 5
    fun stayNightsCount(): Int =
        BookingFormatUtils.calculateNights(startDate, endDate)

    // Builds stay subtitle e.g. "5 nights · Suit · 2 guests"
    fun stayDetailsSubtitle(): String {
        val nights = stayNightsCount()
        val nightsPart = if (nights == 1) "1 night" else "$nights nights"
        val roomPart = roomType?.takeIf { it.isNotBlank() } ?: "Standard"
        val guests = guestsCount ?: 1
        val guestsPart = if (guests == 1) "1 guest" else "$guests guests"
        return "$nightsPart · $roomPart · $guestsPart"
    }
}

@Serializable
data class BookingUpsertPayload(
    @SerialName("tripId") val tripId: String,
    @SerialName("type") val type: String,
    @SerialName("provider") val provider: String,
    @SerialName("referenceNo") val referenceNo: String,
    @SerialName("startDate") val startDate: String,
    @SerialName("endDate") val endDate: String? = null,
    @SerialName("cost") val cost: Double,

    // Flight fields
    @SerialName("flightDirection") val flightDirection: String? = null,
    @SerialName("origin") val origin: String? = null,
    @SerialName("destination") val destination: String? = null,
    @SerialName("departTime") val departTime: String? = null,
    @SerialName("arriveTime") val arriveTime: String? = null,

    // Stay fields
    @SerialName("roomType") val roomType: String? = null,
    @SerialName("guestsCount") val guestsCount: Int? = null
)

// ---------- Screen UI State ----------

data class BookingsUiState(
    val tripId: String = "",
    val tripTitle: String = "",
    val tripDateRange: String = "",
    val tripStartDate: String = "",
    val tripEndDate: String = "",
    val currencySymbol: String = "RM",
    val bookings: List<BookingEntity> = emptyList(),
    val selectedTab: BookingFilterTab = BookingFilterTab.ALL,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) {
    val allBookings: List<BookingEntity>
        get() = bookings

    val flightsCount: Int
        get() = bookings.count { it.category == BookingCategory.FLIGHT }

    val staysCount: Int
        get() = bookings.count { it.category == BookingCategory.STAY }

    val totalCount: Int
        get() = bookings.size

    val filteredBookings: List<BookingEntity>
        get() = when (selectedTab) {
            BookingFilterTab.ALL -> bookings
            BookingFilterTab.FLIGHTS -> bookings.filter { it.category == BookingCategory.FLIGHT }
            BookingFilterTab.STAYS -> bookings.filter { it.category == BookingCategory.STAY }
        }
}

// ---------- Formatting & Calculation Helpers ----------

object BookingFormatUtils {
    private val isoDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    private val shortDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    // Formats "2026-04-12" -> "Apr 12"
    fun formatShortDate(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return ""
        return runCatching {
            val date = isoDateFormat.parse(isoDate) ?: return isoDate
            shortDateFormat.format(date)
        }.getOrDefault(isoDate)
    }

    // Parses time string into (hour24, minute) pair
    fun parseHoursAndMinutes(rawTime: String?): Pair<Int, Int>? {
        if (rawTime.isNullOrBlank()) return null
        val clean = rawTime.trim()
        val isPm = clean.contains("PM", ignoreCase = true)
        val isAm = clean.contains("AM", ignoreCase = true)

        val timeOnly = clean
            .replace(Regex("(?i)\\s*(AM|PM).*"), "")
            .replace(Regex("[+|-].*"), "")
            .trim()

        val parts = timeOnly.split(":")
        if (parts.size < 2) return null

        var h = parts[0].trim().toIntOrNull() ?: return null
        val m = parts[1].take(2).trim().toIntOrNull() ?: return null

        if (isPm || isAm) {
            if (isPm && h < 12) h += 12
            if (isAm && h == 12) h = 0
        }

        return Pair(h.coerceIn(0, 23), m.coerceIn(0, 59))
    }

    // Formats raw time into AM/PM format (concise: "12pm" / "8am", expanded: "12:00 PM" / "08:00 AM")
    fun formatTimeAmPm(rawTime: String?, concise: Boolean = true): String {
        val parsed = parseHoursAndMinutes(rawTime) ?: return rawTime.orEmpty()
        val h24 = parsed.first
        val m = parsed.second
        val isPm = h24 >= 12
        val ampm = if (isPm) "pm" else "am"
        val h12 = when (val h = h24 % 12) {
            0 -> 12
            else -> h
        }

        return if (concise) {
            if (m == 0) "$h12$ampm" else "$h12:${String.format(Locale.US, "%02d", m)}$ampm"
        } else {
            "${String.format(Locale.US, "%02d", h12)}:${String.format(Locale.US, "%02d", m)} ${ampm.uppercase()}"
        }
    }

    // Safely formats time ("08:00:00+08" -> "08:00 AM")
    fun formatTime(rawTime: String?): String {
        return formatTimeAmPm(rawTime, concise = false)
    }

    // Formats flight departure and arrival date/time range e.g. "Mar 1 12pm → Mar 2 8am"
    fun formatFlightDateTimeRange(startDateIso: String?, departTimeRaw: String?, arriveTimeRaw: String?): String {
        if (startDateIso.isNullOrBlank()) return ""

        val departDateText = formatShortDate(startDateIso)
        val departTimeText = formatTimeAmPm(departTimeRaw, concise = true)

        val dParsed = parseHoursAndMinutes(departTimeRaw)
        val aParsed = parseHoursAndMinutes(arriveTimeRaw)

        val arriveDateIso = if (dParsed != null && aParsed != null) {
            val dMin = (dParsed.first * 60) + dParsed.second
            val aMin = (aParsed.first * 60) + aParsed.second
            if (aMin < dMin) {
                runCatching {
                    val cal = Calendar.getInstance().apply {
                        time = isoDateFormat.parse(startDateIso) ?: Date()
                        add(Calendar.DAY_OF_MONTH, 1)
                    }
                    isoDateFormat.format(cal.time)
                }.getOrDefault(startDateIso)
            } else {
                startDateIso
            }
        } else {
            startDateIso
        }

        val arriveDateText = formatShortDate(arriveDateIso)
        val arriveTimeText = formatTimeAmPm(arriveTimeRaw, concise = true)

        val startPart = if (departTimeText.isNotBlank()) "$departDateText $departTimeText" else departDateText
        val endPart = if (arriveTimeText.isNotBlank()) "$arriveDateText $arriveTimeText" else arriveDateText

        return if (endPart.isNotBlank() && endPart != startPart) {
            "$startPart → $endPart"
        } else {
            startPart
        }
    }

    // Calculates duration between schedule times e.g. "09:30 AM" and "11:00 AM" -> "1h 30m"
    fun calculateDuration(depart: String, arrive: String): String {
        fun parseToMinutes(t: String): Int? {
            val clean = t.trim()
            if (clean.isBlank()) return null
            return try {
                if (clean.contains("AM", ignoreCase = true) || clean.contains("PM", ignoreCase = true)) {
                    val sdf = SimpleDateFormat("hh:mm a", Locale.US)
                    val date = sdf.parse(clean) ?: return null
                    val cal = Calendar.getInstance().apply { time = date }
                    (cal.get(Calendar.HOUR_OF_DAY) * 60) + cal.get(Calendar.MINUTE)
                } else {
                    val parts = clean.split(":")
                    if (parts.size < 2) return null
                    val h = parts[0].toIntOrNull() ?: return null
                    val m = parts[1].take(2).toIntOrNull() ?: return null
                    (h * 60) + m
                }
            } catch (_: Exception) {
                null
            }
        }

        val dMin = parseToMinutes(depart) ?: return ""
        val aMin = parseToMinutes(arrive) ?: return ""

        var diff = aMin - dMin
        if (diff < 0) diff += 24 * 60 // Handles overnight flights

        val hours = diff / 60
        val mins = diff % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
    }

    // Calculates nights between "2026-04-12" and "2026-04-17" -> 5
    fun calculateNights(checkInIso: String, checkOutIso: String?): Int {
        if (checkInIso.isBlank() || checkOutIso.isNullOrBlank()) return 1
        return runCatching {
            val start = isoDateFormat.parse(checkInIso)?.time ?: return 1
            val end = isoDateFormat.parse(checkOutIso)?.time ?: return 1
            if (end < start) return 0 // Out-of-range date check-out before check-in
            val days = TimeUnit.MILLISECONDS.toDays(end - start).toInt()
            days.coerceAtLeast(1)
        }.getOrDefault(1)
    }

    // Validates whether a given ISO date string is outside the trip start and end date range
    fun isDateOutOfRange(isoDate: String?, tripStartDate: String, tripEndDate: String): Boolean {
        if (isoDate.isNullOrBlank() || tripStartDate.isBlank() || tripEndDate.isBlank()) return false
        val cleanDate = isoDate.trim().take(10)
        val cleanStart = tripStartDate.trim().take(10)
        val cleanEnd = tripEndDate.trim().take(10)
        return cleanDate < cleanStart || cleanDate > cleanEnd
    }

    // Maps common cities to 3-letter codes or falls back to first 3 letters
    fun cityToCode(city: String): String {
        val trimmed = city.trim()
        if (trimmed.isEmpty()) return "---"
        if (trimmed.length == 3 && trimmed.all { it.isLetter() }) return trimmed.uppercase()

        return when (trimmed.lowercase()) {
            "kuala lumpur" -> "KUL"
            "pulau penang", "penang", "george town" -> "PEN"
            "langkawi" -> "LGK"
            "kota kinabalu" -> "BKI"
            "kuching" -> "KCH"
            "johor bahru" -> "JHB"
            "singapore" -> "SIN"
            "bangkok" -> "BKK"
            "tokyo" -> "TYO"
            "kyoto", "osaka" -> "KIX"
            "seoul" -> "ICN"
            else -> trimmed.take(3).uppercase()
        }
    }
}

typealias BookingUtils = BookingFormatUtils

// ---------- Supabase Repository ----------

object BookingsRepository {
    private const val TAG = "BookingsRepository"
    private const val TABLE_NAME = "Booking"

    suspend fun loadBookings(tripId: String): List<BookingEntity> = loadBookingsForTrip(tripId)

    suspend fun loadBookingsForTrip(tripId: String): List<BookingEntity> = runCatching {
        SupabaseProvider.client.postgrest[TABLE_NAME]
            .select {
                filter { eq("tripId", tripId) }
                order("startDate", Order.ASCENDING)
            }
            .decodeList<BookingEntity>()
    }.onFailure { err ->
        Log.e(TAG, "Failed to load bookings for tripId=$tripId: ${err.message}", err)
    }.getOrDefault(emptyList())

    suspend fun getBookingById(bookingId: String): BookingEntity? = runCatching {
        SupabaseProvider.client.postgrest[TABLE_NAME]
            .select { filter { eq("bookingId", bookingId) } }
            .decodeSingleOrNull<BookingEntity>()
    }.onFailure { err ->
        Log.e(TAG, "Failed to fetch bookingId=$bookingId: ${err.message}", err)
    }.getOrNull()

    suspend fun loadTripsBookingSummaries(): List<TripBookingSummary> = coroutineScope {
        val trips = DashboardRepository.loadTrips()
        trips.map { trip ->
            async {
                val bookings = loadBookingsForTrip(trip.id)
                val flightsCount = bookings.count { it.category == BookingCategory.FLIGHT }
                val staysCount = bookings.count { it.category == BookingCategory.STAY }
                TripBookingSummary(
                    trip = trip,
                    totalReservations = bookings.size,
                    flightsCount = flightsCount,
                    staysCount = staysCount
                )
            }
        }.map { it.await() }
    }

    // Create Flight Booking (from "Add Booking Record" -> Flight tab)
    suspend fun createFlightBooking(
        tripId: String,
        origin: String,
        destination: String,
        flightDirection: String,
        flightDate: String,
        departTime: String,
        arriveTime: String,
        referenceNo: String,
        cost: Double
    ): Result<Unit> = addFlightBooking(
        tripId, origin, destination, flightDirection, flightDate, departTime, arriveTime, referenceNo, cost
    )

    suspend fun addFlightBooking(
        tripId: String,
        origin: String,
        destination: String,
        flightDirection: String,
        flightDate: String,
        departTime: String,
        arriveTime: String,
        referenceNo: String,
        cost: Double
    ): Result<Unit> = runCatching {
        val payload = BookingUpsertPayload(
            tripId = tripId,
            type = BookingCategory.FLIGHT.dbValue,
            provider = "$origin → $destination",
            referenceNo = referenceNo.trim().uppercase(),
            startDate = flightDate,
            endDate = null,
            cost = cost,
            flightDirection = flightDirection.trim().uppercase(),
            origin = origin.trim(),
            destination = destination.trim(),
            departTime = departTime.trim(),
            arriveTime = arriveTime.trim()
        )
        val inserted = SupabaseProvider.client.postgrest[TABLE_NAME].insert(payload) {
            select()
        }.decodeSingleOrNull<BookingEntity>()

        if (inserted != null && cost > 0) {
            val existing = runCatching {
                SupabaseProvider.client.postgrest["expenses"]
                    .select { filter { eq("booking_id", inserted.bookingId) } }
                    .decodeList<ExpenseEntity>()
            }.getOrDefault(emptyList())

            if (existing.isEmpty()) {
                val userId = SupabaseProvider.client.auth.currentUserOrNull()?.id ?: ""
                runCatching {
                    SupabaseProvider.client.postgrest["expenses"].insert(
                        NewExpenseRequest(
                            tripId = tripId,
                            userId = userId,
                            title = "$origin → $destination",
                            amount = cost,
                            category = ExpenseCategory.TRANSPORT.label,
                            spentAt = flightDate,
                            bookingId = inserted.bookingId
                        )
                    )
                }
            }
        }
        Unit
    }.onFailure { err ->
        Log.e(TAG, "Failed to add flight booking: ${err.message}", err)
    }

    // Create Stay / Reservation Booking (from "Add Booking Record" -> Reservation tab)
    suspend fun createStayBooking(
        tripId: String,
        hotelName: String,
        roomType: String,
        guestsCount: Int,
        checkInDate: String,
        checkOutDate: String,
        referenceNo: String,
        cost: Double
    ): Result<Unit> = addStayBooking(
        tripId, hotelName, roomType, guestsCount, checkInDate, checkOutDate, referenceNo, cost
    )

    suspend fun addStayBooking(
        tripId: String,
        hotelName: String,
        roomType: String,
        guestsCount: Int,
        checkInDate: String,     // "YYYY-MM-DD"
        checkOutDate: String,    // "YYYY-MM-DD"
        referenceNo: String,
        cost: Double
    ): Result<Unit> = runCatching {
        val payload = BookingUpsertPayload(
            tripId = tripId,
            type = BookingCategory.STAY.dbValue,
            provider = hotelName.trim(),
            referenceNo = referenceNo.trim().uppercase(),
            startDate = checkInDate,
            endDate = checkOutDate,
            cost = cost,
            roomType = roomType.trim(),
            guestsCount = guestsCount.coerceAtLeast(1)
        )
        val inserted = SupabaseProvider.client.postgrest[TABLE_NAME].insert(payload) {
            select()
        }.decodeSingleOrNull<BookingEntity>()

        if (inserted != null && cost > 0) {
            val existing = runCatching {
                SupabaseProvider.client.postgrest["expenses"]
                    .select { filter { eq("booking_id", inserted.bookingId) } }
                    .decodeList<ExpenseEntity>()
            }.getOrDefault(emptyList())

            if (existing.isEmpty()) {
                val userId = SupabaseProvider.client.auth.currentUserOrNull()?.id ?: ""
                runCatching {
                    SupabaseProvider.client.postgrest["expenses"].insert(
                        NewExpenseRequest(
                            tripId = tripId,
                            userId = userId,
                            title = hotelName.trim(),
                            amount = cost,
                            category = ExpenseCategory.STAY.label,
                            spentAt = checkInDate,
                            bookingId = inserted.bookingId
                        )
                    )
                }
            }
        }
        Unit
    }.onFailure { err ->
        Log.e(TAG, "Failed to add stay booking: ${err.message}", err)
    }

    // Update Flight Booking
    suspend fun updateFlightBooking(
        bookingId: String,
        origin: String,
        destination: String,
        flightDirection: String,
        flightDate: String,
        departTime: String,
        arriveTime: String,
        referenceNo: String,
        cost: Double
    ): Result<Unit> = runCatching {
        SupabaseProvider.client.postgrest[TABLE_NAME].update(
            {
                set("provider", "$origin → $destination")
                set("origin", origin.trim())
                set("destination", destination.trim())
                set("flightDirection", flightDirection.trim().uppercase())
                set("startDate", flightDate)
                set("departTime", departTime.trim())
                set("arriveTime", arriveTime.trim())
                set("referenceNo", referenceNo.trim().uppercase())
                set("cost", cost)
            }
        ) {
            filter { eq("bookingId", bookingId) }
        }

        runCatching {
            SupabaseProvider.client.postgrest["expenses"].update(
                {
                    set("title", "$origin → $destination")
                    set("amount", cost)
                    set("spent_at", flightDate)
                }
            ) {
                filter { eq("booking_id", bookingId) }
            }
        }
        Unit
    }.onFailure { err ->
        Log.e(TAG, "Failed to update flight bookingId=$bookingId: ${err.message}", err)
    }

    // Update Stay / Reservation Booking (from "Edit Booking Record" modal)
    suspend fun updateStayBooking(
        bookingId: String,
        hotelName: String,
        roomType: String,
        guestsCount: Int,
        checkInDate: String,
        checkOutDate: String,
        referenceNo: String,
        cost: Double
    ): Result<Unit> = runCatching {
        SupabaseProvider.client.postgrest[TABLE_NAME].update(
            {
                set("provider", hotelName.trim())
                set("roomType", roomType.trim())
                set("guestsCount", guestsCount.coerceAtLeast(1))
                set("startDate", checkInDate)
                set("endDate", checkOutDate)
                set("referenceNo", referenceNo.trim().uppercase())
                set("cost", cost)
            }
        ) {
            filter { eq("bookingId", bookingId) }
        }

        runCatching {
            SupabaseProvider.client.postgrest["expenses"].update(
                {
                    set("title", hotelName.trim())
                    set("amount", cost)
                    set("spent_at", checkInDate)
                }
            ) {
                filter { eq("booking_id", bookingId) }
            }
        }
        Unit
    }.onFailure { err ->
        Log.e(TAG, "Failed to update stay bookingId=$bookingId: ${err.message}", err)
    }

    suspend fun deleteBooking(bookingId: String): Result<Unit> = runCatching {
        // 1. Delete associated expense record from expenses table
        runCatching {
            SupabaseProvider.client.postgrest["expenses"].delete {
                filter { eq("booking_id", bookingId) }
            }
        }
        runCatching {
            SupabaseProvider.client.postgrest["expenses"].delete {
                filter { eq("bookingId", bookingId) }
            }
        }

        // 2. Delete booking record from Booking table
        SupabaseProvider.client.postgrest[TABLE_NAME].delete {
            filter { eq("bookingId", bookingId) }
        }
        Unit
    }.onFailure { err ->
        Log.e(TAG, "Failed to delete bookingId=$bookingId: ${err.message}", err)
    }
}

typealias BookingRepository = BookingsRepository
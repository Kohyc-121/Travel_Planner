package com.example.travel_planner.data

import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ─── Data model stored in Supabase ───────────────────────────────────────────

@Serializable
data class ItineraryActivity(
    @SerialName("id")          val id: String          = "",
    @SerialName("trip_id")     val tripId: String      = "",
    @SerialName("date")        val date: String        = "",   // YYYY-MM-DD
    @SerialName("time")        val time: String        = "",   // free text e.g. "09:30 a.m."
    @SerialName("place")       val place: String       = "",
    @SerialName("notes")       val notes: String       = "",
    @SerialName("icon_key")    val iconKey: String     = "flight"  // key into ActivityIconOption
)

@Serializable
data class NewItineraryActivityRequest(
    @SerialName("trip_id")  val tripId: String,
    @SerialName("date")     val date: String,
    @SerialName("time")     val time: String,
    @SerialName("place")    val place: String,
    @SerialName("notes")    val notes: String,
    @SerialName("icon_key") val iconKey: String
)

@Serializable
data class UpdateItineraryActivityRequest(
    @SerialName("date")     val date: String,
    @SerialName("time")     val time: String,
    @SerialName("place")    val place: String,
    @SerialName("notes")    val notes: String,
    @SerialName("icon_key") val iconKey: String
)

// ─── Icon catalogue ──────────────────────────────────────────────────────────

data class ActivityIconOption(
    val key: String,
    val label: String,
    // We store a simple enum so the UI can pick the right Material icon
    val iconType: ActivityIconType
)

data class TripItinerarySummary(
    val trip: TripEntity,
    val activityCount: Int
)

enum class ActivityIconType {
    FLIGHT, HOTEL, FOOD, CAMERA, CAR, BUS, TRAIN, BOAT, HIKING,
    SHOPPING, MUSEUM, BEACH, TICKET, MAP, STAR, MEDICAL, COFFEE, WALK
}

val activityIconOptions: List<ActivityIconOption> = listOf(
    ActivityIconOption("flight",   "Flight",    ActivityIconType.FLIGHT),
    ActivityIconOption("hotel",    "Hotel",     ActivityIconType.HOTEL),
    ActivityIconOption("food",     "Food",      ActivityIconType.FOOD),
    ActivityIconOption("camera",   "Sightseeing", ActivityIconType.CAMERA),
    ActivityIconOption("car",      "Car",       ActivityIconType.CAR),
    ActivityIconOption("bus",      "Bus",       ActivityIconType.BUS),
    ActivityIconOption("train",    "Train",     ActivityIconType.TRAIN),
    ActivityIconOption("boat",     "Boat",      ActivityIconType.BOAT),
    ActivityIconOption("hiking",   "Hiking",    ActivityIconType.HIKING),
    ActivityIconOption("shopping", "Shopping",  ActivityIconType.SHOPPING),
    ActivityIconOption("museum",   "Museum",    ActivityIconType.MUSEUM),
    ActivityIconOption("beach",    "Beach",     ActivityIconType.BEACH),
    ActivityIconOption("ticket",   "Event",     ActivityIconType.TICKET),
    ActivityIconOption("map",      "Explore",   ActivityIconType.MAP),
    ActivityIconOption("star",     "Highlight", ActivityIconType.STAR),
    ActivityIconOption("medical",  "Medical",   ActivityIconType.MEDICAL),
    ActivityIconOption("coffee",   "Café",      ActivityIconType.COFFEE),
    ActivityIconOption("walk",     "Walk",      ActivityIconType.WALK),
)

fun iconOptionByKey(key: String): ActivityIconOption =
    activityIconOptions.find { it.key == key } ?: activityIconOptions.first()

// ─── Repository ──────────────────────────────────────────────────────────────

object ItineraryRepository {

    suspend fun loadActivities(tripId: String): List<ItineraryActivity> {
        return try {
            SupabaseProvider.client.postgrest["itinerary"]
                .select {
                    filter { eq("trip_id", tripId) }
                    order("date", Order.ASCENDING)
                    order("time", Order.ASCENDING)
                }
                .decodeList<ItineraryActivity>()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun addActivity(
        tripId: String,
        date: String,
        time: String,
        place: String,
        notes: String,
        iconKey: String
    ): ItineraryActivity? {
        return try {
            SupabaseProvider.client.postgrest["itinerary"]
                .insert(NewItineraryActivityRequest(tripId, date, time, place, notes, iconKey)) {
                    select()
                }
                .decodeSingle<ItineraryActivity>()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateActivity(
        activityId: String,
        date: String,
        time: String,
        place: String,
        notes: String,
        iconKey: String
    ) {
        try {
            SupabaseProvider.client.postgrest["itinerary"]
                .update(UpdateItineraryActivityRequest(date, time, place, notes, iconKey)) {
                    filter { eq("id", activityId) }
                }
        } catch (_: Exception) {}
    }

    suspend fun deleteActivity(activityId: String) {
        try {
            SupabaseProvider.client.postgrest["itinerary"]
                .delete { filter { eq("id", activityId) } }
        } catch (_: Exception) {}
    }

    suspend fun loadTripsItinerarySummaries(): List<TripItinerarySummary> {
        return try {
            val trips = SupabaseProvider.client.postgrest["trips"]
                .select {
                    order("start_date", Order.ASCENDING)
                }
                .decodeList<TripEntity>()

            val activities = SupabaseProvider.client.postgrest["itinerary"]
                .select()
                .decodeList<ItineraryActivity>()

            val countByTripId = activities.groupingBy { it.tripId }.eachCount()

            trips.map { trip ->
                TripItinerarySummary(
                    trip = trip,
                    activityCount = countByTripId[trip.id] ?: 0
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}

package com.example.travel_planner.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PackingItem(
    @SerialName("id") val id: String,
    @SerialName("trip_id") val tripId: String,
    @SerialName("item_name") val itemName: String,
    @SerialName("is_packed") val isPacked: Boolean = false,
    @SerialName("category") val category: String = "Essentials", // e.g., "Essentials", "Clothes", etc.
    @SerialName("bag_type") val bagType: String = "Carry-on", // "Carry-on" or "Luggage"
    @SerialName("description") val description: String? = null
)

@Serializable
data class NewPackingItemRequest(
    @SerialName("trip_id") val tripId: String,
    @SerialName("item_name") val itemName: String,
    @SerialName("is_packed") val isPacked: Boolean = false,
    @SerialName("category") val category: String = "Essentials",
    @SerialName("bag_type") val bagType: String = "Carry-on",
    @SerialName("description") val description: String? = null
)

enum class PackingFilterTab {
    ALL,
    TO_PACK,
    PACKED
}

data class TripPackingSummary(
    val trip: TripEntity,
    val totalItems: Int,
    val packedItems: Int
)

object PackingRepository {

    suspend fun loadPackingItems(tripId: String): List<PackingItem> {
        return runCatching {
            SupabaseProvider.client.postgrest["packing_items"]
                .select { filter { eq("trip_id", tripId) } }
                .decodeList<PackingItem>()
        }.getOrDefault(emptyList())
    }

    suspend fun loadTripsPackingSummaries(): List<TripPackingSummary> {
        val trips = DashboardRepository.loadTrips()
        return trips.map { trip ->
            val items = loadPackingItems(trip.id)
            val packed = items.count { it.isPacked }
            TripPackingSummary(
                trip = trip,
                totalItems = items.size,
                packedItems = packed
            )
        }
    }

    suspend fun addPackingItem(
        tripId: String,
        name: String,
        bagType: String,
        description: String?
    ): Result<Unit> = runCatching {
        val payload = NewPackingItemRequest(
            tripId = tripId,
            itemName = name.trim(),
            isPacked = false,
            category = "Essentials",
            bagType = bagType,
            description = description?.trim()?.takeIf { it.isNotEmpty() }
        )
        SupabaseProvider.client.postgrest["packing_items"].insert(payload)
    }

    suspend fun updatePackingItem(
        itemId: String,
        name: String,
        bagType: String,
        description: String?
    ): Result<Unit> = runCatching {
        SupabaseProvider.client.postgrest["packing_items"].update(
            {
                set("item_name", name.trim())
                set("bag_type", bagType)
                set("description", description?.trim()?.takeIf { it.isNotEmpty() })
            }
        ) {
            filter { eq("id", itemId) }
        }
    }

    suspend fun toggleItemPacked(itemId: String, isPacked: Boolean): Result<Unit> = runCatching {
        SupabaseProvider.client.postgrest["packing_items"].update(
            { set("is_packed", isPacked) }
        ) {
            filter { eq("id", itemId) }
        }
    }

    suspend fun deletePackingItem(itemId: String): Result<Unit> = runCatching {
        SupabaseProvider.client.postgrest["packing_items"].delete {
            filter { eq("id", itemId) }
        }
    }

    suspend fun deleteAllPackingItemsForTrip(tripId: String): Result<Unit> = runCatching {
        SupabaseProvider.client.postgrest["packing_items"].delete {
            filter { eq("trip_id", tripId) }
        }
    }
}

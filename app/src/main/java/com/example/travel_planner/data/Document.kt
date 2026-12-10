package com.example.travel_planner.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// ---------- Document Categories & Filter Tabs ----------

enum class DocumentCategory(val dbValue: String, val label: String) {
    PASSPORT("Passport", "Passport"),
    INSURANCE("Insurance", "Insurance"),
    VISA("Visa", "Visa"),
    ARRIVAL_CARDS("Arrival Cards", "Arrival Cards");

    companion object {
        val allOptions: List<DocumentCategory> = listOf(
            PASSPORT,
            INSURANCE,
            VISA,
            ARRIVAL_CARDS
        )

        fun fromDb(value: String?): DocumentCategory {
            return when (value?.trim()?.lowercase().orEmpty()) {
                "passport", "passports" -> PASSPORT
                "insurance", "travel insurance", "policy" -> INSURANCE
                "visa", "visas" -> VISA
                "arrival cards", "arrival card", "arrival_cards" -> ARRIVAL_CARDS
                else -> PASSPORT
            }
        }
    }
}

enum class DocumentFilterTab(val label: String) {
    ALL("All"),
    PASSPORT("Passport"),
    INSURANCE("Insurance"),
    VISA("Visa"),
    ARRIVAL_CARDS("Arrival Cards")
}

// ---------- Supabase Table Entities ----------

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class TravelDocumentEntity(
    @SerialName("documentId")
    @JsonNames("document_id", "id")
    val documentId: String = "",

    @SerialName("userId")
    @JsonNames("user_id")
    val userId: String = "",

    @SerialName("documentType")
    @JsonNames("document_type", "type")
    val documentType: String = "Passport",

    @SerialName("documentNo")
    @JsonNames("document_no")
    val documentNo: String = "",

    @SerialName("issueDate")
    @JsonNames("issue_date")
    val issueDate: String = "",

    @SerialName("expiryDate")
    @JsonNames("expiry_date")
    val expiryDate: String = "",

    @SerialName("imageBase64")
    @JsonNames("image_base64")
    val imageBase64: String? = null
) {
    val category: DocumentCategory
        get() = DocumentCategory.fromDb(documentType)

    val displayTitle: String
        get() = when (category) {
            DocumentCategory.INSURANCE -> "Travel insurance"
            else -> category.label
        }

    fun isExpiredOrEndingBefore(cutoffIsoDate: String?): Boolean {
        val cleanExpiry = expiryDate.trim().take(10)
        if (cleanExpiry.isBlank()) return false
        val todayIso = DocumentUtils.todayIsoDate()
        if (cleanExpiry < todayIso) return true
        if (!cutoffIsoDate.isNullOrBlank() && cleanExpiry < cutoffIsoDate.trim().take(10)) {
            return true
        }
        return false
    }

    fun passportValidityCutoffIso(tripEndIso: String?): String? {
        if (category != DocumentCategory.PASSPORT) return null
        val tripEnd = tripEndIso?.trim()?.take(10).orEmpty()
        if (tripEnd.isBlank()) return null
        return DocumentUtils.addMonthsIso(tripEnd, 3)
    }

    fun needsPassportRenewalForTrip(
        tripStartIso: String?,
        tripEndIso: String?,
        todayIso: String = DocumentUtils.todayIsoDate()
    ): Boolean {
        if (category != DocumentCategory.PASSPORT) return false
        val cleanIssue = issueDate.trim().take(10)
        val cleanExpiry = expiryDate.trim().take(10)
        if (cleanExpiry.isBlank() || cleanExpiry < todayIso) return false

        val tripStart = tripStartIso?.trim()?.take(10).orEmpty()
        val tripEnd = tripEndIso?.trim()?.take(10).orEmpty()
        if (tripStart.isBlank() || tripEnd.isBlank()) return false

        if (cleanIssue.isNotBlank() && cleanIssue > tripStart) return false
        if (cleanExpiry < tripEnd) return false

        val threeMonthCutoff = DocumentUtils.addMonthsIso(tripEnd, 3) ?: return false
        return cleanExpiry < threeMonthCutoff
    }

    fun isValidForTrip(
        tripStartIso: String?,
        tripEndIso: String?,
        todayIso: String = DocumentUtils.todayIsoDate()
    ): Boolean {
        val cleanIssue = issueDate.trim().take(10)
        val cleanExpiry = expiryDate.trim().take(10)

        if (cleanExpiry.isNotBlank() && cleanExpiry < todayIso) return false

        val tripStart = tripStartIso?.trim()?.take(10).orEmpty()
        val tripEnd = tripEndIso?.trim()?.take(10).orEmpty()

        if (tripStart.isBlank() || tripEnd.isBlank()) {
            return cleanExpiry.isBlank() || cleanExpiry >= todayIso
        }

        val isIssueValid = cleanIssue.isBlank() || cleanIssue <= tripStart
        val requiredExpiry = passportValidityCutoffIso(tripEnd) ?: tripEnd
        val isExpiryValid = cleanExpiry.isBlank() || cleanExpiry >= requiredExpiry

        return isIssueValid && isExpiryValid
    }

    fun evaluateCoverage(
        trips: List<TripEntity>,
        selectedTripId: String? = null,
        todayIso: String = DocumentUtils.todayIsoDate()
    ): DocumentTripCoverage {
        val cleanExpiry = expiryDate.trim().take(10)
        if (cleanExpiry.isNotBlank() && cleanExpiry < todayIso) {
            return DocumentTripCoverage(isValid = false, statusText = "Expired")
        }

        val targetTrips = if (!selectedTripId.isNullOrBlank()) {
            trips.filter { it.id == selectedTripId }
        } else {
            trips.filter { trip ->
                val end = trip.endDate.trim().take(10)
                end.isBlank() || end >= todayIso
            }
        }

        if (targetTrips.isEmpty()) {
            return DocumentTripCoverage(isValid = true, statusText = "Valid")
        }

        val tripsNeedingRenewal = if (category == DocumentCategory.PASSPORT) {
            targetTrips.filter { trip ->
                needsPassportRenewalForTrip(trip.startDate, trip.endDate, todayIso)
            }
        } else {
            emptyList()
        }

        if (tripsNeedingRenewal.isNotEmpty()) {
            return DocumentTripCoverage(isValid = false, statusText = "Needs renewal")
        }

        val matchingTrips = targetTrips.filter { trip ->
            isValidForTrip(trip.startDate, trip.endDate, todayIso)
        }

        if (matchingTrips.isEmpty()) {
            return DocumentTripCoverage(isValid = false, statusText = "Not valid for trip")
        }

        val statusText = when {
            matchingTrips.size == 1 -> {
                val title = matchingTrips.first().title.trim()
                if (title.isNotBlank()) "Valid for $title" else "Valid for trip"
            }
            else -> "Valid for ${matchingTrips.size} trips"
        }

        return DocumentTripCoverage(
            isValid = true,
            statusText = statusText,
            matchingTrips = matchingTrips
        )
    }

    fun tripCoverageStatusText(tripStartIso: String?, tripEndIso: String?): String {
        val cleanExpiry = expiryDate.trim().take(10)
        if (cleanExpiry.isNotBlank() && cleanExpiry < DocumentUtils.todayIsoDate()) {
            return "Expired"
        }
        return if (isValidForTrip(tripStartIso, tripEndIso)) {
            "Valid for trip"
        } else {
            "Not valid for trip"
        }
    }

    fun isInvalidForTrip(tripStartIso: String?, tripEndIso: String?): Boolean {
        return !isValidForTrip(tripStartIso, tripEndIso)
    }

    fun subtitleText(): String {
        return if (category == DocumentCategory.INSURANCE && issueDate.isNotBlank() && expiryDate.isNotBlank()) {
            val range = TripDateUtils.formatDateRange(issueDate, expiryDate)
            "Coverage $range"
        } else if (expiryDate.isNotBlank()) {
            "Expires ${DocumentUtils.formatLongDate(expiryDate)}"
        } else {
            "No expiry date"
        }
    }

    fun metadataLineText(): String {
        val docNoPart = documentNo.trim().ifBlank { "-" }
        val issuedPart = if (issueDate.isNotBlank()) {
            "Issued ${DocumentUtils.formatShortDate(issueDate)}"
        } else {
            ""
        }
        return if (issuedPart.isNotBlank()) {
            "No. $docNoPart · $issuedPart"
        } else {
            "No. $docNoPart"
        }
    }
}

@Serializable
data class TravelDocumentRequest(
    @SerialName("userId") val userId: String,
    @SerialName("documentType") val documentType: String,
    @SerialName("documentNo") val documentNo: String,
    @SerialName("issueDate") val issueDate: String,
    @SerialName("expiryDate") val expiryDate: String,
    @SerialName("imageBase64") val imageBase64: String? = null
)

// ---------- UI State & Multi-Trip Coverage Models ----------

data class DocumentTripCoverage(
    val isValid: Boolean,
    val statusText: String,
    val matchingTrips: List<TripEntity> = emptyList()
)

data class DocumentCoverageAlert(
    val message: String,
    val actionLabel: String,
    val reviewDocument: TravelDocumentEntity? = null
)

object DocumentCoverageEvaluator {
    fun filterActiveTrips(
        allTrips: List<TripEntity>,
        todayIso: String = DocumentUtils.todayIsoDate()
    ): List<TripEntity> {
        return allTrips
            .filter { trip ->
                val end = trip.endDate.trim().take(10)
                end.isBlank() || end >= todayIso
            }
            .sortedBy { it.startDate.trim().take(10) }
    }

    fun missingRequiredCategories(
        documents: List<TravelDocumentEntity>,
        trip: TripEntity,
        todayIso: String = DocumentUtils.todayIsoDate()
    ): List<String> {
        val validForTrip = documents.filter { it.isValidForTrip(trip.startDate, trip.endDate, todayIso) }
        val missing = mutableListOf<String>()
        if (validForTrip.none { it.category == DocumentCategory.PASSPORT }) {
            missing.add("Passport")
        }
        if (validForTrip.none { it.category == DocumentCategory.INSURANCE }) {
            missing.add("Travel insurance")
        }
        if (validForTrip.none { it.category == DocumentCategory.VISA || it.category == DocumentCategory.ARRIVAL_CARDS }) {
            missing.add("Visa or Arrival Card")
        }
        return missing
    }

    fun isTripFullyCovered(
        documents: List<TravelDocumentEntity>,
        trip: TripEntity,
        todayIso: String = DocumentUtils.todayIsoDate()
    ): Boolean = missingRequiredCategories(documents, trip, todayIso).isEmpty()

    fun buildAlert(
        documents: List<TravelDocumentEntity>,
        activeTrips: List<TripEntity>,
        selectedTripId: String? = null,
        todayIso: String = DocumentUtils.todayIsoDate()
    ): DocumentCoverageAlert? {
        if (documents.isEmpty()) return null

        val scopedTrips = if (!selectedTripId.isNullOrBlank()) {
            activeTrips.filter { it.id == selectedTripId }
        } else {
            activeTrips
        }

        val passportRenewalMatch = documents
            .filter { it.category == DocumentCategory.PASSPORT }
            .firstNotNullOfOrNull { doc ->
                val affectedTrips = scopedTrips.filter { trip ->
                    doc.needsPassportRenewalForTrip(trip.startDate, trip.endDate, todayIso)
                }
                if (affectedTrips.isNotEmpty()) doc to affectedTrips else null
            }

        if (passportRenewalMatch != null) {
            val (passportDoc, affectedTrips) = passportRenewalMatch
            val tripLabel = affectedTrips.first().title.trim().ifBlank { "your trip" }
            return DocumentCoverageAlert(
                message = "Your passport has less than 3 months validity remaining for $tripLabel. Please renew your passport.",
                actionLabel = "Review document",
                reviewDocument = passportDoc
            )
        }

        val invalidDocs = documents.filter { doc ->
            !doc.evaluateCoverage(scopedTrips, selectedTripId, todayIso).isValid
        }
        if (invalidDocs.isNotEmpty()) {
            val targetDoc = invalidDocs.first()
            val isExpired = targetDoc.expiryDate.trim().take(10).let { it.isNotBlank() && it < todayIso }
            val message = if (isExpired) {
                "${targetDoc.displayTitle} is expired. Please renew or update it."
            } else {
                "${targetDoc.displayTitle} does not cover any active trip dates. Please review or update it."
            }
            return DocumentCoverageAlert(
                message = message,
                actionLabel = "Review document",
                reviewDocument = targetDoc
            )
        }

        val missingByTrip = scopedTrips.mapNotNull { trip ->
            val missing = missingRequiredCategories(documents, trip, todayIso)
            if (missing.isEmpty()) null else trip to missing
        }

        if (missingByTrip.isNotEmpty()) {
            val message = if (missingByTrip.size <= 2) {
                missingByTrip.joinToString(" ") { (trip, missing) ->
                    val tripLabel = trip.title.trim().ifBlank { "Your trip" }
                    val reqText = when (missing.size) {
                        1 -> missing.first()
                        2 -> "${missing[0]} and ${missing[1]}"
                        else -> "${missing[0]}, ${missing[1]}, and ${missing[2]}"
                    }
                    "$tripLabel still needs $reqText."
                }
            } else {
                "${missingByTrip.size} trips still need required documents (Passport, Travel insurance, and Visa or Arrival Card)."
            }
            return DocumentCoverageAlert(
                message = message,
                actionLabel = "Upload document",
                reviewDocument = null
            )
        }

        return null
    }

    fun summarizeForDashboard(
        documents: List<TravelDocumentEntity>,
        activeTrips: List<TripEntity>,
        todayIso: String = DocumentUtils.todayIsoDate()
    ): Pair<String, Boolean> {
        if (documents.isEmpty()) {
            return Pair("No documents", false)
        }

        val renewalCount = documents.count { doc ->
            doc.category == DocumentCategory.PASSPORT &&
                activeTrips.any { trip -> doc.needsPassportRenewalForTrip(trip.startDate, trip.endDate, todayIso) }
        }
        if (renewalCount > 0) {
            val label = if (renewalCount == 1) "1 needs renewal" else "$renewalCount need renewal"
            return Pair(label, true)
        }

        val invalidCount = documents.count { doc ->
            !doc.evaluateCoverage(activeTrips, todayIso = todayIso).isValid
        }
        if (invalidCount > 0) {
            val label = if (invalidCount == 1) "1 needs review" else "$invalidCount need review"
            return Pair(label, true)
        }

        val allTripsCovered = activeTrips.isNotEmpty() && activeTrips.all { trip ->
            isTripFullyCovered(documents, trip, todayIso)
        }
        if (allTripsCovered) {
            return Pair("All covered", false)
        }

        val countLabel = if (documents.size == 1) "1 valid document" else "${documents.size} valid documents"
        return Pair(countLabel, false)
    }
}

data class DocumentsUiState(
    val documents: List<TravelDocumentEntity> = emptyList(),
    val activeTrips: List<TripEntity> = emptyList(),
    val selectedTripId: String? = null,
    val selectedTab: DocumentFilterTab = DocumentFilterTab.ALL,
    val coverageAlert: DocumentCoverageAlert? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) {
    val totalCount: Int get() = documents.size
    val passportCount: Int get() = documents.count { it.category == DocumentCategory.PASSPORT }
    val insuranceCount: Int get() = documents.count { it.category == DocumentCategory.INSURANCE }
    val visaCount: Int get() = documents.count { it.category == DocumentCategory.VISA }
    val arrivalCardsCount: Int get() = documents.count { it.category == DocumentCategory.ARRIVAL_CARDS }

    val scopedTrips: List<TripEntity>
        get() = if (!selectedTripId.isNullOrBlank()) {
            activeTrips.filter { it.id == selectedTripId }
        } else {
            activeTrips
        }

    val filteredDocuments: List<TravelDocumentEntity>
        get() = when (selectedTab) {
            DocumentFilterTab.ALL -> documents
            DocumentFilterTab.PASSPORT -> documents.filter { it.category == DocumentCategory.PASSPORT }
            DocumentFilterTab.INSURANCE -> documents.filter { it.category == DocumentCategory.INSURANCE }
            DocumentFilterTab.VISA -> documents.filter { it.category == DocumentCategory.VISA }
            DocumentFilterTab.ARRIVAL_CARDS -> documents.filter { it.category == DocumentCategory.ARRIVAL_CARDS }
        }
}

// ---------- Image Compression & Base64 Helpers ----------

object DocumentImageUtils {
    fun uriToCompressedBase64(context: Context, uri: Uri, maxWidth: Int = 800): String? {
        return runCatching {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val original = BitmapFactory.decodeStream(inputStream) ?: return null
            inputStream.close()

            val ratio = original.width.toFloat() / original.height.toFloat().coerceAtLeast(1f)
            val targetWidth = minOf(original.width, maxWidth)
            val targetHeight = (targetWidth / ratio).toInt().coerceAtLeast(1)
            val resized = Bitmap.createScaledBitmap(original, targetWidth, targetHeight, true)

            val outputStream = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
            Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

    fun base64ToBitmap(base64Str: String?): Bitmap? {
        if (base64Str.isNullOrBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64Str, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}

// ---------- Date & Validation Helpers ----------

object DocumentUtils {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    private val longDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d, yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    private val shortDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun addMonthsIso(isoDate: String, months: Int): String? {
        val clean = isoDate.trim().take(10)
        val parsed = runCatching { isoFormat.parse(clean) }.getOrNull() ?: return null
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            time = parsed
            add(Calendar.MONTH, months)
        }
        return isoFormat.format(cal.time)
    }

    fun formatLongDate(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return ""
        val clean = isoDate.trim().take(10)
        return runCatching {
            val date = isoFormat.parse(clean) ?: return clean
            longDateFormat.format(date)
        }.getOrDefault(clean)
    }

    fun formatShortDate(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return ""
        val clean = isoDate.trim().take(10)
        return runCatching {
            val date = isoFormat.parse(clean) ?: return clean
            shortDateFormat.format(date)
        }.getOrDefault(clean)
    }

    fun isExpiryAfterIssue(issueIso: String, expiryIso: String): Boolean {
        val cleanIssue = issueIso.trim().take(10)
        val cleanExpiry = expiryIso.trim().take(10)
        if (cleanIssue.isBlank() || cleanExpiry.isBlank()) return false
        return cleanExpiry > cleanIssue
    }
}

// ---------- Supabase Repository ----------

object DocumentRepository {
    private const val TAG = "DocumentRepository"
    private const val TABLE_NAME = "Document"

    private fun currentUserId(): String? =
        SupabaseProvider.client.auth.currentUserOrNull()?.id

    suspend fun loadAllDocumentsResult(): Result<List<TravelDocumentEntity>> = runCatching {
        val uid = currentUserId() ?: throw IllegalStateException("User not logged in.")
        SupabaseProvider.client.postgrest[TABLE_NAME]
            .select {
                filter { eq("userId", uid) }
                order("expiryDate", Order.ASCENDING)
            }
            .decodeList<TravelDocumentEntity>()
    }.onFailure { err ->
        Log.e(TAG, "Failed to load Document rows: ${err.message}", err)
    }

    suspend fun loadAllDocuments(): List<TravelDocumentEntity> =
        loadAllDocumentsResult().getOrDefault(emptyList())

    suspend fun getDocumentById(documentId: String): TravelDocumentEntity? = runCatching {
        SupabaseProvider.client.postgrest[TABLE_NAME]
            .select { filter { eq("documentId", documentId) } }
            .decodeSingleOrNull<TravelDocumentEntity>()
    }.onFailure { err ->
        Log.e(TAG, "Failed to fetch documentId=$documentId: ${err.message}", err)
    }.getOrNull()

    suspend fun createDocument(
        documentType: String,
        documentNo: String,
        issueDate: String,
        expiryDate: String,
        imageBase64: String? = null
    ): Result<Unit> = runCatching {
        val uid = currentUserId() ?: throw IllegalStateException("User not logged in.")
        val cleanIssue = issueDate.trim().take(10)
        val cleanExpiry = expiryDate.trim().take(10)

        require(DocumentUtils.isExpiryAfterIssue(cleanIssue, cleanExpiry)) {
            "Expiry date must be after issue date."
        }

        val payload = TravelDocumentRequest(
            userId = uid,
            documentType = documentType.trim(),
            documentNo = documentNo.trim().uppercase(),
            issueDate = cleanIssue,
            expiryDate = cleanExpiry,
            imageBase64 = imageBase64
        )
        SupabaseProvider.client.postgrest[TABLE_NAME].insert(payload)
        Unit
    }.recoverCatching { err ->
        Log.e(TAG, "Failed to insert Document: ${err.message}", err)
        val msg = err.message.orEmpty()
        if (msg.contains("duplicate key", ignoreCase = true) || msg.contains("23505")) {
            throw IllegalArgumentException("This document number is already saved.")
        }
        throw err
    }

    suspend fun updateDocument(
        documentId: String,
        documentType: String,
        documentNo: String,
        issueDate: String,
        expiryDate: String,
        imageBase64: String? = null
    ): Result<Unit> = runCatching {
        val cleanIssue = issueDate.trim().take(10)
        val cleanExpiry = expiryDate.trim().take(10)

        require(DocumentUtils.isExpiryAfterIssue(cleanIssue, cleanExpiry)) {
            "Expiry date must be after issue date."
        }

        SupabaseProvider.client.postgrest[TABLE_NAME].update(
            {
                set("documentType", documentType.trim())
                set("documentNo", documentNo.trim().uppercase())
                set("issueDate", cleanIssue)
                set("expiryDate", cleanExpiry)
                set("imageBase64", imageBase64)
            }
        ) {
            filter { eq("documentId", documentId) }
        }
        Unit
    }.recoverCatching { err ->
        Log.e(TAG, "Failed to update documentId=$documentId: ${err.message}", err)
        val msg = err.message.orEmpty()
        if (msg.contains("duplicate key", ignoreCase = true) || msg.contains("23505")) {
            throw IllegalArgumentException("This document number is already saved.")
        }
        throw err
    }

    suspend fun deleteDocument(documentId: String): Result<Unit> = runCatching {
        SupabaseProvider.client.postgrest[TABLE_NAME].delete {
            filter { eq("documentId", documentId) }
        }
        Unit
    }.onFailure { err ->
        Log.e(TAG, "Failed to delete documentId=$documentId: ${err.message}", err)
    }
}